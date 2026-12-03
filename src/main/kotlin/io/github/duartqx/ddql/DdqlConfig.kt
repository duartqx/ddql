package io.github.duartqx.ddql

import io.github.duartqx.ddql.expr.DefaultExprStrategy
import io.github.duartqx.ddql.expr.ExprStrategy

/**
 * Holds the global ddql configuration.
 *
 * The strategy is global and belongs to startup. Set it once before any statement is built.
 */
public object DdqlConfig {
  public var strategy: ExprStrategy = DefaultExprStrategy
}
