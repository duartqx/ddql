package io.github.duartqx.ddql.e2e

import io.github.duartqx.ddql.e2e.fixtures.ZooTest
import io.github.duartqx.ddql.jpa.alias
import io.github.duartqx.ddql.jpa.bind
import io.github.duartqx.ddql.jpa.bound
import io.github.duartqx.ddql.jpa.column
import io.github.duartqx.ddql.jpa.eq
import io.github.duartqx.ddql.jpa.gt
import io.github.duartqx.ddql.jpa.gte
import io.github.duartqx.ddql.jpa.`in`
import io.github.duartqx.ddql.jpa.isDistinctFrom
import io.github.duartqx.ddql.jpa.isNotDistinctFrom
import io.github.duartqx.ddql.jpa.isNotNull
import io.github.duartqx.ddql.jpa.isNull
import io.github.duartqx.ddql.jpa.lt
import io.github.duartqx.ddql.jpa.lte
import io.github.duartqx.ddql.jpa.neq
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.AtTimeZone.atTimeZone
import io.github.duartqx.ddql.sql.Between.between
import io.github.duartqx.ddql.sql.Bound
import io.github.duartqx.ddql.sql.Cast.cast
import io.github.duartqx.ddql.sql.Collate.collate
import io.github.duartqx.ddql.sql.Distinct.Companion.isDistinctFrom
import io.github.duartqx.ddql.sql.Distinct.Companion.isNotDistinctFrom
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.Expr
import io.github.duartqx.ddql.sql.Gt.gt
import io.github.duartqx.ddql.sql.Gte.gte
import io.github.duartqx.ddql.sql.In.`in`
import io.github.duartqx.ddql.sql.Like.ilike
import io.github.duartqx.ddql.sql.Like.like
import io.github.duartqx.ddql.sql.Lt.lt
import io.github.duartqx.ddql.sql.Lte.lte
import io.github.duartqx.ddql.sql.Neq.neq
import io.github.duartqx.ddql.sql.Null.isNotNull
import io.github.duartqx.ddql.sql.Null.isNull
import io.github.duartqx.ddql.sql.all
import io.github.duartqx.ddql.sql.any
import io.github.duartqx.ddql.sql.avg
import io.github.duartqx.ddql.sql.case
import io.github.duartqx.ddql.sql.coalesce
import io.github.duartqx.ddql.sql.count
import io.github.duartqx.ddql.sql.currentTimestamp
import io.github.duartqx.ddql.sql.exists
import io.github.duartqx.ddql.sql.scalar
import io.github.duartqx.ddql.sql.some
import io.github.duartqx.ddql.zoo.Animal
import io.github.duartqx.ddql.zoo.Feeding
import io.github.duartqx.ddql.zoo.Visit
import java.sql.Timestamp
import kotlin.test.Test
import kotlin.test.assertEquals

class ExpressionTest : ZooTest() {
  private val v = alias(Visit::class, "v")

  private val amountName = Visit::amount.column
  private val amount = Expr(Visit::amount)
  private val boundAmount = Visit::amount.bound()

  private val tagName = Animal::tagId.column
  private val tag = Expr(Animal::tagId)
  private val boundTag = Animal::tagId.bound()

  private fun assertAmounts(expected: List<Long>, bounds: List<Bound>, vararg conditions: Any) =
      conditions.forEach { condition ->
        assertEquals<List<Any?>>(
            expected,
            column(
                select(v[Visit::amount]) {
                  from(v)
                  where(condition)
                  orderBy { asc(v[Visit::amount]) }
                },
                *bounds.toTypedArray(),
            ),
            "$condition",
        )
      }

  private fun assertAnimals(expected: List<Long>, bounds: List<Bound>, vararg conditions: Any) =
      conditions.forEach { condition ->
        assertEquals<List<Any?>>(
            expected,
            column(
                select(Animal::id) {
                  from(Animal::class)
                  where(condition)
                  orderBy { asc(Animal::id) }
                },
                *bounds.toTypedArray(),
            ),
            "$condition",
        )
      }

  private fun visitValue(expression: Any, params: Map<String, Any?> = emptyMap()) =
      column(
              select(expression) {
                from(Visit::class)
                where(Visit::id eq 1)
              },
              params,
          )
          .single()

  @Test
  fun `comparisons match in every form`() {
    val bounds = listOf(Visit::amount.bind(300L))

    assertAmounts(
        listOf(300),
        bounds,
        amountName eq boundAmount,
        amount eq boundAmount,
        eq(Visit::amount),
        Visit::amount eq boundAmount,
    )
    assertAmounts(
        listOf(100, 200, 400, 500, 600),
        bounds,
        amountName neq boundAmount,
        amount neq boundAmount,
        neq(Visit::amount),
        Visit::amount neq boundAmount,
    )
    assertAmounts(
        listOf(400, 500, 600),
        bounds,
        amountName gt boundAmount,
        amount gt boundAmount,
        gt(Visit::amount),
        Visit::amount gt boundAmount,
    )
    assertAmounts(
        listOf(300, 400, 500, 600),
        bounds,
        amountName gte boundAmount,
        amount gte boundAmount,
        gte(Visit::amount),
        Visit::amount gte boundAmount,
    )
    assertAmounts(
        listOf(100, 200),
        bounds,
        amountName lt boundAmount,
        amount lt boundAmount,
        lt(Visit::amount),
        Visit::amount lt boundAmount,
    )
    assertAmounts(
        listOf(100, 200, 300),
        bounds,
        amountName lte boundAmount,
        amount lte boundAmount,
        lte(Visit::amount),
        Visit::amount lte boundAmount,
    )
  }

  @Test
  fun `and and or combine conditions`() {
    assertAmounts(
        listOf(100, 500, 600),
        emptyList(),
        (Visit::amount lt 200) or (Visit::amount gt 400),
    )
    assertAmounts(
        listOf(300),
        emptyList(),
        (Visit::amount gt 200) and (Visit::amount lt 400),
    )
  }

  @Test
  fun `null checks match in every form`() {
    assertAnimals(
        listOf(2),
        emptyList(),
        tagName.isNull(),
        tag.isNull(),
        Animal::tagId.isNull(),
    )
    assertAnimals(
        listOf(1),
        emptyList(),
        tagName.isNotNull(),
        tag.isNotNull(),
        Animal::tagId.isNotNull(),
    )
  }

  @Test
  fun `distinct from compares null as a value`() {
    val tagged = listOf(Animal::tagId.bind("TAG-1"))
    val untagged = listOf(Animal::tagId.bind(null))
    val distinct =
        arrayOf<Any>(
            tagName isDistinctFrom boundTag,
            tag isDistinctFrom boundTag,
            isDistinctFrom(Animal::tagId),
            Animal::tagId isDistinctFrom boundTag,
        )
    val notDistinct =
        arrayOf<Any>(
            tagName isNotDistinctFrom boundTag,
            tag isNotDistinctFrom boundTag,
            tagName.isNotDistinctFrom(),
            tag.isNotDistinctFrom(),
            isNotDistinctFrom(Animal::tagId),
            Animal::tagId isNotDistinctFrom boundTag,
            Animal::tagId.isNotDistinctFrom(),
        )

    assertAnimals(listOf(2), tagged, *distinct)
    assertAnimals(listOf(1), untagged, *distinct)
    assertAnimals(listOf(1), tagged, *notDistinct)
    assertAnimals(listOf(2), untagged, *notDistinct)
  }

  @Test
  fun `in matches a list and a subquery`() {
    assertAmounts(
        listOf(100, 300),
        listOf(Visit::amount.bind(listOf(100L, 300L))),
        amountName `in` boundAmount,
        amount `in` boundAmount,
        `in`(Visit::amount),
        Visit::amount `in` boundAmount,
    )
    assertAmounts(
        listOf(100, 200, 400, 500),
        emptyList(),
        Visit::id `in` select(Feeding::visit) { from(Feeding::class) },
    )
  }

  @Test
  fun `between includes both bounds`() {
    assertAmounts(
        listOf(200, 300, 400),
        listOf(Visit::amount.bind(200L)),
        amountName.between(boundAmount, 400),
        amount.between(200, 400),
    )
  }

  @Test
  fun `like compares case and ilike ignores case`() {
    val visitId = v[Visit::visitId]
    val pattern = Visit::visitId.bound()

    assertAmounts(
        listOf(100),
        listOf(Visit::visitId.bind("%-1")),
        "$visitId" like pattern,
        visitId like pattern,
    )
    assertAmounts(emptyList(), listOf(Visit::visitId.bind("v-1")), visitId like pattern)
    assertAmounts(
        listOf(100),
        listOf(Visit::visitId.bind("v-1")),
        "$visitId" ilike pattern,
        visitId ilike pattern,
    )
  }

  @Test
  fun `quantifiers compare with a subquery and an array`() {
    val fedVisits = select(Feeding::visit) { from(Feeding::class) }

    assertAmounts(
        listOf(100, 200, 400, 500),
        emptyList(),
        v[Visit::id] eq any(fedVisits),
        v[Visit::id] eq some(fedVisits),
    )
    assertAmounts(listOf(600), emptyList(), v[Visit::id] gt all(fedVisits))
    assertAmounts(
        listOf(100, 600),
        listOf(Visit::amount.bind(longArrayOf(100, 600))),
        Visit::amount eq any(boundAmount),
    )
  }

  @Test
  fun `exists reads the outer row`() {
    val feeding =
        exists(
            select(1) {
              from(Feeding::class)
              where(Feeding::visit eq v[Visit::id])
            }
        )

    assertAmounts(listOf(100, 200, 400, 500), emptyList(), feeding, ! !feeding)
    assertAmounts(listOf(300, 600), emptyList(), !feeding)
  }

  @Test
  fun `case reads the first matching branch`() {
    fun sizes(expression: Any) =
        column(
            select(expression) {
              from(Visit::class)
              orderBy { asc(Visit::amount) }
              limit(4)
            }
        )

    assertEquals(
        listOf<Any?>(1, 2, 2, 3),
        sizes(
            case {
              `when`(Visit::amount lt 200) then 1
              `when`(Visit::amount lt 400) then 2
              `else`(3)
            }
        ),
    )
    assertEquals(
        listOf<Any?>(1, 3, 3, 3),
        sizes(
            case {
              `when`(Visit::amount lt 200) then 1
              otherwise(3)
            }
        ),
    )
    assertEquals(
        listOf(1, null, null, null),
        sizes(case { `when`(Visit::amount lt 200) then 1 }),
    )
  }

  @Test
  fun `cast converts a string and an expression`() {
    assertEquals("100", visitValue(amountName.cast("TEXT")))
    assertEquals("100", visitValue(amount.cast("TEXT")))
  }

  @Test
  fun `at time zone converts a string and an expression`() {
    assertEquals(
        Timestamp.valueOf("2024-01-10 19:00:00"),
        visitValue(
            Visit::createdAt.column atTimeZone ":utc" atTimeZone ":tokyo",
            mapOf("utc" to "UTC", "tokyo" to "Asia/Tokyo"),
        ),
    )
  }

  @Test
  fun `collate sorts a string and an expression`() {
    listOf(
            Visit::visitId.column collate "ucs_basic",
            Expr(Visit::visitId) collate "ucs_basic",
        )
        .forEach {
          assertEquals(
              listOf<Any?>("V-6", "V-5", "V-4", "V-3", "V-2", "V-1"),
              column(
                  select(Visit::visitId) {
                    from(Visit::class)
                    orderBy { desc(it) }
                  }
              ),
          )
        }
  }

  @Test
  fun `coalesce replaces null`() {
    assertEquals(
        listOf<Any?>("TAG-1", "SICK"),
        column(
            select(coalesce(Animal::tagId, Animal::state)) {
              from(Animal::class)
              orderBy { asc(Animal::id) }
            }
        ),
    )
  }

  @Test
  fun `current timestamp is later than the seed`() {
    assertAmounts(
        listOf(100, 200, 300, 400, 500, 600),
        emptyList(),
        Visit::createdAt lt currentTimestamp(),
    )
  }

  @Test
  fun `scalar subquery is a column and an operand`() {
    assertEquals(6L, visitValue(scalar(select(count()) { from(Visit::class) })))
    assertAmounts(
        listOf(400, 500, 600),
        emptyList(),
        Visit::amount gt scalar(select(avg(Visit::amount)) { from(Visit::class) }),
    )
  }

  @Test
  fun `jsonb operators read a key and a path`() {
    val diet = Animal::diet.column

    assertEquals(
        listOf(listOf<Any?>("{\"daily\": 2}", "hay", "2", "2")),
        rows(
            select(
                "$diet->'meals'".cast("TEXT"),
                "$diet->>'food'",
                "$diet#>'{meals,daily}'".cast("TEXT"),
                "$diet#>>'{meals,daily}'",
            ) {
              from(Animal::class)
              where(Animal::diet.isNotNull())
            }
        ),
    )
    assertAnimals(
        listOf(1),
        listOf(Animal::diet.bind("hay")),
        "$diet->>'food'" eq Animal::diet.bound(),
    )
  }
}
