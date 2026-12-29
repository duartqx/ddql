package io.github.duartqx.ddql.e2e

import io.github.duartqx.ddql.jpa.alias
import io.github.duartqx.ddql.jpa.optional
import io.github.duartqx.ddql.jpa.required
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.Null.isNull
import io.github.duartqx.ddql.sql.Spec
import io.github.duartqx.ddql.sql.and
import io.github.duartqx.ddql.sql.bind
import io.github.duartqx.ddql.sql.eq
import io.github.duartqx.ddql.sql.gte
import io.github.duartqx.ddql.sql.inner
import io.github.duartqx.ddql.sql.left
import io.github.duartqx.ddql.sql.lte
import io.github.duartqx.ddql.zoo.Animal
import io.github.duartqx.ddql.zoo.Enclosure
import io.github.duartqx.ddql.zoo.EnclosureId
import io.github.duartqx.ddql.zoo.Feeding
import io.github.duartqx.ddql.zoo.FeedingId
import io.github.duartqx.ddql.zoo.FeedingState
import io.github.duartqx.ddql.zoo.Keeper
import io.github.duartqx.ddql.zoo.KeeperId
import io.github.duartqx.ddql.zoo.MealType
import io.github.duartqx.ddql.zoo.Permit
import io.github.duartqx.ddql.zoo.PermitId
import io.github.duartqx.ddql.zoo.PermitType
import io.github.duartqx.ddql.zoo.Visit
import io.github.duartqx.ddql.zoo.VisitId
import io.github.duartqx.ddql.zoo.VisitType
import java.sql.ResultSet
import java.sql.Timestamp
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate

data class VisitDTO(
    val id: VisitId,
    val zooId: String,
    val enclosureId: EnclosureId,
    val visitType: VisitType,
    val amount: Long,
    val createdAt: Long,
    val source: VisitSourceDTO,
)

sealed interface VisitSourceDTO

data class FeedingDTO(
    val id: FeedingId,
    val keeperId: KeeperId,
    val animalTagId: String?,
    val mealType: MealType,
    val state: FeedingState,
    val requestedGrams: Long,
    val servedGrams: Long?,
    val eatenGrams: Long?,
    val servedAt: Long?,
    val createdAt: Long,
) : VisitSourceDTO

data class PermitDTO(
    val id: PermitId,
    val keeperId: KeeperId,
    val previousId: PermitId?,
    val permitType: PermitType,
    val fee: Long,
    val expiresAt: Long?,
    val createdAt: Long,
) : VisitSourceDTO

class VisitProjectionRepository(private val jdbc: NamedParameterJdbcTemplate) {

  companion object {
    val vi = alias(Visit::class, "vi")
    private val en = alias(Enclosure::class, "en")
    val fe = alias(Feeding::class, "fe")
    val ke = alias(Keeper::class, "ke")
    private val an = alias(Animal::class, "an")
    private val pe = alias(Permit::class, "pe")
    private val pk = alias(Keeper::class, "pk")
    private val pp = alias(Permit::class, "pp")
  }

  fun find(specification: Spec, page: Int, limit: Int): List<VisitDTO> {
    val where = specification.toWhere()
    val statement =
        select(
            vi[Visit::visitId],
            vi[Visit::zooId],
            en[Enclosure::enclosureId],
            vi[Visit::visitType],
            vi[Visit::amount],
            vi[Visit::createdAt],
            fe[Feeding::feedingId],
            ke[Keeper::keeperId],
            an[Animal::tagId],
            fe[Feeding::mealType],
            fe[Feeding::state],
            fe[Feeding::requestedGrams],
            fe[Feeding::servedGrams],
            fe[Feeding::eatenGrams],
            fe[Feeding::servedAt],
            fe[Feeding::createdAt],
            pe[Permit::permitId],
            pk[Keeper::keeperId],
            pp[Permit::permitId],
            pe[Permit::permitType],
            pe[Permit::fee],
            pe[Permit::expiresAt],
            pe[Permit::createdAt],
        ) {
          from(vi)
          join(
              inner(en) on
                  ((en[Enclosure::id] eq vi[Visit::enclosure]) and
                      en[Enclosure::renovatedAt].isNull())
          )
          join(left(fe) on (fe[Feeding::visit] eq vi[Visit::id]))
          join(left(ke) on (ke[Keeper::id] eq fe[Feeding::keeper]))
          join(left(an) on (an[Animal::id] eq fe[Feeding::animal]))
          join(left(pe) on (pe[Permit::visit] eq vi[Visit::id]))
          join(left(pk) on (pk[Keeper::id] eq pe[Permit::keeper]))
          join(left(pp) on (pp[Permit::id] eq pe[Permit::previous]))
          where(where)
          orderBy { desc(vi[Visit::createdAt]) }
          limit(limit)
          offset(page * limit)
        }
    return jdbc.query(statement.toStatementString(), where?.params.orEmpty()) { row, _ ->
      toDTO(row)
    }
  }

  private fun toDTO(row: ResultSet): VisitDTO {
    val type = row.required(vi, Visit::visitType)
    return VisitDTO(
        id = row.required(vi, Visit::visitId),
        zooId = row.required(vi, Visit::zooId),
        enclosureId = row.required(en, Enclosure::enclosureId),
        visitType = type,
        amount = row.required(vi, Visit::amount),
        createdAt = row.required(vi, Visit::createdAt).time,
        source =
            when (type) {
              VisitType.FEEDING ->
                  FeedingDTO(
                      id = row.required(fe, Feeding::feedingId),
                      keeperId = row.required(ke, Keeper::keeperId),
                      animalTagId = row.optional(an, Animal::tagId),
                      mealType = row.required(fe, Feeding::mealType),
                      state = row.required(fe, Feeding::state),
                      requestedGrams = row.required(fe, Feeding::requestedGrams),
                      servedGrams = row.optional(fe, Feeding::servedGrams),
                      eatenGrams = row.optional(fe, Feeding::eatenGrams),
                      servedAt = row.optional(fe, Feeding::servedAt)?.time,
                      createdAt = row.required(fe, Feeding::createdAt).time,
                  )
              VisitType.PERMIT ->
                  PermitDTO(
                      id = row.required(pe, Permit::permitId),
                      keeperId = row.required(pk, Keeper::keeperId),
                      previousId = row.optional(pp, Permit::permitId),
                      permitType = row.required(pe, Permit::permitType),
                      fee = row.required(pe, Permit::fee),
                      expiresAt = row.optional(pe, Permit::expiresAt)?.time,
                      createdAt = row.required(pe, Permit::createdAt).time,
                  )
            },
    )
  }
}

object VisitSpecifications {
  fun visits(
      zooId: String,
      enclosure: Enclosure?,
      visitType: VisitType?,
      keeperId: KeeperId?,
      startDate: Timestamp?,
      endDate: Timestamp?,
      startServedDate: Timestamp?,
      endServedDate: Timestamp?,
  ): Spec = Spec {
    val vi = VisitProjectionRepository.vi
    val fe = VisitProjectionRepository.fe
    val ke = VisitProjectionRepository.ke

    eq(vi[Visit::zooId].bind(zooId)) and
        enclosure?.let { eq(vi[Visit::enclosure].bind(it)) } and
        visitType?.let { eq(vi[Visit::visitType].bind(it)) } and
        keeperId?.let { eq(ke[Keeper::keeperId].bind(it)) } and
        startDate?.let { gte(vi[Visit::createdAt].bind(it)) } and
        endDate?.let { lte(vi[Visit::createdAt].bind(it)) } and
        startServedDate?.let { gte(fe[Feeding::servedAt].bind(it)) } and
        endServedDate?.let { lte(fe[Feeding::servedAt].bind(it)) }
  }
}
