package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.DdqlConfig
import io.github.duartqx.ddql.Statement

/**
 * Represents a raw SQL expression.
 *
 * Resolves the value through the configured strategy. SQL comments and raw string literals are
 * rejected to encourage the use of named parameters.
 *
 * @constructor Creates an expression from the provided value, resolved by the configured strategy.
 * @throws IllegalArgumentException if the resulting SQL contains potentially unsafe syntax.
 */
public class Expr internal constructor(private val expr: String, private val alias: String?) :
    Statement, CharSequence {
  init {
    require(isSafe(expr)) { "Potential SQL injection: $expr" }
  }

  public constructor(
      expr: Any?
  ) : this(
      if (expr is Expr) expr.expr else DdqlConfig.strategy.resolve(expr),
      (expr as? Expr)?.alias,
  )

  /** Returns the SQL expression. */
  override fun toStatementString(): String = expr

  override fun toString(): String = toStatementString()

  override val length: Int
    get() = expr.length

  override fun get(index: Int): Char = expr[index]

  override fun subSequence(startIndex: Int, endIndex: Int): CharSequence =
      expr.subSequence(startIndex, endIndex)

  private val defaultLabel: String
    get() = expr.replace('.', '_')

  /**
   * The name of the expression in a select list: the `as` alias, or the expression with `.`
   * replaced by `_`, such as `c_created_at` for `c.created_at`.
   *
   * @throws IllegalArgumentException if the label is not an identifier.
   */
  public val label: String
    get() = alias ?: defaultLabel.also { require(isIdentifier(it)) { "Invalid label: $it" } }

  /**
   * Renders the expression as a select list item under its [label].
   *
   * An expression that names itself, or whose label is not an identifier, such as `count(*)`,
   * renders as is.
   */
  internal fun toSelectString(): String =
      if (alias != null || defaultLabel == expr || !isIdentifier(defaultLabel)) expr
      else "$expr as $defaultLabel"

  /**
   * Combines this expression with another using SQL `AND`.
   *
   * Both expressions are wrapped in parentheses.
   *
   * @param other The expression to combine with.
   * @return A new combined expression.
   */
  public infix fun and(other: Any): Expr = Expr("($expr and ${Expr(other)})")

  /**
   * Combines this expression with another using SQL `OR`.
   *
   * Both expressions are wrapped in parentheses.
   *
   * @param other The expression to combine with.
   * @return A new combined expression.
   */
  public infix fun or(other: Any): Expr = Expr("($expr or ${Expr(other)})")
}

/** Provides SQL aliasing through the Kotlin infix `as` function. */
public object As {
  /**
   * Creates an alias for a column, expression, or FROM item, or names a CTE statement.
   *
   * A query statement on either side is wrapped in parentheses.
   *
   * @param alias The alias name, or the statement of a CTE.
   * @return The expression `<this> as <alias>`, labeled by [alias].
   */
  public infix fun Any.`as`(alias: Any): Expr {
    val label = (alias as? Alias)?.name ?: renderTarget(alias)
    val source =
        when (this) {
          is Alias -> name
          is Distinct -> toStatementString()
          else -> renderTarget(this)
        }
    return Expr("$source as $label", label)
  }
}

/** Provides SQL equality comparison operators. */
public object Eq {
  private fun eq(right: Any, left: Any): Expr = Expr("${Expr(right)} = ${Expr(left)}")

  /**
   * Compares this column with a value or expression using `=`.
   *
   * @param param The value or expression to compare against.
   * @return An equality expression.
   */
  public infix fun String.eq(param: Any): Expr = eq(this, param)

  /** Compares this expression with a value or expression using `=`. */
  public infix fun Expr.eq(param: Any): Expr = eq(this, param)

  /**
   * Creates an equality comparison using a named parameter.
   *
   * The parameter name is prefixed with `:`.
   *
   * @param param The named parameter.
   * @return An equality expression.
   */
  public fun eq(param: Any): Expr = eq(param, namedParam(param))
}

/** Provides SQL inequality comparison operators. */
public object Neq {
  private fun neq(right: Any, left: Any): Expr = Expr("${Expr(right)} != ${Expr(left)}")

  /** Compares this column with a value or expression using `!=`. */
  public infix fun String.neq(param: Any): Expr = neq(this, param)

  /** Compares this expression with a value or expression using `!=`. */
  public infix fun Expr.neq(param: Any): Expr = neq(this, param)

  /** Creates an inequality comparison using a named parameter. */
  public fun neq(param: Any): Expr = neq(param, namedParam(param))
}

/** Provides SQL greater-than comparison operators. */
public object Gt {
  private fun gt(right: Any, left: Any): Expr = Expr("${Expr(right)} > ${Expr(left)}")

  /** Checks whether this column is greater than the given value or expression. */
  public infix fun String.gt(param: Any): Expr = gt(this, param)

  /** Checks whether this expression is greater than the given value or expression. */
  public infix fun Expr.gt(param: Any): Expr = gt(this, param)

  /** Creates a greater-than comparison using a named parameter. */
  public fun gt(param: Any): Expr = gt(param, namedParam(param))
}

/** Provides SQL less-than comparison operators. */
public object Lt {
  private fun lt(right: Any, left: Any): Expr = Expr("${Expr(right)} < ${Expr(left)}")

  /** Checks whether this column is less than the given value or expression. */
  public infix fun String.lt(param: Any): Expr = lt(this, param)

  /** Checks whether this expression is less than the given value or expression. */
  public infix fun Expr.lt(param: Any): Expr = lt(this, param)

  /** Creates a less-than comparison using a named parameter. */
  public fun lt(param: Any): Expr = lt(param, namedParam(param))
}

/** Provides SQL greater-than-or-equal comparison operators. */
public object Gte {
  private fun gte(right: Any, left: Any): Expr = Expr("${Expr(right)} >= ${Expr(left)}")

  /** Checks whether this column is greater than or equal to the given value or expression. */
  public infix fun String.gte(param: Any): Expr = gte(this, param)

  /** Checks whether this expression is greater than or equal to the given value or expression. */
  public infix fun Expr.gte(param: Any): Expr = gte(this, param)

  /** Creates a greater-than-or-equal comparison using a named parameter. */
  public fun gte(param: Any): Expr = gte(param, namedParam(param))
}

/** Provides SQL less-than-or-equal comparison operators. */
public object Lte {
  private fun lte(right: Any, left: Any): Expr = Expr("${Expr(right)} <= ${Expr(left)}")

  /** Checks whether this column is less than or equal to the given value or expression. */
  public infix fun String.lte(param: Any): Expr = lte(this, param)

  /** Checks whether this expression is less than or equal to the given value or expression. */
  public infix fun Expr.lte(param: Any): Expr = lte(this, param)

  /** Creates a less-than-or-equal comparison using a named parameter. */
  public fun lte(param: Any): Expr = lte(param, namedParam(param))
}

/** Provides SQL NULL comparison operators. */
public object Null {
  /** Checks whether this column contains a SQL `NULL` value. */
  public fun String.isNull(): Expr = Expr("${Expr(this)} is null")

  /** Checks whether this expression contains a SQL `NULL` value. */
  public fun Expr.isNull(): Expr = Expr("${Expr(this)} is null")

  /** Checks whether this column does not contain a SQL `NULL` value. */
  public fun String.isNotNull(): Expr = Expr("${Expr(this)} is not null")

  /** Checks whether this expression does not contain a SQL `NULL` value. */
  public fun Expr.isNotNull(): Expr = Expr("${Expr(this)} is not null")
}

/** Provides SQL IN comparison operators. */
public object In {
  private fun `in`(right: Any, left: Any): Expr = Expr("${Expr(right)} in (${Expr(left)})")

  /**
   * Creates an `IN` expression using a named parameter.
   *
   * @param param The named parameter.
   * @return An `IN` expression.
   */
  public fun `in`(param: Any): Expr = `in`(param, namedParam(param))

  /**
   * Checks whether this expression matches any value in the given expression.
   *
   * @param value The value, parameter, or expression to match against.
   * @return An `IN` expression.
   */
  public infix fun String.`in`(value: Any): Expr = `in`(this, value)

  /** Checks whether this expression matches any value in the given expression. */
  public infix fun Expr.`in`(value: Any): Expr = `in`(this, value)
}

internal fun namedParam(value: Any): String = ":${Expr(value)}"

/**
 * Checks whether a SQL expression contains only allowed syntax.
 *
 * Rejects semicolons, SQL comments, and raw single-quoted string literals, while allowing
 * single-quoted JSONB key and path accessors.
 *
 * @param sql The SQL expression to validate.
 * @return `true` if the SQL expression is considered safe; `false` otherwise.
 */
private fun isSafe(sql: String): Boolean {
  if (sql.contains(";")) return false

  // Block SQL comments (--, #, /* ... */, */), but not the JSONB path operators #> and #>>
  val commentPattern = Regex("(--|#(?!>)|/\\*|\\*/)")
  if (commentPattern.containsMatchIn(sql)) return false

  // Allow valid JSONB key accessors (e.g., data->'key' or data->>'key').
  val jsonbCleaned = sql.replace(Regex("(->|->>|#>|#>>)\\s*'[^']*'"), "___JSONB_KEY___")

  // Reject raw string literals.
  return !jsonbCleaned.contains("'")
}

/** Provides SQL type casts. */
public object Cast {
  private fun cast(target: Any, type: Any): Expr = Expr("CAST(${Expr(target)} AS ${Expr(type)})")

  /** Casts this column to the given SQL type. */
  public fun String.cast(type: Any): Expr = cast(this, type)

  /** Casts this expression to the given SQL type. */
  public fun Expr.cast(type: Any): Expr = cast(this, type)
}

/** Provides the SQL AT TIME ZONE conversion. */
public object AtTimeZone {
  private fun atTimeZone(target: Any, zone: Any): Expr =
      Expr("${Expr(target)} at time zone ${Expr(zone)}")

  /** Converts this column to the given time zone. */
  public infix fun String.atTimeZone(zone: Any): Expr = atTimeZone(this, zone)

  /** Converts this expression to the given time zone. */
  public infix fun Expr.atTimeZone(zone: Any): Expr = atTimeZone(this, zone)
}

/** Provides SQL COLLATE expressions. */
public object Collate {
  private fun collate(target: Any, collation: Any): Expr =
      Expr("${Expr(target)} collate ${Expr(collation)}")

  /** Applies the given collation to this column. */
  public infix fun String.collate(collation: Any): Expr = collate(this, collation)

  /** Applies the given collation to this expression. */
  public infix fun Expr.collate(collation: Any): Expr = collate(this, collation)
}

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
  override fun toStatementString(): String = "$operator (${Expr(target)})"

  override fun toString(): String = toStatementString()
}

/** Creates an `ANY` quantified operand. */
public fun any(target: Any): Quantifier = Quantifier("any", target)

/** Creates an `ALL` quantified operand. */
public fun all(target: Any): Quantifier = Quantifier("all", target)

/** Creates a `SOME` quantified operand. */
public fun some(target: Any): Quantifier = Quantifier("some", target)

/** Applies a SQL FILTER clause to an aggregate expression. */
public object Filter {
  private fun filtered(aggregate: Any, condition: Any): Expr =
      Expr("${Expr(aggregate)} filter (where ${Expr(condition)})")

  public infix fun String.filter(condition: Any): Expr = filtered(this, condition)

  public infix fun Expr.filter(condition: Any): Expr = filtered(this, condition)
}

private val identifier = Regex("[A-Za-z_][A-Za-z0-9_]*")

/** Returns whether [name] is a SQL identifier. */
public fun isIdentifier(name: String): Boolean = identifier.matches(name)
