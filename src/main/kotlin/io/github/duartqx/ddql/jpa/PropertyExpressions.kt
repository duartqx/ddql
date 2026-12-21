package io.github.duartqx.ddql.jpa

import io.github.duartqx.ddql.DdqlConfig
import io.github.duartqx.ddql.Statement
import io.github.duartqx.ddql.sql.Bound
import io.github.duartqx.ddql.sql.Expr
import kotlin.reflect.KClass
import kotlin.reflect.KProperty1

/** Creates an alias for a property. */
public infix fun <T : Any> KProperty1<T, *>.`as`(alias: Any): Pair<Any, Any> = this to alias

/** Creates an alias for a property whose value is a statement. */
public infix fun <T : Any> KProperty1<T, *>.`as`(statement: Statement): Pair<Any, Statement> =
    this to statement

/** Binds a value to a property, naming the parameter after the column. */
public fun <T : Any> KProperty1<T, *>.bind(value: Any?): Bound =
    Bound(Expr(this), requiredParameter(this).removePrefix(":"), value, false)

/** Renders the named parameter of a property, such as `:invoice_id`. */
public fun <T : Any> KProperty1<T, *>.bound(): Expr = Expr(requiredParameter(this))

/** Binds a value to a property under an explicit parameter name. */
public fun <T : Any> KProperty1<T, *>.bind(param: String, value: Any?): Bound =
    Bound(Expr(this), param, value, true)

/** Compares a property with a value or expression using `=`. */
public infix fun <T : Any> KProperty1<T, *>.eq(param: Any): Expr =
    Expr("${Expr(this)} = ${Expr(param)}")

/** Compares a property with a value or expression using `!=`. */
public infix fun <T : Any> KProperty1<T, *>.neq(param: Any): Expr =
    Expr("${Expr(this)} != ${Expr(param)}")

/** Checks whether a property is greater than the given value or expression. */
public infix fun <T : Any> KProperty1<T, *>.gt(param: Any): Expr =
    Expr("${Expr(this)} > ${Expr(param)}")

/** Checks whether a property is greater than or equal to the given value or expression. */
public infix fun <T : Any> KProperty1<T, *>.gte(param: Any): Expr =
    Expr("${Expr(this)} >= ${Expr(param)}")

/** Checks whether a property is less than the given value or expression. */
public infix fun <T : Any> KProperty1<T, *>.lt(param: Any): Expr =
    Expr("${Expr(this)} < ${Expr(param)}")

/** Checks whether a property is less than or equal to the given value or expression. */
public infix fun <T : Any> KProperty1<T, *>.lte(param: Any): Expr =
    Expr("${Expr(this)} <= ${Expr(param)}")

/** Checks whether a property matches any value in the given expression. */
public infix fun <T : Any> KProperty1<T, *>.`in`(value: Any): Expr =
    Expr("${Expr(this)} in (${Expr(value)})")

/** Checks whether a property contains a SQL `NULL` value. */
public fun <T : Any> KProperty1<T, *>.isNull(): Expr = Expr("${Expr(this)} is null")

/** Checks whether a property does not contain a SQL `NULL` value. */
public fun <T : Any> KProperty1<T, *>.isNotNull(): Expr = Expr("${Expr(this)} is not null")

/** Checks whether a property is distinct from another expression, treating NULL as comparable. */
public infix fun <T : Any> KProperty1<T, *>.isDistinctFrom(other: Any): Expr =
    Expr("${Expr(this)} is distinct from ${Expr(other)}")

/**
 * Checks whether a property is not distinct from another expression, treating NULL as comparable.
 */
public infix fun <T : Any> KProperty1<T, *>.isNotDistinctFrom(other: Any): Expr =
    Expr("${Expr(this)} is not distinct from ${Expr(other)}")

/** Checks whether a property is not distinct from its own named parameter. */
public fun <T : Any> KProperty1<T, *>.isNotDistinctFrom(): Expr =
    Expr("${Expr(this)} is not distinct from ${requiredParameter(this)}")

/** The column name of a property, resolved through the configured [JpaExprStrategy]. */
public val KProperty1<*, *>.column: String
  get() = (DdqlConfig.strategy as JpaExprStrategy).columnName(this)

/** The table name of an entity class, resolved through the configured [JpaExprStrategy]. */
public val KClass<*>.table: String
  get() = (DdqlConfig.strategy as JpaExprStrategy).tableName(this)

internal fun <T : Any> requiredParameter(property: KProperty1<T, *>): String =
    requireNotNull(DdqlConfig.strategy.resolveParameter(property)) {
      "Property ${property.name} did not resolve to a named parameter"
    }
