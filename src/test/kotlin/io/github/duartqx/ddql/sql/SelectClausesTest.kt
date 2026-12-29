package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.As.`as`
import kotlin.test.Test
import kotlin.test.assertFailsWith

class SelectClausesTest {
  @Test
  fun `row lock rejects distinct group by and having`() {
    assertFailsWith<IllegalStateException> {
      select(distinct("name")) { from("users").lock(forUpdate()) }.toStatementString()
    }
    assertFailsWith<IllegalStateException> {
      select(distinct("name") `as` "n") { from("users").lock(forUpdate()) }.toStatementString()
    }
    assertFailsWith<IllegalStateException> {
      select("name") { from("users").groupBy("name").lock(forShare()) }.toStatementString()
    }
    assertFailsWith<IllegalStateException> {
      select("1") { from("users").having("true").lock(forShare()) }.toStatementString()
    }
  }

  @Test
  fun `set operation rejects a branch that locks rows`() {
    val users = select("id") { from("users") }
    val locked = select("id") { from("users").lock(forUpdate()) }

    assertFailsWith<IllegalStateException> { (locked union users).toStatementString() }
    assertFailsWith<IllegalStateException> { (users except locked).toStatementString() }
  }

  @Test
  fun `distinct must be the first column`() {
    assertFailsWith<IllegalArgumentException> { select("id", distinct("name")) }
    assertFailsWith<IllegalArgumentException> { select("id", distinct("name") on "name") }
    assertFailsWith<IllegalArgumentException> { select("id", distinct("name") `as` "n") }
  }

  @Test
  fun `aliased distinct renders without parentheses`() {
    assertStatementEquals("select distinct name as n", select(distinct("name") `as` "n"))
    assertStatementEquals(
        "select distinct on (id) name as n",
        select(distinct("name") on "id" `as` "n"),
    )
  }

  @Test
  fun `order by requires an ordering expression`() {
    val users = select("id") { from("users") }

    assertFailsWith<IllegalArgumentException> {
      select { from("users").orderBy {} }.toStatementString()
    }
    assertFailsWith<IllegalArgumentException> {
      (users union users).orderBy {}.toStatementString()
    }
  }

  @Test
  fun `select rejects limit with fetch`() {
    assertFailsWith<IllegalStateException> {
      select { from("users").limit(10).fetch(first(5).only()) }.toStatementString()
    }
  }

  @Test
  fun `fetch with ties requires order by`() {
    assertFailsWith<IllegalStateException> {
      select { from("users").fetch(first(5).withTies()) }.toStatementString()
    }
  }

  @Test
  fun `fetch with ties rejects skip locked`() {
    assertFailsWith<IllegalStateException> {
      select {
        from("users")
        orderBy { asc("id") }
        fetch(first(5).withTies())
        lock(forUpdate().skipLocked())
      }
          .toStatementString()
    }
  }
}
