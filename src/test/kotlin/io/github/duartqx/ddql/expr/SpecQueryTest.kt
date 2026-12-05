package io.github.duartqx.ddql.expr

import io.github.duartqx.ddql.expr.As.`as`
import io.github.duartqx.ddql.expr.Eq.eq
import io.github.duartqx.ddql.expr.eq
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.inner
import io.github.duartqx.ddql.stmt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private fun zooFeedings(
    accountId: Long?,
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
          accountId?.let { eq(k["account_id"].bind("account_id", it)) } or
              keeperId?.let { eq(k["keeper_id"].bind("keeper_id", it)) },
          startDate?.let { gte(f["created_at"].bind("start_date", it)) },
          endDate?.let { lte(f["created_at"].bind("end_date", it)) },
          startServedDate?.let { gte(f["served_at"].bind("start_served_date", it)) },
          endServedDate?.let { lte(f["served_at"].bind("end_served_date", it)) },
          startBatchDate?.let { gte(f["batched_at"].bind("start_batch_date", it)) },
          endBatchDate?.let { lte(f["batched_at"].bind("end_batch_date", it)) },
      )
      .reduceOrNull(Where::and)
}

private const val CONDITION =
    "(((((((k.account_id = :account_id or k.keeper_id = :keeper_id) and f.created_at >= :start_date) " +
        "and f.created_at <= :end_date) and f.served_at >= :start_served_date) " +
        "and f.served_at <= :end_served_date) and f.batched_at >= :start_batch_date) " +
        "and f.batched_at <= :end_batch_date)"

class SpecQueryTest {
  @Test
  fun `spec builds the feeding query`() {
    val condition =
        zooFeedings(
                accountId = 7,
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
          "f.feeding_id" `as` "id",
          "e.enclosure_id" `as` "enclosureId",
          "f.state" `as` "status",
      ) {
        from("zoo_visits" `as` pt)
        join(inner("zoo_feedings" `as` f) on ("f.visit_id" eq "pt.id"))
        join(inner("zoo_keepers" `as` k) on ("k.id" eq "f.keeper_id"))
        join(inner("zoo_enclosures" `as` e) on ("e.id" eq "pt.enclosure_id"))
        where(condition)
        orderBy { desc("f.created_at") }
        limit(50)
        offset(100)
      }
    }

    assertEquals(
        "select f.feeding_id as id, e.enclosure_id as enclosureId, f.state as status " +
            "from zoo_visits as pt " +
            "join zoo_feedings as f on f.visit_id = pt.id " +
            "join zoo_keepers as k on k.id = f.keeper_id " +
            "join zoo_enclosures as e on e.id = pt.enclosure_id " +
            "where $CONDITION order by f.created_at desc limit 50 offset 100",
        sql,
    )
    assertEquals(
        mapOf(
            "account_id" to 7L,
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
  fun `spec omits the condition when no filter is given`() {
    assertNull(zooFeedings(null, null, null, null, null, null, null, null).toWhere())
  }
}
