package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.expr.Expr
import io.github.duartqx.ddql.interfaces.JoinStatement
import io.github.duartqx.ddql.interfaces.Statement

/**
 * Represents a SQL JOIN clause that requires an ON condition.
 *
 * Serves as the base class for LEFT, RIGHT, and INNER joins, lateral variants included.
 *
 * @property target The table, subquery, or expression to join.
 */
public sealed class Join(public val target: Any) : JoinStatement {
  public lateinit var on: Expr

  /**
   * Defines the ON condition for the join.
   *
   * @param expr The expression used to match rows between tables.
   * @return This join instance.
   */
  public infix fun on(expr: Any): Join = apply { on = Expr(expr) }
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
  override fun toJoinString(): String = "left join ${renderTarget(target)} on $on"
}

/**
 * Represents a SQL LEFT JOIN LATERAL.
 *
 * @param target The table, subquery, or expression to join.
 */
public class LeftLateral(target: Any) : Join(target) {

  /** Builds the LEFT JOIN LATERAL clause. */
  override fun toJoinString(): String = "left join lateral ${renderTarget(target)} on $on"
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
  override fun toJoinString(): String = "right join ${renderTarget(target)} on $on"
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
  override fun toJoinString(): String = "join ${renderTarget(target)} on $on"
}

/**
 * Represents a SQL INNER JOIN LATERAL.
 *
 * @param target The table, subquery, or expression to join.
 */
public class InnerLateral(target: Any) : Join(target) {

  /** Builds the INNER JOIN LATERAL clause. */
  override fun toJoinString(): String = "join lateral ${renderTarget(target)} on $on"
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

/** Wraps a statement target in parentheses and renders its alias. */
private fun renderTarget(target: Any): String =
    when {
      target is Statement -> "(${target.toStatementString()})"
      target is Pair<*, *> && target.first is Statement ->
          "(${Expr(target.first)}) as ${Expr(target.second)}"
      else -> Expr(target).toString()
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

/** Creates a LEFT JOIN LATERAL for the specified target. */
public fun leftLateral(target: Any): Join = LeftLateral(target)

/** Creates an INNER JOIN LATERAL for the specified target. */
public fun innerLateral(target: Any): Join = InnerLateral(target)

/** Creates a CROSS JOIN for the specified target. */
public fun cross(target: Any): CrossJoin = Cross(target)

/** Creates a CROSS JOIN LATERAL for the specified target. */
public fun crossLateral(target: Any): CrossJoin = CrossLateral(target)
