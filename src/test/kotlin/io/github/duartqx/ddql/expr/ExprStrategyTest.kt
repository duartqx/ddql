package io.github.duartqx.ddql.expr

import io.github.duartqx.ddql.DdqlConfig
import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.select
import kotlin.test.AfterTest
import kotlin.test.Test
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
        object : ExprStrategy {
          override fun resolve(value: Any?): String =
              if (value is Int) "column_$value" else DefaultExprStrategy.resolve(value)
        }

    assertStatementEquals("select column_1 from users", select(1) { from("users") })
  }

  @Test
  fun `strategy output passes the safety check`() {
    DdqlConfig.strategy =
        object : ExprStrategy {
          override fun resolve(value: Any?): String = "users; drop table users"
        }

    assertFailsWith<IllegalArgumentException> { select(1) }
  }
}
