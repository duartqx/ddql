package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.Statement

/** A finished SELECT, split at its WHERE clause. It never changes, so threads can share it. */
internal class Query(
    private val source: String,
    private val condition: Expr?,
    private val modifiers: String,
) : Statement {
  fun where(expr: Any?): Query {
    val added =
        when (expr) {
          null -> return this
          is Where -> expr.expr
          is Expr -> expr
          else -> Expr(expr)
        }

    return Query(source, condition?.and(added) ?: added, modifiers)
  }

  override fun toStatementString(): String =
      if (condition == null) "$source$modifiers" else "$source where $condition$modifiers"

  override fun toString(): String = toStatementString()
}

/**
 * Adds a condition to a finished `select`, joined with `and` to the condition the query already
 * has.
 *
 * The receiver never changes, so concurrent requests can share one static base query:
 * ```kotlin
 * val openUsers = select { from("users"); where("status" eq ":status"); limit(":limit") }
 *
 * openUsers where eq("id")
 * ```
 *
 * @param condition The filtering expression. `null` returns the receiver.
 * @return A new query that holds the condition.
 * @throws IllegalArgumentException if the receiver was not built by `select`.
 */
public infix fun Statement.where(condition: Any?): Statement {
  require(this is Query) { "where requires a query built by select" }

  return where(condition)
}
