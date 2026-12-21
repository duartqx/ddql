package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.DdqlConfig
import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.select
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ExprStrategyTest {
  private val default = DdqlConfig.strategy

  @AfterTest
  fun restoreDefaultStrategy() {
    DdqlConfig.strategy = default
  }

  @Test
  fun `custom strategy resolves values`() {
    DdqlConfig.strategy =
        object : ExprStrategy() {
          override fun resolve(value: Any?): String =
              if (value is Int) "column_$value" else DefaultExprStrategy.resolve(value)
        }

    assertStatementEquals("select column_1 from users", select(1) { from("users") })
  }

  @Test
  fun `custom strategy resolves bound values`() {
    DdqlConfig.strategy =
        object : ExprStrategy() {
          override fun resolve(value: Any?): String = DefaultExprStrategy.resolve(value)

          override fun resolveValue(value: Any?): Any? = (value as String).lowercase()
        }

    val where = eq("status".bind("PAID"))

    assertStatementEquals("status = :status", where)
    assertEquals(mapOf("status" to "paid"), where.params)
  }

  @Test
  fun `default strategy binds the value unchanged`() {
    assertEquals("PAID", DefaultExprStrategy.resolveValue("PAID"))
    assertEquals(mapOf("status" to "PAID"), eq("status".bind("PAID")).params)
  }

  @Test
  fun `strategy output passes the safety check`() {
    DdqlConfig.strategy =
        object : ExprStrategy() {
          override fun resolve(value: Any?): String = "users; drop table users"
        }

    assertFailsWith<IllegalArgumentException> { select(1) }
  }
}
