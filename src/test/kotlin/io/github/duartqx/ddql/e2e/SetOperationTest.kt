package io.github.duartqx.ddql.e2e

import io.github.duartqx.ddql.e2e.fixtures.ZooTest
import io.github.duartqx.ddql.jpa.bind
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.SetOperation
import io.github.duartqx.ddql.sql.eq
import io.github.duartqx.ddql.sql.except
import io.github.duartqx.ddql.sql.exceptAll
import io.github.duartqx.ddql.sql.intersect
import io.github.duartqx.ddql.sql.intersectAll
import io.github.duartqx.ddql.sql.union
import io.github.duartqx.ddql.sql.unionAll
import io.github.duartqx.ddql.sql.values
import io.github.duartqx.ddql.zoo.Visit
import kotlin.test.Test
import kotlin.test.assertEquals

class SetOperationTest : ZooTest() {
  private val inFirstZoo = eq(Visit::zooId.bind("first_zoo", "Z-1"))
  private val inSecondZoo = eq(Visit::zooId.bind("second_zoo", "Z-2"))

  /** Holds the enclosures 1, 1, 2, and 3. */
  private val firstZoo =
      select(Visit::enclosure) {
        from(Visit::class)
        where(inFirstZoo)
      }

  /** Holds the enclosures 1 and 2. */
  private val secondZoo =
      select(Visit::enclosure) {
        from(Visit::class)
        where(inSecondZoo)
      }

  private fun enclosures(operation: SetOperation) =
      column(
          operation.orderBy { asc(Visit::enclosure) },
          inFirstZoo.params + inSecondZoo.params,
      )

  @Test
  fun `union reads each row once and union all keeps the duplicates`() {
    assertEquals(listOf<Any?>(1L, 2L, 3L), enclosures(firstZoo union secondZoo))
    assertEquals(listOf<Any?>(1L, 1L, 1L, 2L, 2L, 3L), enclosures(firstZoo unionAll secondZoo))
  }

  @Test
  fun `intersect reads the shared rows`() {
    assertEquals(listOf<Any?>(1L, 2L), enclosures(firstZoo intersect secondZoo))
    assertEquals(listOf<Any?>(1L, 1L, 2L, 3L), enclosures(firstZoo intersectAll firstZoo))
  }

  @Test
  fun `except removes the rows of the second branch`() {
    assertEquals(listOf<Any?>(3L), enclosures(firstZoo except secondZoo))
    assertEquals(listOf<Any?>(1L, 3L), enclosures(firstZoo exceptAll secondZoo))
  }

  @Test
  fun `limit and offset page the combined result`() {
    assertEquals(
        listOf<Any?>(2L, 2L),
        enclosures((firstZoo unionAll secondZoo).limit(2).offset(3)),
    )
  }

  @Test
  fun `set operations nest`() {
    assertEquals(
        listOf<Any?>(3L, 9L),
        enclosures((firstZoo except secondZoo) union values(9)),
    )
  }
}
