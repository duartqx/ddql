package io.github.duartqx.ddql.e2e

import io.github.duartqx.ddql.e2e.fixtures.ZooTest
import io.github.duartqx.ddql.jpa.bind
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.Cast.cast
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.Over.over
import io.github.duartqx.ddql.sql.Window
import io.github.duartqx.ddql.sql.count
import io.github.duartqx.ddql.sql.cumeDist
import io.github.duartqx.ddql.sql.currentRow
import io.github.duartqx.ddql.sql.denseRank
import io.github.duartqx.ddql.sql.distinct
import io.github.duartqx.ddql.sql.firstValue
import io.github.duartqx.ddql.sql.following
import io.github.duartqx.ddql.sql.lag
import io.github.duartqx.ddql.sql.lastValue
import io.github.duartqx.ddql.sql.lead
import io.github.duartqx.ddql.sql.nthValue
import io.github.duartqx.ddql.sql.ntile
import io.github.duartqx.ddql.sql.percentRank
import io.github.duartqx.ddql.sql.preceding
import io.github.duartqx.ddql.sql.rank
import io.github.duartqx.ddql.sql.rowNumber
import io.github.duartqx.ddql.sql.sum
import io.github.duartqx.ddql.sql.unboundedFollowing
import io.github.duartqx.ddql.sql.unboundedPreceding
import io.github.duartqx.ddql.sql.window
import io.github.duartqx.ddql.zoo.Visit
import kotlin.test.Test
import kotlin.test.assertEquals

class WindowTest : ZooTest() {
  private val firstZoo = Visit::zooId.bind("Z-1")

  /** Sums the amounts 100, 200, 300, and 400 of the first zoo over the frame of each row. */
  private fun sums(window: Window.() -> Unit) =
      column(
          select(sum(Visit::amount).over(window).cast("BIGINT")) {
            from(Visit::class)
            where(eq(Visit::zooId))
            orderBy { asc(Visit::amount) }
          },
          firstZoo,
      )

  @Test
  fun `ranking functions rank the tied rows`() {
    val byType = window { orderBy { asc(Visit::visitType) } }

    assertEquals(
        listOf(
            listOf<Any?>("FEEDING", 1L, 1L, 0.0, 4.0 / 6),
            listOf<Any?>("PERMIT", 5L, 2L, 0.8, 1.0),
        ),
        rows(
            select(
                distinct(Visit::visitType),
                rank() over byType,
                denseRank() over byType,
                percentRank() over byType,
                "${cumeDist()}" over byType,
            ) {
              from(Visit::class)
              orderBy { asc(Visit::visitType) }
            }
        ),
    )
  }

  @Test
  fun `row number and ntile split each partition`() {
    assertEquals(
        listOf(
            listOf<Any?>("V-1", 1L, 1),
            listOf<Any?>("V-2", 2L, 1),
            listOf<Any?>("V-3", 3L, 2),
            listOf<Any?>("V-4", 4L, 2),
            listOf<Any?>("V-5", 1L, 1),
            listOf<Any?>("V-6", 2L, 2),
        ),
        rows(
            select(
                Visit::visitId,
                rowNumber() over
                    {
                      partitionBy(Visit::zooId)
                      orderBy { asc(Visit::amount) }
                    },
                "${ntile(2)}" over
                    {
                      partitionBy(Visit::zooId)
                      orderBy { asc(Visit::amount) }
                    },
            ) {
              from(Visit::class)
              orderBy { asc(Visit::visitId) }
            }
        ),
    )
  }

  @Test
  fun `value functions read the other rows of the window`() {
    val byAmount = window("by_amount") { orderBy { asc(Visit::amount) } }

    assertEquals(
        listOf(
            listOf<Any?>(null, 0L, 200L, 300L, 100L, 100L, null),
            listOf<Any?>(100L, 0L, 300L, 400L, 100L, 200L, 200L),
            listOf<Any?>(200L, 100L, 400L, null, 100L, 300L, 200L),
            listOf<Any?>(300L, 200L, null, null, 100L, 400L, 200L),
        ),
        rows(
            select(
                lag(Visit::amount) over byAmount,
                lag(Visit::amount, 2, 0) over byAmount,
                lead(Visit::amount) over byAmount,
                lead(Visit::amount, 2) over byAmount,
                firstValue(Visit::amount) over byAmount,
                lastValue(Visit::amount) over byAmount,
                nthValue(Visit::amount, 2) over byAmount,
            ) {
              from(Visit::class)
              where(eq(Visit::zooId))
              window(byAmount)
              orderBy { asc(Visit::amount) }
            },
            firstZoo,
        ),
    )
  }

  @Test
  fun `select defines several named windows`() {
    val byZoo = window("by_zoo") { partitionBy(Visit::zooId) }

    assertEquals(
        listOf(
            listOf<Any?>("V-1", 4L, 1L),
            listOf<Any?>("V-2", 4L, 2L),
            listOf<Any?>("V-3", 4L, 3L),
            listOf<Any?>("V-4", 4L, 4L),
            listOf<Any?>("V-5", 2L, 5L),
            listOf<Any?>("V-6", 2L, 6L),
        ),
        rows(
            select(
                Visit::visitId,
                "${count()}" over byZoo,
                rowNumber() over window("by_amount") {},
            ) {
              from(Visit::class)
              window(byZoo)
              window("by_amount") { orderBy { asc(Visit::amount) } }
              orderBy { asc(Visit::visitId) }
            }
        ),
    )
  }

  @Test
  fun `rows frame counts rows`() {
    assertEquals(
        listOf<Any?>(300L, 600L, 900L, 700L),
        sums {
          orderBy { asc(Visit::amount) }
          rows { between(preceding(1)) and following(1) }
        },
    )
    assertEquals(
        listOf<Any?>(100L, 300L, 600L, 1000L),
        sums {
          orderBy { asc(Visit::amount) }
          rows { bound(unboundedPreceding()) }
        },
    )
    assertEquals(
        listOf<Any?>(1000L, 900L, 700L, 400L),
        sums {
          orderBy { asc(Visit::amount) }
          rows { between(currentRow()) and unboundedFollowing() }
        },
    )
  }

  @Test
  fun `range frame compares values`() {
    assertEquals(
        listOf<Any?>(100L, 300L, 500L, 700L),
        sums {
          orderBy { asc(Visit::amount) }
          range { between(preceding(100)) and currentRow() }
        },
    )
    assertEquals(
        listOf<Any?>(300L, 500L, 700L, 400L),
        sums {
          orderBy { asc(Visit::amount) }
          range { between(currentRow()) and following(100) }
        },
    )
    assertEquals(
        listOf<Any?>(1000L, 1000L, 1000L, 1000L),
        sums { range { between(unboundedPreceding()) and unboundedFollowing() } },
    )
  }

  @Test
  fun `groups frame counts groups of tied rows`() {
    assertEquals(
        listOf<Any?>(700L, 700L, 300L, 700L),
        sums {
          orderBy { asc(Visit::visitType) }
          groups { bound(currentRow()) }
        },
    )
    assertEquals(
        listOf<Any?>(700L, 700L, 1000L, 700L),
        sums {
          orderBy { asc(Visit::visitType) }
          groups { between(preceding(1)) and currentRow() }
        },
    )
    assertEquals(
        listOf<Any?>(1000L, 1000L, 300L, 1000L),
        sums {
          orderBy { asc(Visit::visitType) }
          groups { between(currentRow()) and following(1) }
        },
    )
    assertEquals(
        listOf<Any?>(1000L, 1000L, 1000L, 1000L),
        sums {
          orderBy { asc(Visit::visitType) }
          groups { between(unboundedPreceding()) and unboundedFollowing() }
        },
    )
  }
}
