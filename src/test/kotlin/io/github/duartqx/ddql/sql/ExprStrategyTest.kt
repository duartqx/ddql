package io.github.duartqx.ddql.sql

import kotlin.test.Test
import kotlin.test.assertEquals

class ExprStrategyTest {
  @Test
  fun `default strategy binds the value unchanged`() {
    assertEquals("OPEN", DefaultExprStrategy.resolveValue("OPEN"))
    assertEquals(mapOf("status" to "OPEN"), eq("status".bind("OPEN")).params)
  }
}
