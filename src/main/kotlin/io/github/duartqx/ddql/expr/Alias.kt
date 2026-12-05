package io.github.duartqx.ddql.expr

import io.github.duartqx.ddql.interfaces.Statement

/**
 * Represents a table alias that qualifies the columns read through it.
 *
 * @property name The alias name.
 * @constructor Creates an alias with the given name.
 */
public class Alias(public val name: String) : Statement {
  override fun toStatementString(): String = name

  /**
   * Reads a column through the alias.
   *
   * @param column The column name, property, or expression.
   * @return The qualified column expression.
   */
  public operator fun get(column: Any): Expr = Expr("$name.${Expr(column)}")
}

/** Creates an alias with the given name. */
public fun alias(name: String): Alias = Alias(name)
