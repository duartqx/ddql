package io.github.duartqx.ddql.expr

/**
 * Represents the dynamic condition of a query.
 *
 * Returns the condition together with the values it binds, or `null` when the query has no
 * condition.
 */
public fun interface Spec {
  /** Returns the condition of the query, or `null` when there is none. */
  public fun toWhere(): Where?
}
