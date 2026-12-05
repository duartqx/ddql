package io.github.duartqx.ddql.hibernate

import io.github.duartqx.ddql.DdqlConfig
import io.github.duartqx.ddql.expr.As.`as`
import io.github.duartqx.ddql.expr.Eq.eq
import io.github.duartqx.ddql.expr.Spec
import io.github.duartqx.ddql.expr.Where
import io.github.duartqx.ddql.expr.alias
import io.github.duartqx.ddql.expr.bind
import io.github.duartqx.ddql.expr.eq
import io.github.duartqx.ddql.expr.gte
import io.github.duartqx.ddql.expr.lte
import io.github.duartqx.ddql.expr.or
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.inner
import io.github.duartqx.ddql.stmt
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private class ZooVisit {
  var id: Long = 0

  var enclosureId: Long = 0
}

private class ZooFeeding {
  var id: Long = 0

  var feedingId: String = ""

  var visitId: Long = 0

  var keeperId: Long = 0

  var state: String = ""

  var createdAt: String = ""

  var servedAt: String = ""

  var batchedAt: String = ""
}

private class ZooKeeper {
  var id: Long = 0

  var accountId: Long = 0

  var keeperId: String = ""
}

private class ZooEnclosure {
  var id: Long = 0

  var enclosureId: String = ""
}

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
          accountId?.let { eq(k[ZooKeeper::accountId].bind("account_id", it)) } or
              keeperId?.let { eq(k[ZooKeeper::keeperId].bind("keeper_id", it)) },
          startDate?.let { gte(f[ZooFeeding::createdAt].bind("start_date", it)) },
          endDate?.let { lte(f[ZooFeeding::createdAt].bind("end_date", it)) },
          startServedDate?.let { gte(f[ZooFeeding::servedAt].bind("start_served_date", it)) },
          endServedDate?.let { lte(f[ZooFeeding::servedAt].bind("end_served_date", it)) },
          startBatchDate?.let { gte(f[ZooFeeding::batchedAt].bind("start_batch_date", it)) },
          endBatchDate?.let { lte(f[ZooFeeding::batchedAt].bind("end_batch_date", it)) },
      )
      .reduceOrNull(Where::and)
}

private const val CONDITION =
    "(((((((k.account_id = :account_id or k.keeper_id = :keeper_id) and f.created_at >= :start_date) " +
        "and f.created_at <= :end_date) and f.served_at >= :start_served_date) " +
        "and f.served_at <= :end_served_date) and f.batched_at >= :start_batch_date) " +
        "and f.batched_at <= :end_batch_date)"

class SpecQueryTest {
  private val default = DdqlConfig.strategy

  @BeforeTest
  fun installHibernateStrategy() {
    DdqlConfig.strategy = HibernateExprStrategy()
  }

  @AfterTest
  fun restoreDefaultStrategy() {
    DdqlConfig.strategy = default
  }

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
          f[ZooFeeding::feedingId] `as` "id",
          e[ZooEnclosure::enclosureId] `as` "enclosureId",
          f[ZooFeeding::state] `as` "status",
      ) {
        from(ZooVisit::class `as` pt)
        join(inner(ZooFeeding::class `as` f) on (f[ZooFeeding::visitId] eq pt[ZooVisit::id]))
        join(inner(ZooKeeper::class `as` k) on (k[ZooKeeper::id] eq f[ZooFeeding::keeperId]))
        join(
            inner(ZooEnclosure::class `as` e) on (e[ZooEnclosure::id] eq pt[ZooVisit::enclosureId])
        )
        where(condition)
        orderBy { desc(f[ZooFeeding::createdAt]) }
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
