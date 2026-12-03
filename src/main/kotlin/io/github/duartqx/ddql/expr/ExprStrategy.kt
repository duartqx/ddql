package io.github.duartqx.ddql.expr

import io.github.duartqx.ddql.interfaces.Statement

/** Resolves a value into a SQL expression. */
public interface ExprStrategy {
  /** Returns the SQL for the given value. */
  public fun resolve(value: Any?): String

  /**
   * Returns the named parameter for a value that stands for a bound parameter, or `null` when the
   * value is not a bound parameter.
   */
  public fun resolveParameter(value: Any?): String? = null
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
