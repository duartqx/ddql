package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.expr.Expr
import io.github.duartqx.ddql.interfaces.Statement

/**
 * Renders a FROM item.
 *
 * A query statement is wrapped in parentheses so it can carry an alias. A statement that is already
 * a FROM item renders as is.
 */
internal fun renderTarget(target: Any): String =
    when {
      target is Lateral -> target.toStatementString()
      target is Statement -> "(${target.toStatementString()})"
      target is Pair<*, *> && target.first is Statement ->
          "(${Expr(target.first)}) as ${Expr(target.second)}"
      else -> "${Expr(target)}"
    }
