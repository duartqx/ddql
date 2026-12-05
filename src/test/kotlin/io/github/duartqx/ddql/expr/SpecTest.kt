package io.github.duartqx.ddql.expr

import io.github.duartqx.ddql.expr.Eq.eq
import io.github.duartqx.ddql.fixtures.assertStatementEquals
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SpecTest {
  @Test
  fun `spec returns the condition and its params`() {
    val spec = Spec { Where(eq("status"), mapOf("status" to "PAID")) }

    val where = spec.toWhere()!!

    assertStatementEquals("status = :status", where)
    assertEquals(mapOf("status" to "PAID"), where.params)
  }

  @Test
  fun `spec returns null when the query has no condition`() {
    assertNull(Spec { null }.toWhere())
  }
}
