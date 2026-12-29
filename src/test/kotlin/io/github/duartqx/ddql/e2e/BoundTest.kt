package io.github.duartqx.ddql.e2e

import io.github.duartqx.ddql.e2e.fixtures.ZooTest
import io.github.duartqx.ddql.jpa.alias
import io.github.duartqx.ddql.jpa.bind
import io.github.duartqx.ddql.jpa.column
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.Where
import io.github.duartqx.ddql.sql.and
import io.github.duartqx.ddql.sql.bind
import io.github.duartqx.ddql.sql.eq
import io.github.duartqx.ddql.sql.exists
import io.github.duartqx.ddql.sql.gt
import io.github.duartqx.ddql.sql.gte
import io.github.duartqx.ddql.sql.`in`
import io.github.duartqx.ddql.sql.lt
import io.github.duartqx.ddql.sql.lte
import io.github.duartqx.ddql.sql.neq
import io.github.duartqx.ddql.sql.or
import io.github.duartqx.ddql.sql.where
import io.github.duartqx.ddql.zoo.Enclosure
import io.github.duartqx.ddql.zoo.Feeding
import io.github.duartqx.ddql.zoo.MealType
import io.github.duartqx.ddql.zoo.Visit
import io.github.duartqx.ddql.zoo.VisitId
import io.github.duartqx.ddql.zoo.VisitType
import kotlin.test.Test
import kotlin.test.assertEquals

class BoundTest : ZooTest() {
  private val v = alias(Visit::class, "v")

  private fun assertVisits(expected: List<String>, vararg conditions: Where?) =
      conditions.forEach { condition ->
        assertEquals<List<Any?>>(
            expected,
            column(
                select(v[Visit::visitId]) {
                  from(v)
                  where(condition)
                  orderBy { asc(v[Visit::visitId]) }
                },
                condition?.params.orEmpty(),
            ),
            "$condition",
        )
      }

  @Test
  fun `comparisons bind their value`() {
    val amount = Visit::amount.bind(300L)

    assertVisits(listOf("V-3"), eq(amount))
    assertVisits(listOf("V-1", "V-2", "V-4", "V-5", "V-6"), neq(amount))
    assertVisits(listOf("V-4", "V-5", "V-6"), gt(amount))
    assertVisits(listOf("V-3", "V-4", "V-5", "V-6"), gte(amount))
    assertVisits(listOf("V-1", "V-2"), lt(amount))
    assertVisits(listOf("V-1", "V-2", "V-3"), lte(amount))
  }

  @Test
  fun `string expression and property bind under a derived or a given name`() {
    assertVisits(
        listOf("V-3"),
        eq(Visit::amount.column.bind(300L)),
        eq(Visit::amount.column.bind("price", 300L)),
        eq(v[Visit::amount].bind(300L)),
        eq(v[Visit::amount].bind("price", 300L)),
        eq(Visit::amount.bind("price", 300L)),
    )
  }

  @Test
  fun `id enum and entity bind as their column values`() {
    val enclosure = Enclosure().apply { id = 3 }

    assertVisits(listOf("V-2"), eq(v[Visit::visitId].bind(VisitId("V-2"))))
    assertVisits(listOf("V-3", "V-6"), eq(v[Visit::visitType].bind(VisitType.PERMIT)))
    assertVisits(listOf("V-4"), eq(v[Visit::enclosure].bind(enclosure)))
  }

  @Test
  fun `in binds a list of ids and a list of entities`() {
    val enclosures = listOf(2L, 3L).map { Enclosure().apply { id = it } }

    assertVisits(
        listOf("V-1", "V-6"),
        `in`(v[Visit::visitId].bind(listOf(VisitId("V-1"), VisitId("V-6")))),
    )
    assertVisits(listOf("V-2", "V-4", "V-6"), `in`(v[Visit::enclosure].bind(enclosures)))
  }

  @Test
  fun `where takes an exists check with its bindings`() {
    val f = alias(Feeding::class, "f")
    val feedings =
        select(f[Feeding::id]) {
          from(f)
          where(f[Feeding::visit] eq v[Visit::id])
        }
    val dinner = eq(f[Feeding::mealType].bind(MealType.DINNER))

    assertVisits(listOf("V-2", "V-4"), Where(exists(feedings where dinner), dinner.params))
    assertVisits(
        listOf("V-1", "V-3", "V-5", "V-6"),
        Where(!exists(feedings where dinner), dinner.params),
    )
  }

  @Test
  fun `and and or join conditions and skip null`() {
    val cheap = lt(v[Visit::amount].bind(200L))
    val expensive = gt(v[Visit::amount].bind(500L))
    val firstZoo = eq(v[Visit::zooId].bind("Z-1"))
    val absent: Where? = null

    assertVisits(listOf("V-1", "V-6"), cheap or expensive)
    assertVisits(
        listOf("V-1"),
        (cheap or expensive) and firstZoo,
        cheap or absent,
        absent and cheap,
    )
    assertVisits(listOf("V-1", "V-2", "V-3", "V-4", "V-5", "V-6"), absent or absent)
  }
}
