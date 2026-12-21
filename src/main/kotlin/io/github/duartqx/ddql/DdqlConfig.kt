package io.github.duartqx.ddql

import io.github.duartqx.ddql.sql.DefaultExprStrategy
import io.github.duartqx.ddql.sql.ExprStrategy
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Holds the global ddql configuration.
 *
 * The strategy is global and belongs to startup. Set it once before any statement is built.
 */
public object DdqlConfig {
  private val strategySet = AtomicBoolean(false)

  @Volatile
  @get:JvmSynthetic
  @set:JvmSynthetic
  internal var strategy: ExprStrategy = DefaultExprStrategy

  /**
   * Sets the global strategy.
   *
   * @throws IllegalStateException if the strategy is already set.
   */
  public fun useStrategy(strategy: ExprStrategy) {
    check(strategySet.compareAndSet(false, true)) { "The ddql strategy is already set" }

    this.strategy = strategy
  }
}
