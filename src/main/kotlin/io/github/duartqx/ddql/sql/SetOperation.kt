package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.expr.Expr
import io.github.duartqx.ddql.interfaces.OrderStatement
import io.github.duartqx.ddql.interfaces.Statement

/**
 * Combines two statements with a SQL set operation.
 *
 * Each branch is wrapped in parentheses. Ordering and row limits apply to the combined result.
 */
public class SetOperation
internal constructor(
    private val left: Statement,
    private val operator: String,
    private val right: Statement,
) : Statement {
  private val orderBys = mutableListOf<OrderStatement>()
  private var limitClause = ""
  private var offsetClause = ""

  /** Adds an ORDER BY clause to the combined result. */
  public fun orderBy(builder: OrderBy.() -> Unit): SetOperation = apply {
    orderBys.add(OrderBy().apply(builder))
  }

  /** Limits the number of rows returned by the combined result. */
  public fun limit(count: Any): SetOperation = apply {
    limitClause = "limit ${Expr(count)}"
  }

  /** Skips the given number of rows in the combined result. */
  public fun offset(count: Any): SetOperation = apply {
    offsetClause = "offset ${Expr(count)}"
  }

  override fun toString(): String = buildList {
    add("(${left.toStatementString()}) $operator (${right.toStatementString()})")
    if (orderBys.isNotEmpty()) add(orderBys.toStatementString())
    add(limitClause)
    add(offsetClause)
  }
      .filter(String::isNotEmpty)
      .joinToString(" ")

  override fun toStatementString(): String = toString()
}

/** Combines two statements with SQL `UNION`. */
public infix fun Statement.union(other: Statement): SetOperation =
    SetOperation(this, "union", other)

/** Combines two statements with SQL `UNION ALL`. */
public infix fun Statement.unionAll(other: Statement): SetOperation =
    SetOperation(this, "union all", other)

/** Combines two statements with SQL `INTERSECT`. */
public infix fun Statement.intersect(other: Statement): SetOperation =
    SetOperation(this, "intersect", other)

/** Combines two statements with SQL `INTERSECT ALL`. */
public infix fun Statement.intersectAll(other: Statement): SetOperation =
    SetOperation(this, "intersect all", other)

/** Combines two statements with SQL `EXCEPT`. */
public infix fun Statement.except(other: Statement): SetOperation =
    SetOperation(this, "except", other)

/** Combines two statements with SQL `EXCEPT ALL`. */
public infix fun Statement.exceptAll(other: Statement): SetOperation =
    SetOperation(this, "except all", other)
