package io.github.duartqx.ddql

import io.github.duartqx.ddql.sql.DefaultExprStrategy
import io.github.duartqx.ddql.sql.ExprStrategy

/**
 * Holds the global ddql configuration.
 *
 * The strategy is global and belongs to startup. Set it once before any statement is built.
 */
public object DdqlConfig {
  @Volatile
  @PublishedApi
  @get:JvmSynthetic
  @set:JvmSynthetic
  internal var strategy: ExprStrategy = DefaultExprStrategy

  /**
   * Sets the global strategy.
   *
   * A later call with an equal strategy keeps the first strategy.
   *
   * @throws IllegalStateException if a different strategy is already set.
   */
  @Synchronized
  public fun useStrategy(strategy: ExprStrategy) {
    when (this.strategy) {
      DefaultExprStrategy -> this.strategy = strategy
      strategy -> return
      else -> error("A different ddql strategy is already set")
    }
  }
}
