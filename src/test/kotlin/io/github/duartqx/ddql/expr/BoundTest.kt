package io.github.duartqx.ddql.expr

import io.github.duartqx.ddql.fixtures.assertStatementEquals
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BoundTest {
  @Test
  fun `bind names the parameter after the column`() {
    val where = eq("status".bind("PAID"))

    assertStatementEquals("status = :status", where)
    assertEquals(mapOf("status" to "PAID"), where.params)
  }

  @Test
  fun `bind takes an explicit parameter name`() {
    val where = eq("c.status".bind("status", "PAID"))

    assertStatementEquals("c.status = :status", where)
    assertEquals(mapOf("status" to "PAID"), where.params)
  }

  @Test
  fun `expr bind names the parameter after the expression`() {
    assertStatementEquals("status = :status", eq(Expr("status").bind("PAID")))
  }

  @Test
  fun `bind rejects a parameter name that is not an identifier`() {
    assertFailsWith<IllegalArgumentException> { "c.status".bind("c.status", "PAID") }
  }

  @Test
  fun `comparisons render their operator`() {
    val bound = "status".bind("PAID")

    assertStatementEquals("status = :status", eq(bound))
    assertStatementEquals("status != :status", neq(bound))
    assertStatementEquals("status > :status", gt(bound))
    assertStatementEquals("status >= :status", gte(bound))
    assertStatementEquals("status < :status", lt(bound))
    assertStatementEquals("status <= :status", lte(bound))
  }
}
