package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.Statement

/**
 * Represents a table alias that qualifies the columns read through it.
 *
 * @property name The alias name.
 */
public open class Alias(public val name: String) : Statement {
  override fun toStatementString(): String = name

  override fun toString(): String = toStatementString()

  /**
   * Reads a column through the alias.
   *
   * @param column The column name, property, or expression.
   * @return The qualified column expression.
   */
  public operator fun get(column: Any): Expr = Expr("$name.${Expr(column)}")

  internal open fun toTableString(): String = name

  internal open fun toTargetString(): String = name
}

/**
 * An alias bound to a table, which renders `<table> as <name>` as a FROM or join target. The table
 * resolves when the target renders.
 */
internal class TableAlias(name: String, private val table: () -> String) : Alias(name) {
  override fun toTableString(): String = "${Expr(table())}"

  override fun toTargetString(): String = "${toTableString()} as $name"
}

/** Creates an alias with the given name. */
public fun alias(name: String): Alias = Alias(name)
