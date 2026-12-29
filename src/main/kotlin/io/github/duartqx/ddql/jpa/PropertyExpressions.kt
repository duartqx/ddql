package io.github.duartqx.ddql.jpa

import io.github.duartqx.ddql.DdqlConfig
import io.github.duartqx.ddql.sql.Alias
import io.github.duartqx.ddql.sql.As
import io.github.duartqx.ddql.sql.Bound
import io.github.duartqx.ddql.sql.Expr
import io.github.duartqx.ddql.sql.NamedBound
import io.github.duartqx.ddql.sql.TableAlias
import java.sql.ResultSet
import kotlin.reflect.KClass
import kotlin.reflect.KProperty1

/** Creates an alias for a property. */
public infix fun <T : Any> KProperty1<T, *>.`as`(alias: Any): Expr {
  val property: Any = this
  return with(As) { property `as` alias }
}

/** Binds a value to a property, naming the parameter after the column. */
public fun <T : Any> KProperty1<T, *>.bind(value: Any?): Bound =
    Bound(Expr(this), requiredParameter(this).removePrefix(":"), value)

/** Renders the named parameter of a property, such as `:keeper_id`. */
public fun <T : Any> KProperty1<T, *>.bound(): Expr = Expr(requiredParameter(this))

/** Binds a value to a property under an explicit parameter name. */
public fun <T : Any> KProperty1<T, *>.bind(param: String, value: Any?): Bound =
    NamedBound(Expr(this), param, value)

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

/**
 * Creates an alias bound to the table of an entity, rendered as `<table> as <name>` as a FROM or
 * join target.
 */
public fun alias(entity: KClass<*>, name: String): Alias = TableAlias(name) { entity.table }

/**
 * Reads the column labeled `alias[property].label` as the type of the property, through the
 * configured [JpaExprStrategy].
 *
 * @throws IllegalStateException if the column is SQL `NULL`.
 */
public inline fun <reified A : Any> ResultSet.required(
    alias: Alias,
    property: KProperty1<*, A?>,
): A = checkNotNull(optional(alias, property)) { "Column ${alias[property].label} is null" }

/**
 * Reads the column labeled `alias[property].label` as the type of the property, or `null` when the
 * column is SQL `NULL`, such as a column of a left join that matched no row.
 */
public inline fun <reified A : Any> ResultSet.optional(
    alias: Alias,
    property: KProperty1<*, A?>,
): A? = readColumn(alias, property) as A?

@PublishedApi
@JvmSynthetic
internal fun ResultSet.readColumn(alias: Alias, property: KProperty1<*, *>): Any? {
  val strategy = DdqlConfig.strategy as JpaExprStrategy
  val label = "${alias.name}.${strategy.columnName(property)}".replace('.', '_')

  return strategy.readValue(property, getObject(label))
}

internal fun <T : Any> requiredParameter(property: KProperty1<T, *>): String =
    requireNotNull(DdqlConfig.strategy.resolveParameter(property)) {
      "Property ${property.name} did not resolve to a named parameter"
    }
