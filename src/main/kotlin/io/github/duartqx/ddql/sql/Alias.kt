package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.Statement

/**
 * Represents a table alias that qualifies the columns read through it.
 *
 * An alias bound to a table renders `<table> as <name>` as a FROM or join target. The table
 * resolves when the target renders.
 *
 * @property name The alias name.
 */
public class Alias
internal constructor(public val name: String, private val table: (() -> String)?) : Statement {

  /** Creates an alias with the given name. */
  public constructor(name: String) : this(name, null)

  override fun toStatementString(): String = name

  override fun toString(): String = toStatementString()

  /**
   * Reads a column through the alias.
   *
   * @param column The column name, property, or expression.
   * @return The qualified column expression.
   */
  public operator fun get(column: Any): Expr = Expr("$name.${Expr(column)}")

  internal fun toTableString(): String = if (table == null) name else "${Expr(table())}"

  internal fun toTargetString(): String = if (table == null) name else "${toTableString()} as $name"
}

/** Creates an alias with the given name. */
public fun alias(name: String): Alias = Alias(name)
