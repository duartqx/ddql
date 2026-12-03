package io.github.duartqx.ddql.expr

import io.github.duartqx.ddql.interfaces.Statement

/** Resolves a value into a SQL expression. */
public interface ExprStrategy {
  /** Returns the SQL for the given value. */
  public fun resolve(value: Any?): String
}

/** Resolves strings, statements, aliases, and any other value through `toString`. */
public object DefaultExprStrategy : ExprStrategy {
  override fun resolve(value: Any?): String =
      when (value) {
        is String -> value
        is Statement -> value.toStatementString()
        is Pair<*, *> -> "${Expr(value.first)} as ${Expr(value.second)}"
        else -> value.toString()
      }
}
