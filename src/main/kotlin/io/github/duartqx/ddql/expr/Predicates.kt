package io.github.duartqx.ddql.expr

import io.github.duartqx.ddql.interfaces.Statement

/** Provides SQL BETWEEN predicates. */
public object Between {
  private fun between(target: Any, low: Any, high: Any): Expr =
      Expr("${Expr(target)} between ${Expr(low)} and ${Expr(high)}")

  /** Checks whether this column lies between the given bounds. */
  public fun String.between(low: Any, high: Any): Expr = between(this, low, high)

  /** Checks whether this expression lies between the given bounds. */
  public fun Expr.between(low: Any, high: Any): Expr = between(this, low, high)
}

/** Provides SQL LIKE and ILIKE predicates. */
public object Like {
  private fun like(target: Any, pattern: Any): Expr = Expr("${Expr(target)} like ${Expr(pattern)}")

  private fun ilike(target: Any, pattern: Any): Expr =
      Expr("${Expr(target)} ilike ${Expr(pattern)}")

  /** Checks whether this column matches the given case-sensitive pattern. */
  public infix fun String.like(pattern: Any): Expr = like(this, pattern)

  /** Checks whether this expression matches the given case-sensitive pattern. */
  public infix fun Expr.like(pattern: Any): Expr = like(this, pattern)

  /** Checks whether this column matches the given case-insensitive pattern. */
  public infix fun String.ilike(pattern: Any): Expr = ilike(this, pattern)

  /** Checks whether this expression matches the given case-insensitive pattern. */
  public infix fun Expr.ilike(pattern: Any): Expr = ilike(this, pattern)
}

/**
 * Represents a SQL quantified comparison operand.
 *
 * Combines with a comparison operator, such as `"id" eq any(...)`.
 *
 * @param operator The quantifier keyword.
 * @param target The subquery or array to compare against.
 */
public class Quantifier(private val operator: String, private val target: Any) : Statement {
  /** Returns the quantified operand. */
  override fun toString(): String = "$operator (${Expr(target)})"

  /** Returns the quantified operand as a statement. */
  override fun toStatementString(): String = toString()
}

/** Creates an `ANY` quantified operand. */
public fun any(target: Any): Quantifier = Quantifier("any", target)

/** Creates an `ALL` quantified operand. */
public fun all(target: Any): Quantifier = Quantifier("all", target)

/** Creates a `SOME` quantified operand. */
public fun some(target: Any): Quantifier = Quantifier("some", target)
