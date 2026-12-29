package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.Statement

/**
 * Represents a SQL EXISTS expression.
 *
 * Wraps a subquery and evaluates whether it returns any rows.
 *
 * @property stmt The subquery to evaluate.
 */
public open class Exists(public val stmt: Statement) : Statement {

  /** Returns the opposite existence check. */
  public open operator fun not(): Exists = NotExists(stmt)

  override fun toStatementString(): String = "exists (${stmt.toStatementString()})"

  override fun toString(): String = toStatementString()
}

/** Represents a SQL NOT EXISTS expression. */
public class NotExists(stmt: Statement) : Exists(stmt) {
  override fun not(): Exists = Exists(stmt)

  override fun toStatementString(): String = "not ${super.toStatementString()}"
}

/**
 * Creates an EXISTS expression from a subquery builder.
 *
 * Example:
 * ```kotlin
 * // EXISTS
 * exists {
 *   select("id") from "users"
 *   where("active" eq true)
 * }
 *
 * // NOT EXISTS
 * !exists {
 *   select("id") from "users"
 *   where("active" eq true)
 * }
 * ```
 *
 * @param block The builder used to construct the subquery.
 * @return An [Exists] expression wrapping the generated subquery.
 */
public fun exists(stmt: Statement): Exists = Exists(stmt)
