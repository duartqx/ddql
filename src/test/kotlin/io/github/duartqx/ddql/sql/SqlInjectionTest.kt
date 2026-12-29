package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.As.`as`
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.Neq.neq
import kotlin.test.Test
import kotlin.test.assertFailsWith

class SqlInjectionTest {

  @Test
  fun `jsonb accessors are accepted`() {
    listOf("data->'a'", "data->>'a'", "data#>'{a,b}'", "data #>> '{a,b}'", "data #>> :path")
        .forEach { assertStatementEquals(it, Expr(it)) }
  }

  @Test
  fun `hash comments are blocked`() {
    assertFailsWith<IllegalArgumentException> { Expr("name # comment") }
    assertFailsWith<IllegalArgumentException> { Expr("data #>> :path # comment") }
  }

  @Test
  fun `raw strings are blocked`() {
    assertFailsWith<IllegalArgumentException> {
      select("id", "name" `as` "first_name") {
        from("users")
        where(eq("id") or ("name" neq "'maria'"))
      }
    }

    assertFailsWith<IllegalArgumentException> { "name" neq "'maria'" }
  }

  @Test
  fun `simple injections are blocked`() {
    assertFailsWith<IllegalArgumentException> {
      select("id", "name" `as` "first_name") {
        from("users")
        where(eq("id") or ("name" neq "; delete from users"))
      }
    }
  }

  @Test
  fun `tautology injection is blocked`() {
    assertFailsWith<IllegalArgumentException> {
      select("id", "name") {
        from("users")
        where(eq("username") or ("password" neq "' OR '1'='1"))
      }
    }
  }

  @Test
  fun `stacked query injection is blocked`() {
    assertFailsWith<IllegalArgumentException> {
      select("id", "name") {
        from("users")
        where(eq("id") or ("name" neq "admin'; DROP TABLE users; --"))
      }
    }
  }

  @Test
  fun `union based injection is blocked`() {
    assertFailsWith<IllegalArgumentException> {
      select("id", "name") {
        from("users")
        where(eq("name") and "' UNION SELECT tag_id, state FROM animals --")
      }
    }
  }

  @Test
  fun `comment truncation injection is blocked`() {
    assertFailsWith<IllegalArgumentException> {
      select("id", "name") {
        from("users")
        where("name" neq "admin'--")
      }
    }
  }
}
