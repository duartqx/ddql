package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.interfaces.Statement

/**
 * Represents a SQL LATERAL subquery used as a FROM source.
 *
 * @property target The lateral subquery or expression, optionally aliased.
 */
public class Lateral(public val target: Any) : Statement {

  /** Builds the LATERAL FROM item. */
  override fun toStatementString(): String = "lateral ${renderTarget(target)}"

  override fun toString(): String = toStatementString()
}

/**
 * Creates a LATERAL subquery for use in a FROM clause.
 *
 * Example:
 * ```kotlin
 * from(lateral(select("id") { from("orders") } `as` "o"))
 * ```
 *
 * @param target The lateral subquery or expression, optionally aliased.
 * @return A [Lateral] from item.
 */
public fun lateral(target: Any): Lateral = Lateral(target)
