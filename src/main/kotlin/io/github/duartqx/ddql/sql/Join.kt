package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.expr.Expr
import io.github.duartqx.ddql.interfaces.JoinStatement
import io.github.duartqx.ddql.interfaces.Statement

/**
 * Represents a SQL JOIN clause that requires an ON condition.
 *
 * Serves as the base class for LEFT, RIGHT, FULL, and INNER joins, lateral variants included. A
 * join takes exactly one condition, either an ON expression or a USING column list.
 *
 * @property target The table, subquery, or expression to join.
 */
public sealed class Join(public val target: Any) : JoinStatement {
  public lateinit var on: Expr
  private var hasOn = false
  private var usingColumns: List<Any>? = null

  /**
   * Defines the ON condition for the join.
   *
   * @param expr The expression used to match rows between tables.
   * @return This join instance.
   */
  public infix fun on(expr: Any): Join = apply {
    check(usingColumns == null) { "join cannot combine on and using" }
    on = Expr(expr)
    hasOn = true
  }

  /**
   * Defines the USING column list for the join.
   *
   * @param columns The columns matched by both sides of the join.
   * @return This join instance.
   */
  public fun using(vararg columns: Any): Join = apply {
    check(!hasOn) { "join cannot combine on and using" }
    require(columns.isNotEmpty()) { "join using requires at least one column" }
    usingColumns = columns.toList()
  }

  /** Builds the ON or USING condition of the join. */
  protected fun condition(): String {
    val columns = usingColumns
    if (columns != null) {
      return "using (${columns.joinToString(", ") { Expr(it) }})"
    }

    check(hasOn) { "join requires on or using" }
    return "on $on"
  }
}

/**
 * Represents a SQL LEFT JOIN.
 *
 * Returns all rows from the left side and matching rows from the right side. Unmatched right-side
 * columns are filled with NULL.
 *
 * @param target The table, subquery, or expression to join.
 */
public class Left(target: Any) : Join(target) {

  /**
   * Builds the LEFT JOIN clause.
   *
   * @return The generated SQL JOIN expression.
   */
  override fun toJoinString(): String = "left join ${renderTarget(target)} ${condition()}"
}

/**
 * Represents a SQL LEFT JOIN LATERAL.
 *
 * @param target The table, subquery, or expression to join.
 */
public class LeftLateral(target: Any) : Join(target) {

  /** Builds the LEFT JOIN LATERAL clause. */
  override fun toJoinString(): String = "left join lateral ${renderTarget(target)} ${condition()}"
}

/**
 * Represents a SQL RIGHT JOIN.
 *
 * Returns all rows from the right side and matching rows from the left side. Unmatched left-side
 * columns are filled with NULL.
 *
 * @param target The table, subquery, or expression to join.
 */
public class Right(target: Any) : Join(target) {

  /**
   * Builds the RIGHT JOIN clause.
   *
   * @return The generated SQL JOIN expression.
   */
  override fun toJoinString(): String = "right join ${renderTarget(target)} ${condition()}"
}

/**
 * Represents a SQL FULL JOIN.
 *
 * Returns rows from both sides, filling missing columns with NULL on either side.
 *
 * @param target The table, subquery, or expression to join.
 */
public class Full(target: Any) : Join(target) {

  /** Builds the FULL JOIN clause. */
  override fun toJoinString(): String = "full join ${renderTarget(target)} ${condition()}"
}

/**
 * Represents a SQL INNER JOIN.
 *
 * Returns only rows with matching values on both sides of the join.
 *
 * @param target The table, subquery, or expression to join.
 */
public class Inner(target: Any) : Join(target) {

  /**
   * Builds the INNER JOIN clause.
   *
   * @return The generated SQL JOIN expression.
   */
  override fun toJoinString(): String = "join ${renderTarget(target)} ${condition()}"
}

/**
 * Represents a SQL INNER JOIN LATERAL.
 *
 * @param target The table, subquery, or expression to join.
 */
public class InnerLateral(target: Any) : Join(target) {

  /** Builds the INNER JOIN LATERAL clause. */
  override fun toJoinString(): String = "join lateral ${renderTarget(target)} ${condition()}"
}

/**
 * Represents a SQL cross join, which takes no ON condition.
 *
 * @property target The table, subquery, or expression to join.
 */
public sealed class CrossJoin(public val target: Any) : JoinStatement

/**
 * Represents a SQL CROSS JOIN.
 *
 * @param target The table, subquery, or expression to join.
 */
public class Cross(target: Any) : CrossJoin(target) {

  /** Builds the CROSS JOIN clause. */
  override fun toJoinString(): String = "cross join ${renderTarget(target)}"
}

/**
 * Represents a SQL CROSS JOIN LATERAL.
 *
 * @param target The table, subquery, or expression to join.
 */
public class CrossLateral(target: Any) : CrossJoin(target) {

  /** Builds the CROSS JOIN LATERAL clause. */
  override fun toJoinString(): String = "cross join lateral ${renderTarget(target)}"
}

/**
 * Represents a SQL NATURAL JOIN, which matches all columns with the same name.
 *
 * @param target The table, subquery, or expression to join.
 */
public class Natural(public val target: Any) : JoinStatement {

  /** Builds the NATURAL JOIN clause. */
  override fun toJoinString(): String = "natural join ${renderTarget(target)}"
}

/** Wraps a statement target in parentheses and renders its alias. */
internal fun renderTarget(target: Any): String =
    when {
      target is Statement -> "(${target.toStatementString()})"
      target is Pair<*, *> && target.first is Statement ->
          "(${Expr(target.first)}) as ${Expr(target.second)}"
      else -> "${Expr(target)}"
    }

/**
 * Creates a LEFT JOIN for the specified target.
 *
 * Example:
 * ```kotlin
 * left("orders") on ("users.id" eq "orders.user_id")
 * ```
 *
 * @param target The table, subquery, or expression to join.
 * @return A [Left] join instance.
 */
public fun left(target: Any): Join = Left(target)

/**
 * Creates a RIGHT JOIN for the specified target.
 *
 * Example:
 * ```kotlin
 * right("orders") on ("users.id" eq "orders.user_id")
 * ```
 *
 * @param target The table, subquery, or expression to join.
 * @return A [Right] join instance.
 */
public fun right(target: Any): Join = Right(target)

/**
 * Creates an INNER JOIN for the specified target.
 *
 * Example:
 * ```kotlin
 * inner("orders") on ("users.id" eq orders.user_id")
 * ```
 *
 * @param target The table, subquery, or expression to join.
 * @return An [Inner] join instance.
 */
public fun inner(target: Any): Join = Inner(target)

/** Creates a FULL JOIN for the specified target. */
public fun full(target: Any): Join = Full(target)

/** Creates a NATURAL JOIN for the specified target. */
public fun natural(target: Any): JoinStatement = Natural(target)

/** Creates a LEFT JOIN LATERAL for the specified target. */
public fun leftLateral(target: Any): Join = LeftLateral(target)

/** Creates an INNER JOIN LATERAL for the specified target. */
public fun innerLateral(target: Any): Join = InnerLateral(target)

/** Creates a CROSS JOIN for the specified target. */
public fun cross(target: Any): CrossJoin = Cross(target)

/** Creates a CROSS JOIN LATERAL for the specified target. */
public fun crossLateral(target: Any): CrossJoin = CrossLateral(target)
