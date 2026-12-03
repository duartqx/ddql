package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.expr.Expr
import io.github.duartqx.ddql.interfaces.Statement

/** Represents a standalone SQL `TABLE` statement. */
public class Table(target: Any) : Statement {
  private val table = Expr(target)

  override fun toString(): String = "table $table"

  override fun toStatementString(): String = toString()
}

/** Creates a standalone `TABLE` statement from a table name or expression. */
public fun table(target: Any): Table = Table(target)
