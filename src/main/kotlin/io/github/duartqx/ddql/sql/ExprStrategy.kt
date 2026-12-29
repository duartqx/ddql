package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.Statement
import kotlin.reflect.KClass
import kotlin.reflect.KProperty

/** Resolves a value into a SQL expression. */
public abstract class ExprStrategy internal constructor() {
  /** Returns the SQL for the given value. */
  @JvmSynthetic internal abstract fun resolve(value: Any?): String

  /**
   * Returns the named parameter for a value that stands for a bound parameter, or `null` when the
   * value is not a bound parameter.
   */
  @JvmSynthetic internal open fun resolveParameter(value: Any?): String? = null

  /** Returns the value the executor binds for a bound value. */
  @JvmSynthetic internal open fun resolveValue(value: Any?): Any? = value
}

/**
 * Resolves strings, statements, aliases, and any other value through `toString`.
 *
 * A Kotlin property or class names a column or a table only through a configured strategy, so both
 * throw here.
 */
public object DefaultExprStrategy : ExprStrategy() {
  @JvmSynthetic
  override fun resolve(value: Any?): String =
      when (value) {
        is String -> value
        is Statement -> value.toStatementString()
        is KProperty<*>,
        is KClass<*> -> error("$value requires a strategy, set through DdqlConfig.useStrategy")
        else -> value.toString()
      }
}
