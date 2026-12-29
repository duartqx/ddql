package io.github.duartqx.ddql.e2e

import io.github.duartqx.ddql.e2e.fixtures.ZooTest
import io.github.duartqx.ddql.insert
import io.github.duartqx.ddql.jpa.bind
import io.github.duartqx.ddql.jpa.bound
import io.github.duartqx.ddql.jpa.isNotDistinctFrom
import io.github.duartqx.ddql.jpa.isNull
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.As.`as`
import io.github.duartqx.ddql.sql.Cast.cast
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.Null.isNull
import io.github.duartqx.ddql.sql.alias
import io.github.duartqx.ddql.sql.bind
import io.github.duartqx.ddql.sql.currentTimestamp
import io.github.duartqx.ddql.sql.eq
import io.github.duartqx.ddql.sql.exists
import io.github.duartqx.ddql.update
import io.github.duartqx.ddql.zoo.Animal
import io.github.duartqx.ddql.zoo.AnimalState
import io.github.duartqx.ddql.zoo.Delivery
import io.github.duartqx.ddql.zoo.DeliveryId
import io.github.duartqx.ddql.zoo.Enclosure
import io.github.duartqx.ddql.zoo.EnclosureState
import io.github.duartqx.ddql.zoo.Feeding
import io.github.duartqx.ddql.zoo.FeedingId
import io.github.duartqx.ddql.zoo.FeedingState
import io.github.duartqx.ddql.zoo.Incident
import io.github.duartqx.ddql.zoo.IncidentId
import io.github.duartqx.ddql.zoo.IncidentKind
import io.github.duartqx.ddql.zoo.IncidentState
import io.github.duartqx.ddql.zoo.MealType
import io.github.duartqx.ddql.zoo.Permit
import io.github.duartqx.ddql.zoo.PermitId
import io.github.duartqx.ddql.zoo.PermitType
import io.github.duartqx.ddql.zoo.Supply
import io.github.duartqx.ddql.zoo.Visit
import io.github.duartqx.ddql.zoo.VisitId
import io.github.duartqx.ddql.zoo.VisitType
import java.sql.Timestamp
import kotlin.test.Test
import kotlin.test.assertEquals

class RepositoryStatementTest : ZooTest() {
  private val now = Timestamp.valueOf("2024-02-01 10:00:00")

  @Test
  fun `enclosure update writes only the version it read`() {
    val statement =
        update(Enclosure::class) {
          set(Enclosure::cleanedAt)
          set(Enclosure::inspectedAt)
          set(Enclosure::renovatedAt)
          set(Enclosure::keeperReference)
          set(Enclosure::internalReference)
          set(Enclosure::externalReference)
          set(Enclosure::state)
          set(Enclosure::updatedAt, currentTimestamp())
          where(eq(Enclosure::id) and Enclosure::updatedAt.isNotDistinctFrom())
          returning(Enclosure::enclosureId, Enclosure::cleanedAt, Enclosure::state)
        }
    val values =
        arrayOf(
            Enclosure::cleanedAt.bind(now),
            Enclosure::inspectedAt.bind(null),
            Enclosure::renovatedAt.bind(null),
            Enclosure::keeperReference.bind("KR-1"),
            Enclosure::internalReference.bind(null),
            Enclosure::externalReference.bind(null),
            Enclosure::state.bind(EnclosureState.CLOSED),
            Enclosure::id.bind(1L),
            Enclosure::updatedAt.bind(Timestamp.valueOf("2024-01-01 08:00:00")),
        )

    rolledBack {
      assertEquals(listOf(listOf<Any?>("ENC-1", now, "CLOSED")), rows(statement, *values))
      assertEquals(emptyList(), rows(statement, *values))
    }
  }

  @Test
  fun `animal update writes a tag only while the column is empty`() {
    val statement =
        update(Animal::class) {
          set(Animal::tagId)
          set(Animal::updatedAt, currentTimestamp())
          where(eq(Animal::id) and (Animal::tagId.isNull() or eq(Animal::tagId)))
          returning(Animal::id)
        }
    val id = Animal::id.bind(2L)

    rolledBack {
      assertEquals(listOf<Any?>(2L), column(statement, id, Animal::tagId.bind("TAG-2")))
      assertEquals(listOf<Any?>(2L), column(statement, id, Animal::tagId.bind("TAG-2")))
      assertEquals(emptyList(), column(statement, id, Animal::tagId.bind("TAG-3")))
    }
  }

  @Test
  fun `animal update guards the row by tag or state`() {
    val statement =
        update(Animal::class) {
          set(Animal::state)
          set(Animal::updatedAt, currentTimestamp())
          where(eq(Animal::id) and (eq(Animal::tagId) or eq(Animal::state)))
          returning(Animal::state)
        }
    val id = Animal::id.bind(1L)

    rolledBack {
      assertEquals(
          listOf<Any?>("SICK"),
          column(
              statement,
              id,
              Animal::tagId.bind("TAG-1"),
              Animal::state.bind(AnimalState.SICK),
          ),
      )
      assertEquals(
          emptyList(),
          column(
              statement,
              id,
              Animal::tagId.bind("TAG-9"),
              Animal::state.bind(AnimalState.HEALTHY),
          ),
      )
    }
  }

  @Test
  fun `feeding insert ignores a duplicate`() {
    val values =
        arrayOf(
            Feeding::visit.bind(3L),
            Feeding::keeper.bind(1L),
            Feeding::feedingId.bind(FeedingId("F-9")),
            Feeding::mealType.bind(MealType.DINNER),
            Feeding::source.bind("app"),
            Feeding::sourceId.bind("S-9"),
            Feeding::state.bind(FeedingState.SERVED),
            Feeding::requestedGrams.bind(100L),
            Feeding::servedGrams.bind(null),
            Feeding::eatenGrams.bind(null),
            Feeding::supplement.bind(null),
            Feeding::enrichment.bind(null),
            Feeding::leftovers.bind(null),
            Feeding::enclosure.bind(1L),
            Feeding::animal.bind(1L),
            Feeding::keeperReference.bind(null),
            Feeding::internalReference.bind(null),
            Feeding::externalReference.bind(null),
            Feeding::foodOrigin.bind(null),
            Feeding::dietClass.bind(null),
            Feeding::lotNumber.bind(null),
            Feeding::labelUrl.bind(null),
            Feeding::servedAt.bind(null),
            Feeding::finishedAt.bind(null),
            Feeding::cleanedAt.bind(null),
            Feeding::batchedAt.bind(null),
            Feeding::batchGrams.bind(null),
            Feeding::note.bind(null),
            Feeding::grade.bind(null),
            Feeding::createdAt.bind(now),
            Feeding::updatedAt.bind(now),
        )
    val statement = insert {
      into(Feeding::class)
      columns(*values.map { it.column }.toTypedArray())
      onConflict { doNothing() }
      returning(Feeding::feedingId)
    }

    rolledBack {
      assertEquals(listOf<Any?>("F-9"), column(statement, *values))
      assertEquals(emptyList(), column(statement, *values))
    }
  }

  @Test
  fun `incident insert ignores the same kind keeper and animal`() {
    val statement = insert {
      into(Incident::class)
      columns(
          Incident::keeper,
          Incident::incidentId,
          Incident::parent,
          Incident::animal,
          Incident::traceId,
          Incident::spanId,
          Incident::createdAt,
          Incident::stateUpdatedAt,
          Incident::body,
          Incident::state,
          Incident::origin,
          Incident::kind,
      )
      onConflict(Incident::kind, Incident::keeper, Incident::animal) { doNothing() }
      returning(Incident::incidentId)
    }
    val values =
        arrayOf(
            Incident::keeper.bind(1L),
            Incident::incidentId.bind(IncidentId("I-9")),
            Incident::parent.bind(1L),
            Incident::animal.bind(1L),
            Incident::traceId.bind("TR-9"),
            Incident::spanId.bind("SP-9"),
            Incident::createdAt.bind(now),
            Incident::stateUpdatedAt.bind(now),
            Incident::body.bind("broken fence"),
            Incident::state.bind(IncidentState.OPEN),
            Incident::origin.bind("app"),
            Incident::kind.bind(IncidentKind.ESCAPE),
        )

    rolledBack {
      assertEquals(listOf<Any?>("I-9"), column(statement, *values))
      assertEquals(
          emptyList(),
          column(statement, *values, Incident::incidentId.bind(IncidentId("I-10"))),
      )
    }
  }

  @Test
  fun `delivery insert ignores the same source delivery`() {
    val statement = insert {
      into(Delivery::class)
      columns(
          Delivery::deliveryId,
          Delivery::keeper,
          Delivery::source,
          Delivery::sourceDeliveryId,
          Delivery::deliveredAt,
          Delivery::createdAt,
      )
      onConflict(Delivery::keeper, Delivery::source, Delivery::sourceDeliveryId) { doNothing() }
      returning(Delivery::deliveryId)
    }
    val values =
        arrayOf(
            Delivery::deliveryId.bind(DeliveryId("D-9")),
            Delivery::keeper.bind(2L),
            Delivery::source.bind("farm"),
            Delivery::sourceDeliveryId.bind("SD-1"),
            Delivery::deliveredAt.bind(now),
            Delivery::createdAt.bind(now),
        )

    rolledBack {
      assertEquals(listOf<Any?>("D-9"), column(statement, *values))
      assertEquals(
          emptyList(),
          column(statement, *values, Delivery::deliveryId.bind(DeliveryId("D-10"))),
      )
    }
  }

  @Test
  fun `permit insert requires the previous permit it names`() {
    val previous = alias("previous")
    val previousPermit = previous[Permit::permitId].bind(PermitId("P-2"))
    val previousVersion = previous[Permit::versionType].bind("ORIGINAL")

    val statement = insert {
      into(Permit::class)
      columns(
          Permit::permitId,
          Permit::previous,
          Permit::versionType,
          Permit::permitType,
          Permit::keeper,
          Permit::enclosure,
          Permit::fee,
          Permit::expiresAt,
          Permit::barcode,
          Permit::createdAt,
      )
      from {
        select(
            Permit::permitId.bound(),
            Permit::previous.bound().cast("BIGINT"),
            Permit::versionType.bound(),
            Permit::permitType.bound(),
            Permit::keeper.bound(),
            Permit::enclosure.bound(),
            Permit::fee.bound(),
            Permit::expiresAt.bound().cast("TIMESTAMPTZ"),
            Permit::barcode.bound(),
            Permit::createdAt.bound().cast("TIMESTAMPTZ"),
        ) {
          where(
              Permit::previous.bound().cast("BIGINT").isNull() or
                  exists(
                      select(1) {
                        from(Permit::class `as` previous)
                        where(
                            (previous[Permit::id] eq Permit::previous.bound()) and
                                eq(previousPermit) and
                                eq(previousVersion)
                        )
                      }
                  )
          )
        }
      }
      onConflict { doNothing() }
      returning(Permit::permitId, Permit::previous, Permit::createdAt)
    }
    val values =
        arrayOf(
            previousPermit,
            previousVersion,
            Permit::permitId.bind(PermitId("P-9")),
            Permit::previous.bind(3L),
            Permit::versionType.bind("RENEWAL"),
            Permit::permitType.bind(PermitType.RENOVATION),
            Permit::keeper.bind(1L),
            Permit::enclosure.bind(2L),
            Permit::fee.bind(90L),
            Permit::expiresAt.bind(null),
            Permit::barcode.bind("BC-9"),
            Permit::createdAt.bind(now),
        )

    rolledBack {
      assertEquals(
          emptyList(),
          rows(statement, *values, previous[Permit::versionType].bind("RENEWAL")),
      )
      assertEquals(listOf(listOf<Any?>("P-9", 3L, now)), rows(statement, *values))
    }
    rolledBack {
      assertEquals(
          listOf(listOf<Any?>("P-9", null, now)),
          rows(statement, *values, Permit::previous.bind(null)),
      )
    }
  }

  @Test
  fun `supply insert writes several rows`() {
    val row =
        arrayOf<Any>(
            Supply::enclosure.bound().cast("BIGINT"),
            Supply::permit.bound().cast("BIGINT"),
            Supply::name.bound(),
            Supply::description.bound(),
            Supply::quantity.bound(),
            Supply::unitPrice.bound(),
            Supply::amount.bound(),
            Supply::createdAt.bound().cast("TIMESTAMPTZ"),
            Supply::updatedAt.bound().cast("TIMESTAMPTZ"),
        )

    rolledBack {
      assertEquals(
          listOf(listOf<Any?>("rake", 12L, now), listOf<Any?>("rake", 12L, now)),
          rows(
              insert {
                into(Supply::class)
                columns(
                    Supply::enclosure,
                    Supply::permit,
                    Supply::name,
                    Supply::description,
                    Supply::quantity,
                    Supply::unitPrice,
                    Supply::amount,
                    Supply::createdAt,
                    Supply::updatedAt,
                )
                values(*row)
                values(*row)
                returning(Supply::name, Supply::unitPrice, Supply::createdAt)
              },
              Supply::enclosure.bind(1L),
              Supply::permit.bind(null),
              Supply::name.bind("rake"),
              Supply::description.bind("steel rake"),
              Supply::quantity.bind(1L),
              Supply::unitPrice.bind(12L),
              Supply::amount.bind(12L),
              Supply::createdAt.bind(now),
              Supply::updatedAt.bind(now),
          ),
      )
    }
  }

  @Test
  fun `visit insert returns the new visit`() {
    rolledBack {
      assertEquals(
          listOf<Any?>("V-9"),
          column(
              insert {
                into(Visit::class)
                columns(
                    Visit::enclosure,
                    Visit::zooId,
                    Visit::visitId,
                    Visit::ticketId,
                    Visit::visitType,
                    Visit::amount,
                    Visit::createdAt,
                )
                returning(Visit::visitId)
              },
              Visit::enclosure.bind(1L),
              Visit::zooId.bind("Z-1"),
              Visit::visitId.bind(VisitId("V-9")),
              Visit::ticketId.bind("T-9"),
              Visit::visitType.bind(VisitType.FEEDING),
              Visit::amount.bind(700L),
              Visit::createdAt.bind(now),
          ),
      )
    }
  }
}
