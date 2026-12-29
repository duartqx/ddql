package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.fixtures.assertStatementEquals
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BoundTest {
  @Test
  fun `bind names the parameter after the column`() {
    val where = eq("status".bind("OPEN"))

    assertStatementEquals("status = :status", where)
    assertEquals(mapOf("status" to "OPEN"), where.params)
  }

  @Test
  fun `bind takes an explicit parameter name`() {
    val where = eq("c.status".bind("status", "OPEN"))

    assertStatementEquals("c.status = :status", where)
    assertEquals(mapOf("status" to "OPEN"), where.params)
  }

  @Test
  fun `expr bind names the parameter after the expression`() {
    assertStatementEquals("status = :status", eq(Expr("status").bind("OPEN")))
  }

  @Test
  fun `expr bind names the parameter after the qualified column`() {
    val where = eq(Expr("c.status").bind("OPEN"))

    assertStatementEquals("c.status = :c_status", where)
    assertEquals(mapOf("c_status" to "OPEN"), where.params)
  }

  @Test
  fun `a named bound keeps its name in every comparison`() {
    val bound = Expr("c.status").bind("status", "OPEN")

    assertStatementEquals("c.status = :status", eq(bound))
    assertStatementEquals("c.status != :status", neq(bound))
    assertStatementEquals("c.status > :status", gt(bound))
    assertStatementEquals("c.status >= :status", gte(bound))
    assertStatementEquals("c.status < :status", lt(bound))
    assertStatementEquals("c.status <= :status", lte(bound))
    assertStatementEquals("c.status in (:status)", `in`(bound))
  }

  @Test
  fun `in compares a bound list and binds the list`() {
    val where = `in`(Expr("c.status").bind(listOf("OPEN", "CLOSED")))

    assertStatementEquals("c.status in (:c_status_in)", where)
    assertEquals(mapOf("c_status_in" to listOf("OPEN", "CLOSED")), where.params)
  }

  @Test
  fun `a start and an end bound on one column bind two names`() {
    val where =
        gte(Expr("f.created_at").bind("2024-01-01")) and
            lte(Expr("f.created_at").bind("2024-02-01"))

    assertStatementEquals(
        "((f.created_at >= :f_created_at_gte) and (f.created_at <= :f_created_at_lte))",
        where,
    )
    assertEquals(
        mapOf("f_created_at_gte" to "2024-01-01", "f_created_at_lte" to "2024-02-01"),
        where.params,
    )
  }

  @Test
  fun `and rejects a name bound twice`() {
    assertFailsWith<IllegalArgumentException> {
      eq(Expr("c.status").bind("OPEN")) and eq(Expr("c.status").bind("CLOSED"))
    }
  }

  @Test
  fun `label replaces the qualifier dot with an underscore`() {
    assertEquals("c_created_at", Expr("c.created_at").label)
  }

  @Test
  fun `label rejects an expression that is not an identifier`() {
    assertFailsWith<IllegalArgumentException> { Expr("coalesce(a, b)").label }
  }

  @Test
  fun `bind rejects a parameter name that is not an identifier`() {
    assertFailsWith<IllegalArgumentException> { "c.status".bind("c.status", "OPEN") }
  }

  @Test
  fun `comparisons render their operator and suffix an unnamed parameter`() {
    val bound = "status".bind("OPEN")

    assertStatementEquals("status = :status", eq(bound))
    assertStatementEquals("status != :status_neq", neq(bound))
    assertStatementEquals("status > :status_gt", gt(bound))
    assertStatementEquals("status >= :status_gte", gte(bound))
    assertStatementEquals("status < :status_lt", lt(bound))
    assertStatementEquals("status <= :status_lte", lte(bound))
  }
}
