package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.expr.Expr
import io.github.duartqx.ddql.interfaces.Statement

/** Builds a SQL FETCH clause with FIRST or NEXT and its row limit. */
public class Fetch internal constructor(private val direction: String, count: Any) : Statement {
  private val count = Expr(count)
  private var tieClause: String? = null

  public fun only(): Fetch = apply {
    check(tieClause == null) { "fetch cannot combine only and with ties" }
    tieClause = "only"
  }

  public fun withTies(): Fetch = apply {
    check(tieClause == null) { "fetch cannot combine only and with ties" }
    tieClause = "with ties"
  }

  override fun toString(): String {
    val ties = requireNotNull(tieClause) { "fetch requires only or with ties" }
    return "fetch $direction $count rows $ties"
  }

  override fun toStatementString(): String = toString()
}

/** Creates a FETCH FIRST clause for the given row count. */
public fun first(count: Any): Fetch = Fetch("first", count)

/** Creates a FETCH NEXT clause for the given row count. */
public fun next(count: Any): Fetch = Fetch("next", count)
