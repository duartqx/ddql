package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.expr.Expr
import io.github.duartqx.ddql.interfaces.OrderStatement
import io.github.duartqx.ddql.interfaces.Statement

/**
 * Represents an ORDER BY expression with a target column or SQL expression.
 *
 * Serves as the base class for ascending ([Asc]) and descending ([Desc]) ordering definitions.
 *
 * @property target The column or expression used for ordering.
 */
public sealed class Order(public val target: Any) : OrderStatement, Statement {
  private var nulls: NullPlacement? = null

  protected abstract val direction: String

  internal fun setNulls(placement: NullPlacement) {
    check(nulls == null) { "order by cannot combine nulls first and nulls last" }
    nulls = placement
  }

  override fun toString(): String = buildString {
    append(Expr("$target $direction"))
    nulls?.let { append(" nulls ${it.sql}") }
  }

  override fun toOrderString(): String = toString()

  override fun toStatementString(): String = toString()
}

/** NULL placement tokens for the ORDER BY builder. */
public sealed class NullPlacement(internal val sql: String) {
  public object First : NullPlacement("first")

  public object Last : NullPlacement("last")
}

/** Represents ascending SQL ordering using `ASC`. */
public class Asc(target: Any) : Order(Expr(target)) {
  override val direction: String = "asc"
}

/** Represents descending SQL ordering using `DESC`. */
public class Desc(target: Any) : Order(Expr(target)) {
  override val direction: String = "desc"
}

/** Represents SQL ordering by a custom operator using `USING`. */
public class Using(target: Any, operator: Any) : Order(Expr(target)) {
  override val direction: String = "using ${Expr(operator)}"
}

/**
 * Builds an SQL ORDER BY clause with multiple ordering expressions.
 *
 * Supports combining ascending and descending ordering definitions.
 *
 * Example:
 * ```kotlin
 * OrderBy().apply {
 *   asc("created_at")
 *   desc("name")
 * }
 * ```
 */
public class OrderBy : OrderStatement, Statement {
  private val orders = mutableListOf<Order>()

  /** Places NULL values first in the current ordering expression. */
  public val first: NullPlacement
    get() = NullPlacement.First

  /** Places NULL values last in the current ordering expression. */
  public val last: NullPlacement
    get() = NullPlacement.Last

  /**
   * Adds an ascending ordering expression.
   *
   * @param target The column or expression to sort by.
   * @return This [OrderBy] instance.
   */
  public infix fun asc(target: Any): OrderBy = apply { orders.add(Asc(target)) }

  /**
   * Adds a descending ordering expression.
   *
   * @param target The column or expression to sort by.
   * @return This [OrderBy] instance.
   */
  public infix fun desc(target: Any): OrderBy = apply { orders.add(Desc(target)) }

  /** Adds an ordering expression that uses a custom operator. */
  public fun using(target: Any, operator: Any): OrderBy = apply {
    orders.add(Using(target, operator))
  }

  /** Sets NULL placement on the most recently added ordering expression. */
  public infix fun nulls(placement: NullPlacement): OrderBy = apply {
    val order = orders.lastOrNull() ?: error("order by nulls requires an ordering expression")
    order.setNulls(placement)
  }

  /**
   * Returns all ordering expressions separated by commas.
   *
   * @return The generated ORDER BY expressions.
   */
  override fun toString(): String = orders.joinToString(", ") { it.toOrderString() }

  /** Returns the ordering expressions. */
  override fun toOrderString(): String = toString()

  /** Returns the ordering expressions as a SQL statement. */
  override fun toStatementString(): String = toString()
}
