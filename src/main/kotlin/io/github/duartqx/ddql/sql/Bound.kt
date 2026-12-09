package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.DdqlConfig

/**
 * Represents a column paired with the value it is compared against.
 *
 * @property column The column expression.
 * @property param The parameter name the value is bound to.
 * @param value The value to bind.
 * @property value The value the executor binds, resolved through the active strategy.
 * @property named Whether the caller named the parameter. An unnamed parameter gets the suffix of
 *   its comparison, so two comparisons on one column bind two names.
 * @constructor Creates a bound column.
 * @throws IllegalArgumentException if [param] is not an identifier.
 */
public class Bound(
    public val column: Expr,
    public val param: String,
    value: Any?,
    public val named: Boolean,
) {
  public val value: Any? = DdqlConfig.strategy.resolveValue(value)

  init {
    require(isIdentifier(param)) { "Invalid parameter name: $param" }
  }

  /**
   * Builds the condition that compares [column] with the bound value.
   *
   * @param operator The SQL comparison operator.
   * @param suffix The suffix an unnamed parameter gets for this comparison.
   * @return The condition and its binding.
   */
  public fun where(operator: String, suffix: String): Where {
    val name = if (named) param else "$param$suffix"
    return Where(Expr("$column $operator :$name"), mapOf(name to value))
  }
}

/** Binds a value to a column, naming the parameter after the column. */
public fun String.bind(value: Any?): Bound = Bound(Expr(this), this, value, false)

/** Binds a value to a column under an explicit parameter name. */
public fun String.bind(param: String, value: Any?): Bound = Bound(Expr(this), param, value, true)

/** Binds a value to an expression, naming the parameter after the expression with `.` as `_`. */
public fun Expr.bind(value: Any?): Bound = Bound(this, toString().replace('.', '_'), value, false)

/** Binds a value to an expression under an explicit parameter name. */
public fun Expr.bind(param: String, value: Any?): Bound = Bound(this, param, value, true)

/** Compares a bound column using `=`. */
public fun eq(bound: Bound): Where = bound.where("=", "")

/** Compares a bound column using `!=`. */
public fun neq(bound: Bound): Where = bound.where("!=", "_neq")

/** Compares a bound column using `>`. */
public fun gt(bound: Bound): Where = bound.where(">", "_gt")

/** Compares a bound column using `>=`. */
public fun gte(bound: Bound): Where = bound.where(">=", "_gte")

/** Compares a bound column using `<`. */
public fun lt(bound: Bound): Where = bound.where("<", "_lt")

/** Compares a bound column using `<=`. */
public fun lte(bound: Bound): Where = bound.where("<=", "_lte")

/** Compares a bound column with a bound list using `in`. */
public fun `in`(bound: Bound): Where {
  val name = if (bound.named) bound.param else "${bound.param}_in"
  return Where(Expr("${bound.column} in (:$name)"), mapOf(name to bound.value))
}
