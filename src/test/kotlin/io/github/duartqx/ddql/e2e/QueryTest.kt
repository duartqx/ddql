package io.github.duartqx.ddql.e2e

import io.github.duartqx.ddql.e2e.fixtures.ZooTest
import io.github.duartqx.ddql.fixtures.concurrently
import io.github.duartqx.ddql.jpa.alias
import io.github.duartqx.ddql.jpa.gt
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.Null.isNull
import io.github.duartqx.ddql.sql.and
import io.github.duartqx.ddql.sql.bind
import io.github.duartqx.ddql.sql.eq
import io.github.duartqx.ddql.sql.gte
import io.github.duartqx.ddql.sql.inner
import io.github.duartqx.ddql.sql.where
import io.github.duartqx.ddql.zoo.Enclosure
import io.github.duartqx.ddql.zoo.Visit
import kotlin.test.Test
import kotlin.test.assertEquals

private const val TRANSACTIONS = 25

class QueryTest : ZooTest() {
  private val v = alias(Visit::class, "v")
  private val e = alias(Enclosure::class, "e")

  private val visits =
      select(v[Visit::zooId], v[Visit::amount]) {
        from(v)
        join(inner(e) on (e[Enclosure::id] eq v[Visit::enclosure]))
        where(e[Enclosure::renovatedAt].isNull())
        orderBy { asc(v[Visit::amount]) }
        limit(":limit")
        offset(":offset")
      }

  private val firstPage = mapOf("limit" to 10, "offset" to 0)

  private val zooAmounts =
      mapOf(
          "Z-1" to listOf(100L, 200L, 300L),
          "Z-2" to listOf(500L, 600L),
      )

  @Test
  fun `a base reads the rows of each condition it receives`() {
    val expensive = eq(v[Visit::zooId].bind("Z-1")) and gte(v[Visit::amount].bind(200L))

    assertEquals(
        listOf(listOf<Any?>("Z-1", 200L), listOf<Any?>("Z-1", 300L)),
        rows(visits where expensive, expensive.params + firstPage),
    )
    assertEquals(
        listOf(listOf<Any?>("Z-2", 600L)),
        rows(visits where (Visit::amount gt 500), firstPage),
    )
    assertEquals(5, rows(visits where null, firstPage).size)
  }

  @Test
  fun `concurrent transactions that share a base read only their own zoo`() {
    val zoos = zooAmounts.toList()

    concurrently { thread ->
      repeat(TRANSACTIONS) { transaction ->
        val (zooId, amounts) = zoos[(thread + transaction) % zoos.size]
        val zooCondition = eq(v[Visit::zooId].bind("zoo_$thread", zooId))
        val zooVisits = visits where zooCondition

        rolledBack {
          assertEquals(
              amounts.map { listOf<Any?>(zooId, it) },
              rows(zooVisits, zooCondition.params + firstPage),
          )
        }
      }
    }
  }
}
