package io.github.duartqx.ddql.e2e

import io.github.duartqx.ddql.JoinStatement
import io.github.duartqx.ddql.e2e.fixtures.ZooTest
import io.github.duartqx.ddql.jpa.alias
import io.github.duartqx.ddql.jpa.column
import io.github.duartqx.ddql.jpa.eq
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.As.`as`
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.alias
import io.github.duartqx.ddql.sql.count
import io.github.duartqx.ddql.sql.cross
import io.github.duartqx.ddql.sql.crossLateral
import io.github.duartqx.ddql.sql.full
import io.github.duartqx.ddql.sql.inner
import io.github.duartqx.ddql.sql.innerLateral
import io.github.duartqx.ddql.sql.left
import io.github.duartqx.ddql.sql.leftLateral
import io.github.duartqx.ddql.sql.natural
import io.github.duartqx.ddql.sql.right
import io.github.duartqx.ddql.zoo.Animal
import io.github.duartqx.ddql.zoo.Enclosure
import io.github.duartqx.ddql.zoo.Feeding
import io.github.duartqx.ddql.zoo.Permit
import io.github.duartqx.ddql.zoo.Visit
import kotlin.test.Test
import kotlin.test.assertEquals

class JoinTest : ZooTest() {
  private val v = alias(Visit::class, "v")
  private val f = alias(Feeding::class, "f")
  private val p = alias(Permit::class, "p")

  private val sameVisit = f[Feeding::visit] eq v[Visit::id]

  private val lateralFeedings =
      select {
        from(Feeding::class)
        where(Feeding::visit eq v[Visit::id])
      } `as` f

  private val fedVisits =
      listOf(
          listOf<Any?>("V-1", "F-1"),
          listOf<Any?>("V-2", "F-2"),
          listOf<Any?>("V-4", "F-4"),
          listOf<Any?>("V-5", "F-5"),
      )

  private val everyVisit =
      listOf(
          listOf<Any?>("V-1", "F-1"),
          listOf<Any?>("V-2", "F-2"),
          listOf<Any?>("V-3", null),
          listOf<Any?>("V-4", "F-4"),
          listOf<Any?>("V-5", "F-5"),
          listOf<Any?>("V-6", null),
      )

  private fun visitFeedings(join: JoinStatement) =
      rows(
          select(v[Visit::visitId], f[Feeding::feedingId]) {
            from(v)
            join(join)
            orderBy { asc(v[Visit::visitId]) }
          }
      )

  @Test
  fun `inner join reads the visits with a feeding`() {
    assertEquals(fedVisits, visitFeedings(inner(f) on sameVisit))
  }

  @Test
  fun `left join keeps the visits without a feeding`() {
    assertEquals(everyVisit, visitFeedings(left(f) on sameVisit))
  }

  @Test
  fun `right join keeps the visits without a feeding`() {
    assertEquals(
        everyVisit,
        rows(
            select(v[Visit::visitId], f[Feeding::feedingId]) {
              from(f)
              join(right(v) on sameVisit)
              orderBy { asc(v[Visit::visitId]) }
            }
        ),
    )
  }

  @Test
  fun `full join keeps the rows of both sides`() {
    assertEquals(
        listOf(
            listOf<Any?>("F-1", null),
            listOf<Any?>("F-2", null),
            listOf<Any?>("F-4", null),
            listOf<Any?>("F-5", null),
            listOf<Any?>(null, "P-0"),
            listOf<Any?>(null, "P-1"),
            listOf<Any?>(null, "P-2"),
        ),
        rows(
            select(f[Feeding::feedingId], p[Permit::permitId]) {
              from(f)
              join(full(p) on (p[Permit::visit] eq f[Feeding::visit]))
              orderBy { asc(f[Feeding::feedingId]) asc p[Permit::permitId] }
            }
        ),
    )
  }

  @Test
  fun `join using merges the shared column`() {
    assertEquals(
        listOf(1L, 2L, 3L, 4L, 5L, 6L, null),
        column(
            select(Feeding::visit) {
              from(Feeding::class)
              join(full(Permit::class).using(Permit::visit))
              orderBy { asc(Feeding::visit) }
            }
        ),
    )
  }

  @Test
  fun `cross join pairs every row`() {
    assertEquals(
        listOf<Any?>(6L),
        column(
            select(count()) {
              from(Enclosure::class)
              join(cross(Animal::class))
            }
        ),
    )
  }

  @Test
  fun `natural join matches the columns with the same name`() {
    assertEquals(
        listOf(
            listOf<Any?>("V-1", "OPEN"),
            listOf<Any?>("V-2", "OPEN"),
            listOf<Any?>("V-3", "OPEN"),
            listOf<Any?>("V-4", "CLOSED"),
            listOf<Any?>("V-5", "OPEN"),
            listOf<Any?>("V-6", "OPEN"),
        ),
        rows(
            select(Visit::visitId, Enclosure::state) {
              from(select(Visit::visitId, Visit::enclosure) { from(Visit::class) } `as` v)
              join(
                  natural(
                      select(Enclosure::id `as` Visit::enclosure.column, Enclosure::state) {
                        from(Enclosure::class)
                      } `as` alias("e")
                  )
              )
              orderBy { asc(Visit::visitId) }
            }
        ),
    )
  }

  @Test
  fun `lateral joins read the current row`() {
    assertEquals(fedVisits, visitFeedings(innerLateral(lateralFeedings) on true))
    assertEquals(everyVisit, visitFeedings(leftLateral(lateralFeedings) on true))
    assertEquals(fedVisits, visitFeedings(crossLateral(lateralFeedings)))
  }
}
