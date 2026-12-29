package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.Statement

/**
 * Represents a condition together with the values it binds.
 *
 * @param expr The condition, such as a string, an [Expr], or an [exists] check.
 * @property expr The condition expression, resolved by the configured strategy.
 * @property params The values bound by [expr], keyed by parameter name.
 * @constructor Creates a condition from an expression and its bindings.
 */
public class Where(
    expr: Any,
    public val params: Map<String, Any?> = emptyMap(),
) : Statement {
  public val expr: Expr = expr as? Expr ?: Expr(expr)

  override fun toStatementString(): String = expr.toStatementString()

  override fun toString(): String = toStatementString()

  /**
   * Combines this condition with another using SQL `AND`.
   *
   * @param other The condition to combine with.
   * @return A new condition holding both expressions and their bindings.
   * @throws IllegalArgumentException if both conditions bind the same parameter name.
   */
  public infix fun and(other: Where): Where = combine(other, expr and other.expr)

  internal fun combine(other: Where, expr: Expr): Where {
    val shared = params.keys intersect other.params.keys

    require(shared.isEmpty()) { "Two conditions bind the same parameter: $shared" }

    return Where(expr, params + other.params)
  }
}

/**
 * Combines two optional conditions using SQL `AND`.
 *
 * A `null` side is skipped, so a condition is built from optional parts.
 *
 * @param other The optional condition to combine with.
 * @return The combined condition, or `null` when both sides are `null`.
 * @throws IllegalArgumentException if both conditions bind the same parameter name.
 */
public infix fun Where?.and(other: Where?): Where? =
    when {
      this == null -> other
      other == null -> this
      else -> this and other
    }

/**
 * Combines two optional conditions using SQL `OR`.
 *
 * A `null` side is skipped, so an OR group is built from optional parts.
 *
 * @param other The optional condition to combine with.
 * @return The combined condition, or `null` when both sides are `null`.
 */
public infix fun Where?.or(other: Where?): Where? =
    when {
      this == null -> other
      other == null -> this
      else -> this.combine(other, this.expr or other.expr)
    }

/**
 * Represents the dynamic condition of a query.
 *
 * Returns the condition together with the values it binds, or `null` when the query has no
 * condition.
 */
public fun interface Spec {
  /** Returns the condition of the query, or `null` when there is none. */
  public fun toWhere(): Where?
}
