package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.Statement
import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.fixtures.concurrently
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.As.`as`
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.eq
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

private const val CALLS = 5_000

class QueryTest {
  private val visits = select {
    from("visits" `as` "v")
    join(inner("enclosures" `as` "e") on ("e.id" eq "v.enclosure_id"))
    orderBy { desc("v.created_at") }
    limit(":limit")
    offset(":offset")
  }

  private val visitsHead = "select * from visits as v join enclosures as e on e.id = v.enclosure_id"

  private val visitsTail = "order by v.created_at desc limit :limit offset :offset"

  @Test
  fun `where adds a condition and keeps the base`() {
    assertStatementEquals(
        "$visitsHead where v.id = :id $visitsTail",
        visits where ("v.id" eq ":id"),
    )
    assertStatementEquals("$visitsHead $visitsTail", visits)
  }

  @Test
  fun `where joins the condition of the base with and`() {
    val base = select {
      from("visits")
      where("state = :open or state = :late")
      groupBy("zoo_id")
    }

    assertStatementEquals(
        "select * from visits where ((state = :open or state = :late) and (id = :id)) " +
            "group by zoo_id",
        base where eq("id"),
    )
    assertStatementEquals(
        "select * from visits where ((((state = :open or state = :late) and (id = :id))) " +
            "and (zoo_id = :zoo_id)) group by zoo_id",
        base where eq("id") where eq("zoo_id"),
    )
  }

  @Test
  fun `where with null returns the base`() {
    assertSame(visits, visits where null)
  }

  @Test
  fun `where rejects a statement that select did not build`() {
    assertFailsWith<IllegalArgumentException> { values(1) where eq("id") }
  }

  @Test
  fun `a receiver that escapes its block never changes the query`() {
    lateinit var escaped: Select
    val join = inner("enclosures")
    val base = select {
      escaped = this
      from("visits")
      join(join on ("a" eq "b"))
      orderBy { asc("id") }
    }

    join on ("c" eq "d")
    escaped.from("keepers").where(eq("id")).orderBy { desc("name") }.limit(1)

    assertStatementEquals("select * from visits join enclosures on a = b order by id asc", base)
  }

  @Test
  fun `threads that share a base each render only their own condition`() {
    lateinit var escaped: Select
    val open = select {
      escaped = this
      from("visits")
      where("state = :open or state = :late")
      limit(":limit")
    }
    val openText = open.toStatementString()
    val visitsText = visits.toStatementString()

    concurrently { thread ->
      repeat(CALLS) { call ->
        val name = "id_${thread}_$call"
        val byId = eq("v.id".bind(name, call))
        val byZoo = eq("v.zoo_id".bind("zoo_$name", thread))

        escaped.where("leaked = :$name").limit(call)

        assertStatementEquals("$visitsHead where v.id = :$name $visitsTail", visits where byId)
        assertEquals(mapOf<String, Any?>(name to call), byId.params)
        assertStatementEquals(
            "$visitsHead where ((v.id = :$name) and (v.zoo_id = :zoo_$name)) $visitsTail",
            visits where byId where byZoo,
        )
        assertStatementEquals(
            "select * from visits where ((state = :open or state = :late) and (v.id = :$name)) " +
                "limit :limit",
            open where byId,
        )
        assertUnchanged(openText, open)
        assertUnchanged(visitsText, visits)
      }
    }

    assertUnchanged(openText, open)
    assertUnchanged(visitsText, visits)
  }

  private fun assertUnchanged(text: String, base: Statement) {
    assertStatementEquals(text, base)
    assertStatementEquals(text, base where null)
  }
}
