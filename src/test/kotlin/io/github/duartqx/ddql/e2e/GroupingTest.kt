package io.github.duartqx.ddql.e2e

import io.github.duartqx.ddql.e2e.fixtures.ZooTest
import io.github.duartqx.ddql.jpa.bind
import io.github.duartqx.ddql.jpa.bound
import io.github.duartqx.ddql.jpa.eq
import io.github.duartqx.ddql.jpa.neq
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.Cast.cast
import io.github.duartqx.ddql.sql.Filter.filter
import io.github.duartqx.ddql.sql.Gt.gt
import io.github.duartqx.ddql.sql.avg
import io.github.duartqx.ddql.sql.count
import io.github.duartqx.ddql.sql.cube
import io.github.duartqx.ddql.sql.groupingSets
import io.github.duartqx.ddql.sql.max
import io.github.duartqx.ddql.sql.min
import io.github.duartqx.ddql.sql.rollup
import io.github.duartqx.ddql.sql.sum
import io.github.duartqx.ddql.zoo.Feeding
import io.github.duartqx.ddql.zoo.Visit
import io.github.duartqx.ddql.zoo.VisitType
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals

class GroupingTest : ZooTest() {
  private val zooTotals = listOf(listOf<Any?>("Z-1", null, 4L), listOf<Any?>("Z-2", null, 2L))

  private val typeTotals =
      listOf(listOf<Any?>(null, "FEEDING", 4L), listOf<Any?>(null, "PERMIT", 2L))

  private val pairTotals =
      listOf(
          listOf<Any?>("Z-1", "FEEDING", 3L),
          listOf<Any?>("Z-1", "PERMIT", 1L),
          listOf<Any?>("Z-2", "FEEDING", 1L),
          listOf<Any?>("Z-2", "PERMIT", 1L),
      )

  private val grandTotal = listOf(listOf<Any?>(null, null, 6L))

  private fun visitCounts(vararg grouping: Any) =
      rows(
              select(Visit::zooId, Visit::visitType, count()) {
                from(Visit::class)
                groupBy(*grouping)
              }
          )
          .toSet()

  @Test
  fun `group by with having keeps the matching groups`() {
    assertEquals(
        listOf(listOf<Any?>("Z-1", BigDecimal(1000))),
        rows(
            select(Visit::zooId, sum(Visit::amount)) {
              from(Visit::class)
              groupBy(Visit::zooId)
              having(count() gt 2)
            }
        ),
    )
  }

  @Test
  fun `group by takes several columns`() {
    assertEquals(pairTotals.toSet(), visitCounts(Visit::zooId, Visit::visitType))
  }

  @Test
  fun `aggregates read the feedings`() {
    assertEquals(
        listOf(listOf<Any?>(4L, 3L, BigDecimal(2400), 600L, 300L, 900L)),
        rows(
            select(
                count(),
                count(Feeding::servedGrams),
                sum(Feeding::requestedGrams),
                avg(Feeding::requestedGrams).cast("BIGINT"),
                min(Feeding::requestedGrams),
                max(Feeding::requestedGrams),
            ) {
              from(Feeding::class)
            }
        ),
    )
  }

  @Test
  fun `filter limits the rows of one aggregate`() {
    assertEquals(
        listOf(listOf<Any?>(6L, 2L, 4L)),
        rows(
            select(
                count(),
                count() filter (Visit::visitType eq Visit::visitType.bound()),
                "${count()}" filter (Visit::visitType neq Visit::visitType.bound()),
            ) {
              from(Visit::class)
            },
            Visit::visitType.bind(VisitType.PERMIT),
        ),
    )
  }

  @Test
  fun `rollup adds the subtotals and the grand total`() {
    assertEquals(
        (pairTotals + zooTotals + grandTotal).toSet(),
        visitCounts(rollup(Visit::zooId, Visit::visitType)),
    )
  }

  @Test
  fun `cube adds the totals of every combination`() {
    assertEquals(
        (pairTotals + zooTotals + typeTotals + grandTotal).toSet(),
        visitCounts(cube(Visit::zooId, Visit::visitType)),
    )
  }

  @Test
  fun `grouping sets read exactly the given sets`() {
    assertEquals(
        (zooTotals + typeTotals + grandTotal).toSet(),
        visitCounts(groupingSets(listOf(Visit::zooId), listOf(Visit::visitType), emptyList<Any>())),
    )
  }
}
