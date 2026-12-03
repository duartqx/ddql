package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.expr.Expr
import io.github.duartqx.ddql.interfaces.Statement

/** A grouping expression for a SQL GROUP BY clause. */
public class GroupingExpression internal constructor(private val sql: String) : Statement {
  override fun toString(): String = sql

  override fun toStatementString(): String = sql
}

/** Creates a GROUPING SETS expression from one or more sets. */
public fun groupingSets(vararg sets: Collection<*>): GroupingExpression {
  require(sets.isNotEmpty()) { "grouping sets requires at least one set" }

  val renderedSets = sets.joinToString(", ") { set -> "(${set.joinToString(", ") { Expr(it) }})" }
  return GroupingExpression("grouping sets ($renderedSets)")
}

/** Creates a ROLLUP expression over the given columns or expressions. */
public fun rollup(vararg expressions: Any): GroupingExpression {
  require(expressions.isNotEmpty()) { "rollup requires at least one expression" }

  return GroupingExpression("rollup (${expressions.joinToString(", ") { Expr(it) }})")
}

/** Creates a CUBE expression over the given columns or expressions. */
public fun cube(vararg expressions: Any): GroupingExpression {
  require(expressions.isNotEmpty()) { "cube requires at least one expression" }

  return GroupingExpression("cube (${expressions.joinToString(", ") { Expr(it) }})")
}
