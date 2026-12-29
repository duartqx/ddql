package io.github.duartqx.ddql.jpa

import io.github.duartqx.ddql.DdqlConfig
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.As.`as`
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.Spec
import io.github.duartqx.ddql.sql.Where
import io.github.duartqx.ddql.sql.alias
import io.github.duartqx.ddql.sql.bind
import io.github.duartqx.ddql.sql.eq
import io.github.duartqx.ddql.sql.gte
import io.github.duartqx.ddql.sql.inner
import io.github.duartqx.ddql.sql.lte
import io.github.duartqx.ddql.sql.or
import io.github.duartqx.ddql.stmt
import io.github.duartqx.ddql.zoo.Enclosure
import io.github.duartqx.ddql.zoo.Feeding
import io.github.duartqx.ddql.zoo.Keeper
import io.github.duartqx.ddql.zoo.Visit
import io.github.duartqx.ddql.zoo.zooConverters
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private fun zooFeedings(
    badgeNumber: Long?,
    keeperId: String?,
    startDate: String?,
    endDate: String?,
    startServedDate: String?,
    endServedDate: String?,
    startBatchDate: String?,
    endBatchDate: String?,
): Spec = Spec {
  val k = alias("k")
  val f = alias("f")

  listOfNotNull(
          badgeNumber?.let { eq(k[Keeper::badgeNumber].bind("badge_number", it)) } or
              keeperId?.let { eq(k[Keeper::keeperId].bind("keeper_id", it)) },
          startDate?.let { gte(f[Feeding::createdAt].bind("start_date", it)) },
          endDate?.let { lte(f[Feeding::createdAt].bind("end_date", it)) },
          startServedDate?.let { gte(f[Feeding::servedAt].bind("start_served_date", it)) },
          endServedDate?.let { lte(f[Feeding::servedAt].bind("end_served_date", it)) },
          startBatchDate?.let { gte(f[Feeding::batchedAt].bind("start_batch_date", it)) },
          endBatchDate?.let { lte(f[Feeding::batchedAt].bind("end_batch_date", it)) },
      )
      .reduceOrNull(Where::and)
}

private const val CONDITION =
    "((((((((((((((k.badge_number = :badge_number) or (k.keeper_id = :keeper_id))) " +
        "and (f.created_at >= :start_date))) and (f.created_at <= :end_date))) " +
        "and (f.served_at >= :start_served_date))) and (f.served_at <= :end_served_date))) " +
        "and (f.batched_at >= :start_batch_date))) and (f.batched_at <= :end_batch_date))"

class SpecQueryTest {
  @BeforeTest
  fun installJpaStrategy() {
    DdqlConfig.useStrategy(JpaExprStrategy(converters = zooConverters))
  }

  @Test
  fun `spec builds the feeding query`() {
    val condition =
        zooFeedings(
                badgeNumber = 7,
                keeperId = "K-1",
                startDate = "2024-01-01",
                endDate = "2024-02-01",
                startServedDate = "2024-01-05",
                endServedDate = "2024-01-20",
                startBatchDate = "2024-01-10",
                endBatchDate = "2024-01-25",
            )
            .toWhere()!!

    val pt = alias("pt")
    val f = alias("f")
    val k = alias("k")
    val e = alias("e")

    val sql = stmt {
      select(
          f[Feeding::feedingId] `as` "id",
          e[Enclosure::enclosureId] `as` "enclosureId",
          f[Feeding::state] `as` "status",
      ) {
        from(Visit::class `as` pt)
        join(inner(Feeding::class `as` f) on (f[Feeding::visit] eq pt[Visit::id]))
        join(inner(Keeper::class `as` k) on (k[Keeper::id] eq f[Feeding::keeper]))
        join(inner(Enclosure::class `as` e) on (e[Enclosure::id] eq pt[Visit::enclosure]))
        where(condition)
        orderBy { desc(f[Feeding::createdAt]) }
        limit(50)
        offset(100)
      }
    }

    assertEquals(
        "select f.feeding_id as id, e.enclosure_id as enclosureId, f.state as status " +
            "from visits as pt " +
            "join feedings as f on f.visit_id = pt.id " +
            "join keepers as k on k.id = f.keeper_id " +
            "join enclosures as e on e.id = pt.enclosure_id " +
            "where $CONDITION order by f.created_at desc limit 50 offset 100",
        sql,
    )
    assertEquals(
        mapOf(
            "badge_number" to 7L,
            "keeper_id" to "K-1",
            "start_date" to "2024-01-01",
            "end_date" to "2024-02-01",
            "start_served_date" to "2024-01-05",
            "end_served_date" to "2024-01-20",
            "start_batch_date" to "2024-01-10",
            "end_batch_date" to "2024-01-25",
        ),
        condition.params,
    )
  }

  @Test
  fun `bind names the parameter after the qualified column and comparison`() {
    val f = alias("f")
    val where =
        gte(f[Feeding::createdAt].bind("2024-01-01")) and
            lte(f[Feeding::createdAt].bind("2024-02-01"))

    assertEquals(
        "((f.created_at >= :f_created_at_gte) and (f.created_at <= :f_created_at_lte))",
        where.toStatementString(),
    )
    assertEquals(
        mapOf("f_created_at_gte" to "2024-01-01", "f_created_at_lte" to "2024-02-01"),
        where.params,
    )
    assertEquals(
        "f.created_at = :f_created_at",
        eq(f[Feeding::createdAt].bind("2024-01-01")).toStatementString(),
    )
  }

  @Test
  fun `spec omits the condition when no filter is given`() {
    assertNull(zooFeedings(null, null, null, null, null, null, null, null).toWhere())
  }
}
