package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.Statement
import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.As.`as`
import kotlin.test.Test
import kotlin.test.assertFailsWith

class SelectClausesTest {
  private val users = select("id") { from("users") }

  @Test
  fun `select rejects clauses that cannot be combined`() {
    listOf<() -> Statement>(
            { select { limit(10).fetch(first(5).only()) } },
            { select { fetch(first(5).withTies()) } },
            {
              select {
                orderBy { asc("id") }.fetch(first(5).withTies()).lock(forUpdate().skipLocked())
              }
            },
            { select(distinct("name")) { lock(forUpdate()) } },
            { select(distinct("name") `as` "n") { lock(forUpdate()) } },
            { select("name") { groupBy("name").lock(forShare()) } },
            { select("1") { having("true").lock(forShare()) } },
            { select { window("w") { partitionBy("id") }.window("w") { partitionBy("name") } } },
        )
        .forEach { build -> assertFailsWith<IllegalStateException> { build() } }
  }

  @Test
  fun `set operation rejects a branch that locks rows`() {
    listOf(forUpdate(), forNoKeyUpdate().nowait(), forShare().skipLocked(), forKeyShare()).forEach {
      val locked = select("id") { from("users").lock(it) }

      assertFailsWith<IllegalStateException> { (locked union users).toStatementString() }
      assertFailsWith<IllegalStateException> { (users except locked).toStatementString() }
      assertFailsWith<IllegalStateException> {
        (users union with("u" `as` users) { locked }).toStatementString()
      }
    }
  }

  @Test
  fun `distinct must be the first column`() {
    listOf(distinct("name"), distinct("name") on "name", distinct("name") `as` "n").forEach {
      assertFailsWith<IllegalArgumentException> { select("id", it) }
    }
  }

  @Test
  fun `aliased distinct renders without parentheses`() {
    assertStatementEquals("select distinct name as n", select(distinct("name") `as` "n"))
  }

  @Test
  fun `order by requires an ordering expression`() {
    assertFailsWith<IllegalArgumentException> { select { orderBy {} } }
    assertFailsWith<IllegalArgumentException> {
      (users union users).orderBy {}.toStatementString()
    }
  }
}
