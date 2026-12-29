package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.select
import kotlin.test.Test
import kotlin.test.assertFailsWith

class SelectClausesTest {
  @Test
  fun `distinct must be the first column`() {
    assertFailsWith<IllegalArgumentException> { select("id", distinct("name")) }
    assertFailsWith<IllegalArgumentException> { select("id", distinct("name") on "name") }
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
