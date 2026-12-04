package io.github.duartqx.ddql.expr

import io.github.duartqx.ddql.interfaces.Statement

/**
 * Represents a SQL DISTINCT or DISTINCT ON selection.
 *
 * @param target The selected expression.
 */
public class Distinct(private val target: Any) : Statement {
  private var onExpressions: List<Any>? = null

  /** Adds a single DISTINCT ON expression. */
  public infix fun on(expression: Any): Distinct = apply {
    onExpressions = listOf(expression)
  }

  /**
   * Adds DISTINCT ON expressions.
   *
   * @param expressions The expressions that define distinct rows.
   * @return This selection.
   */
  public fun on(vararg expressions: Any): Distinct = apply {
    require(expressions.isNotEmpty()) { "distinct on requires at least one expression" }
    onExpressions = expressions.toList()
  }

  /** Returns the DISTINCT or DISTINCT ON expression. */
  override fun toString(): String {
    val expressions = onExpressions
    return if (expressions == null) {
      "distinct ${Expr(target)}"
    } else {
      "distinct on (${expressions.joinToString(", ") { Expr(it) }}) ${Expr(target)}"
    }
  }

  /** Returns the DISTINCT or DISTINCT ON expression as a statement. */
  override fun toStatementString(): String = toString()

  /**
   * Provides SQL DISTINCT FROM comparison operators.
   *
   * Unlike regular equality operators, these operators treat NULL as a comparable value, following
   * SQL's NULL-safe comparison semantics.
   */
  public companion object {
    private fun isDistinctFrom(target: Any, other: Any): Expr =
        Expr("${Expr(target)} is distinct from ${Expr(other)}")

    private fun isNotDistinctFrom(target: Any, other: Any): Expr =
        Expr("${Expr(target)} is not distinct from ${Expr(other)}")

    /**
     * Checks whether this expression is distinct from another expression.
     *
     * NULL is treated as a comparable value.
     *
     * @param left The value or expression to compare against.
     * @return A `IS DISTINCT FROM` expression.
     */
    public infix fun String.isDistinctFrom(left: Any): Expr = isDistinctFrom(this, left)

    /** Checks whether this expression is distinct from another expression. */
    public infix fun Expr.isDistinctFrom(left: Any): Expr = isDistinctFrom(this, left)

    /**
     * Checks whether this expression is not distinct from another expression.
     *
     * NULL is treated as a comparable value.
     *
     * @param left The value or expression to compare against.
     * @return A `IS NOT DISTINCT FROM` expression.
     */
    public infix fun String.isNotDistinctFrom(left: Any): Expr = isNotDistinctFrom(this, left)

    /** Checks whether this expression is not distinct from another expression. */
    public infix fun Expr.isNotDistinctFrom(left: Any): Expr = isNotDistinctFrom(this, left)

    /**
     * Checks whether this column is not distinct from the named parameter of the same name.
     *
     * NULL is treated as a comparable value.
     *
     * @return A `IS NOT DISTINCT FROM` expression.
     */
    public fun String.isNotDistinctFrom(): Expr = isNotDistinctFrom(this, namedParam(this))

    /** Checks whether this expression is not distinct from its named parameter of the same name. */
    public fun Expr.isNotDistinctFrom(): Expr = isNotDistinctFrom(this, namedParam(this))

    /** Creates an `IS DISTINCT FROM` comparison using a named parameter. */
    public fun isDistinctFrom(right: Any): Expr = isDistinctFrom(right, namedParam(right))

    /** Creates an `IS NOT DISTINCT FROM` comparison using a named parameter. */
    public fun isNotDistinctFrom(right: Any): Expr = isNotDistinctFrom(right, namedParam(right))
  }
}

/** Applies SQL DISTINCT to an expression. */
public fun distinct(expr: Any): Distinct = Distinct(expr)
