package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.Statement

private fun function(name: String, vararg arguments: Any): Expr =
    Expr("$name(${arguments.joinToString(", ") { Expr(it) }})")

private fun function(name: String, arguments: List<Any>): Expr =
    Expr("$name(${arguments.joinToString(", ") { Expr(it) }})")

private fun offsetFunction(name: String, expression: Any, offset: Any?, default: Any?): Expr {
  require(offset != null || default == null) { "$name default requires an offset" }

  return function(
      name,
      buildList {
        add(expression)
        offset?.let(::add)
        default?.let(::add)
      },
  )
}

/** Creates `count(*)` or `count(expression)`. */
public fun count(vararg expressions: Any): Expr =
    if (expressions.isEmpty()) function("count", "*") else function("count", *expressions)

/** Creates `sum(expression)`. */
public fun sum(expression: Any): Expr = function("sum", expression)

/** Creates `avg(expression)`. */
public fun avg(expression: Any): Expr = function("avg", expression)

/** Creates `min(expression)`. */
public fun min(expression: Any): Expr = function("min", expression)

/** Creates `max(expression)`. */
public fun max(expression: Any): Expr = function("max", expression)

/** Creates `row_number()`. */
public fun rowNumber(): Expr = function("row_number")

/** Creates `rank()`. */
public fun rank(): Expr = function("rank")

/** Creates `dense_rank()`. */
public fun denseRank(): Expr = function("dense_rank")

/** Creates `percent_rank()`. */
public fun percentRank(): Expr = function("percent_rank")

/** Creates `cume_dist()`. */
public fun cumeDist(): Expr = function("cume_dist")

/** Creates `ntile(buckets)`. */
public fun ntile(buckets: Any): Expr = function("ntile", buckets)

/** Creates `lag(expression [, offset [, default]])`. */
public fun lag(expression: Any, offset: Any? = null, default: Any? = null): Expr =
    offsetFunction("lag", expression, offset, default)

/** Creates `lead(expression [, offset [, default]])`. */
public fun lead(expression: Any, offset: Any? = null, default: Any? = null): Expr =
    offsetFunction("lead", expression, offset, default)

/** Creates `first_value(expression)`. */
public fun firstValue(expression: Any): Expr = function("first_value", expression)

/** Creates `last_value(expression)`. */
public fun lastValue(expression: Any): Expr = function("last_value", expression)

/** Creates `nth_value(expression, n)`. */
public fun nthValue(expression: Any, n: Any): Expr = function("nth_value", expression, n)

/** Creates `(statement)`, a scalar subquery for a select list, a `having`, or a comparison. */
public fun scalar(statement: Statement): Expr = Expr("($statement)")

/** Creates `coalesce(expression, ...)`. */
public fun coalesce(vararg expressions: Any): Expr {
  require(expressions.isNotEmpty()) { "coalesce requires at least one expression" }

  return function("coalesce", *expressions)
}

/** Creates `current_timestamp`. */
public fun currentTimestamp(): Expr = Expr("current_timestamp")
