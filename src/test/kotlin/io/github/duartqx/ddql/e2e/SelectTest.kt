package io.github.duartqx.ddql.e2e

import io.github.duartqx.ddql.e2e.fixtures.ZooTest
import io.github.duartqx.ddql.jpa.`as`
import io.github.duartqx.ddql.jpa.column
import io.github.duartqx.ddql.jpa.eq
import io.github.duartqx.ddql.jpa.table
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.As.`as`
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.alias
import io.github.duartqx.ddql.sql.distinct
import io.github.duartqx.ddql.sql.first
import io.github.duartqx.ddql.sql.lateral
import io.github.duartqx.ddql.sql.next
import io.github.duartqx.ddql.sql.table
import io.github.duartqx.ddql.sql.values
import io.github.duartqx.ddql.stmt
import io.github.duartqx.ddql.zoo.Animal
import io.github.duartqx.ddql.zoo.Keeper
import io.github.duartqx.ddql.zoo.Visit
import io.github.duartqx.ddql.zoo.ZooDatabase
import kotlin.test.Test
import kotlin.test.assertEquals

class SelectTest : ZooTest() {
  private val keepers = listOf(listOf<Any?>(1L, 7L, "K-1"), listOf<Any?>(2L, 8L, "K-2"))

  @Test
  fun `select without columns reads every column`() {
    assertEquals(
        keepers,
        rows(
            select {
              from(Keeper::class)
              orderBy { asc(Keeper::id) }
            }
        ),
    )
  }

  @Test
  fun `where with null reads every row`() {
    assertEquals(
        6,
        rows(
                select(Visit::id) {
                  from(Visit::class)
                  where(null)
                }
            )
            .size,
    )
  }

  @Test
  fun `distinct reads each value once`() {
    assertEquals(
        listOf<Any?>("Z-1", "Z-2"),
        column(
            select(distinct(Visit::zooId)) {
              from(Visit::class)
              orderBy { asc(Visit::zooId) }
            }
        ),
    )
  }

  @Test
  fun `distinct on reads the newest visit of each enclosure`() {
    assertEquals(
        listOf<Any?>("V-5", "V-6", "V-4"),
        column(
            select(distinct(Visit::visitId) on Visit::enclosure) {
              from(Visit::class)
              orderBy { asc(Visit::enclosure) desc Visit::createdAt }
            }
        ),
    )
    assertEquals(
        listOf<Any?>("V-5", "V-3", "V-2", "V-6", "V-4"),
        column(
            select(distinct(Visit::visitId).on(Visit::enclosure, Visit::visitType)) {
              from(Visit::class)
              orderBy { asc(Visit::enclosure) asc Visit::visitType desc Visit::createdAt }
            }
        ),
    )
  }

  @Test
  fun `limit and offset page the rows`() {
    assertEquals(
        listOf<Any?>(200L, 300L),
        column(
            select(Visit::amount) {
              from(Visit::class)
              orderBy { asc(Visit::amount) }
              limit(2)
              offset(1)
            }
        ),
    )
  }

  @Test
  fun `fetch reads the exact count or includes the ties`() {
    assertEquals(
        listOf<Any?>(100L, 200L),
        column(
            select(Visit::amount) {
              from(Visit::class)
              orderBy { asc(Visit::amount) }
              fetch(first(2).only())
            }
        ),
    )
    assertEquals(
        listOf<Any?>("Z-1", "Z-1", "Z-1", "Z-1"),
        column(
            select(Visit::zooId) {
              from(Visit::class)
              orderBy { asc(Visit::zooId) }
              fetch(next(1).withTies())
            }
        ),
    )
  }

  @Test
  fun `order by places nulls first or last`() {
    assertEquals(
        listOf(null, "TAG-1"),
        column(
            select(Animal::tagId) {
              from(Animal::class)
              orderBy { asc(Animal::tagId) nulls first }
            }
        ),
    )
    assertEquals(
        listOf("TAG-1", null),
        column(
            select(Animal::tagId) {
              from(Animal::class)
              orderBy { desc(Animal::tagId) nulls last }
            }
        ),
    )
  }

  @Test
  fun `order by sorts with an operator`() {
    assertEquals(
        listOf<Any?>(600L, 500L, 400L, 300L, 200L, 100L),
        column(
            select(Visit::amount) {
              from(Visit::class)
              orderBy { using(Visit::amount, ">") }
            }
        ),
    )
  }

  @Test
  fun `several order by clauses sort in the order they were added`() {
    assertEquals(
        listOf<Any?>("V-6", "V-5", "V-4", "V-3", "V-2", "V-1"),
        column(
            select(Visit::visitId) {
              from(Visit::class)
              orderBy { desc(Visit::zooId) }
              orderBy { desc(Visit::amount) }
            }
        ),
    )
  }

  @Test
  fun `stmt renders a query over names and aliases`() {
    val a = alias("a")
    val sql = stmt {
      select(a[Animal::tagId], a[Animal::state] `as` "health") {
        from(Animal::class.table `as` a)
        where(eq(Animal::tagId))
      }
    }

    assertEquals(
        listOf(mapOf<String, Any?>("a_tag_id" to "TAG-1", "health" to "HEALTHY")),
        ZooDatabase.jdbc.queryForList(sql, mapOf(Animal::tagId.column to "TAG-1")),
    )
    assertEquals(
        listOf<Any?>("K-1"),
        column(
            select(Keeper::keeperId `as` "name") {
              from(Keeper::class)
              where(Keeper::id eq 1)
            }
        ),
    )
  }

  @Test
  fun `from reads a subquery`() {
    val newest = alias("newest")

    assertEquals(
        listOf<Any?>(500L, 600L),
        column(
            select(newest[Visit::amount]) {
              from(
                  select(Visit::amount) {
                    from(Visit::class)
                    orderBy { desc(Visit::createdAt) }
                    limit(2)
                  } `as` newest
              )
              orderBy { asc(newest[Visit::amount]) }
            }
        ),
    )
  }

  @Test
  fun `from reads a lateral subquery`() {
    val k = alias("k")

    assertEquals(
        listOf<Any?>("K-1", "K-2"),
        column(
            select(k[Keeper::keeperId]) {
              from(lateral(select(Keeper::keeperId) { from(Keeper::class) } `as` k))
              orderBy { asc(k[Keeper::keeperId]) }
            }
        ),
    )
  }

  @Test
  fun `values reads its rows alone and as a from item`() {
    val pairs = listOf(listOf<Any?>(1, 2), listOf<Any?>(3, 4))

    assertEquals(pairs, rows(values(1, 2).add(3, 4)))
    assertEquals(pairs, rows(select { from(values(1, 2).add(3, 4) `as` "pairs") }))
  }

  @Test
  fun `table reads its rows alone and as a from item`() {
    assertEquals(keepers.toSet(), rows(table(Keeper::class)).toSet())
    assertEquals(keepers.toSet(), rows(select { from(table(Keeper::class) `as` "k") }).toSet())
  }
}
