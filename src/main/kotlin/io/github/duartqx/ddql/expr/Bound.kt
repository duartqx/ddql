package io.github.duartqx.ddql.expr

private val identifier = Regex("[A-Za-z_][A-Za-z0-9_]*")

/**
 * Represents a column paired with the value it is compared against.
 *
 * @property column The column expression.
 * @property param The parameter name the value is bound to.
 * @property value The bound value.
 * @constructor Creates a bound column.
 * @throws IllegalArgumentException if [param] is not an identifier.
 */
public class Bound(
    public val column: Expr,
    public val param: String,
    public val value: Any?,
) {
  init {
    require(identifier.matches(param)) { "Invalid parameter name: $param" }
  }

  /**
   * Builds the condition that compares [column] with the bound value.
   *
   * @param operator The SQL comparison operator.
   * @return The condition and its binding.
   */
  public fun where(operator: String): Where =
      Where(Expr("$column $operator :$param"), mapOf(param to value))
}

/** Binds a value to a column, naming the parameter after the column. */
public fun String.bind(value: Any?): Bound = Bound(Expr(this), this, value)

/** Binds a value to a column under an explicit parameter name. */
public fun String.bind(param: String, value: Any?): Bound = Bound(Expr(this), param, value)

/** Binds a value to an expression, naming the parameter after the expression. */
public fun Expr.bind(value: Any?): Bound = Bound(this, toString(), value)

/** Binds a value to an expression under an explicit parameter name. */
public fun Expr.bind(param: String, value: Any?): Bound = Bound(this, param, value)

/** Compares a bound column using `=`. */
public fun eq(bound: Bound): Where = bound.where("=")

/** Compares a bound column using `!=`. */
public fun neq(bound: Bound): Where = bound.where("!=")

/** Compares a bound column using `>`. */
public fun gt(bound: Bound): Where = bound.where(">")

/** Compares a bound column using `>=`. */
public fun gte(bound: Bound): Where = bound.where(">=")

/** Compares a bound column using `<`. */
public fun lt(bound: Bound): Where = bound.where("<")

/** Compares a bound column using `<=`. */
public fun lte(bound: Bound): Where = bound.where("<=")
