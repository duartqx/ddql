package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.expr.Expr
import io.github.duartqx.ddql.interfaces.JoinStatement
import io.github.duartqx.ddql.interfaces.OrderStatement
import io.github.duartqx.ddql.interfaces.Statement

/**
 * Builds SQL SELECT statements using a fluent Kotlin DSL.
 *
 * Supports common query clauses, including CTEs, joins, filtering, grouping, aggregation, and
 * ordering.
 */
public open class Select(vararg columns: Any) : Statement {
  private var selection = columns.joinToString(", ", transform = { Expr(it) }).ifEmpty { "*" }
  private var table: Expr? = null
  private var whereClause = ""
  private var groupByClause = ""
  private var havingClause = ""
  private var limitClause = ""
  private var offsetClause = ""
  private var fetchClause = ""
  private var lockClause = ""

  private val joins = mutableListOf<JoinStatement>()
  private val orderBys = mutableListOf<OrderStatement>()
  private val windows = mutableListOf<NamedWindow>()

  /**
   * Defines the source table or expression for the query.
   *
   * @param source The table name, subquery, or supported SQL expression.
   * @return This query instance.
   */
  public fun from(source: Any): Select = apply {
    table = Expr(renderTarget(source))
  }

  /**
   * Adds a JOIN clause to the query.
   *
   * @param statement The join definition.
   * @return This query instance.
   */
  public fun join(statement: JoinStatement): Select = apply {
    joins.add(statement)
  }

  /**
   * Defines the WHERE clause used to filter rows.
   *
   * Replaces any previously defined WHERE clause.
   *
   * @param expr The filtering expression.
   * @return This query instance.
   */
  public fun where(expr: Any): Select = apply {
    whereClause = "where ${Expr(expr)}"
  }

  /**
   * Defines the GROUP BY clause.
   *
   * @param expr The column or expression used to group rows.
   * @return This query instance.
   */
  public fun groupBy(expr: Any): Select = apply {
    groupByClause = "group by ${Expr(expr)}"
  }

  /**
   * Defines the GROUP BY clause with multiple expressions.
   *
   * @param expressions The columns, expressions, or grouping definitions used to group rows.
   * @return This query instance.
   */
  public fun groupBy(vararg expressions: Any): Select = apply {
    require(expressions.isNotEmpty()) { "group by requires at least one expression" }

    groupByClause = "group by ${expressions.joinToString(", ") { Expr(it) }}"
  }

  /**
   * Defines the HAVING clause used to filter grouped results.
   *
   * @param expr The filtering expression.
   * @return This query instance.
   */
  public fun having(expr: Any): Select = apply {
    havingClause = "having ${Expr(expr)}"
  }

  /**
   * Adds an ORDER BY clause to the query.
   *
   * Each invocation creates a separate ordering definition.
   *
   * @param builder The builder used to configure the ordering.
   * @return This query instance.
   */
  public fun orderBy(builder: OrderBy.() -> Unit): Select = apply {
    orderBys.add(OrderBy().apply(builder))
  }

  /**
   * Limits the number of rows returned by the query.
   *
   * @param count The maximum row count.
   * @return This query instance.
   */
  public fun limit(count: Any): Select = apply {
    limitClause = "limit ${Expr(count)}"
  }

  /**
   * Skips the given number of rows before returning results.
   *
   * @param count The number of rows to skip.
   * @return This query instance.
   */
  public fun offset(count: Any): Select = apply {
    offsetClause = "offset ${Expr(count)}"
  }

  /**
   * Defines the FETCH clause used to limit rows with ties.
   *
   * @param statement The fetch definition.
   * @return This query instance.
   */
  public fun fetch(statement: Fetch): Select = apply {
    fetchClause = statement.toStatementString()
  }

  /**
   * Defines the row locking clause.
   *
   * @param statement The row lock definition.
   * @return This query instance.
   */
  public fun lock(statement: Lock): Select = apply {
    lockClause = statement.toStatementString()
  }

  /** Adds a named WINDOW clause to the query. */
  public fun window(name: String, builder: Window.() -> Unit): Select = apply {
    require(name.isNotBlank()) { "window requires a name" }

    windows.add(NamedWindow(name, Window().apply(builder)))
  }

  /** Adds a named WINDOW definition to the query. */
  public fun window(statement: NamedWindow): Select = apply {
    windows.add(statement)
  }

  /**
   * Builds and returns the complete SQL query.
   *
   * Clauses are assembled in SQL order, omitting those that have not been defined.
   *
   * @return The generated SQL query.
   */
  public override fun toString(): String = buildList {
    add("select $selection")
    if (table != null) add("from $table")
    addAll(joins.map(JoinStatement::toJoinString))
    add(whereClause)
    add(groupByClause)
    add(havingClause)
    if (windows.isNotEmpty()) {
      add("window " + windows.joinToString(", ", transform = NamedWindow::toDefinitionString))
    }

    if (orderBys.isNotEmpty()) add(orderBys.toStatementString())
    add(limitClause)
    add(offsetClause)
    add(fetchClause)
    add(lockClause)
  }
      .filter(String::isNotEmpty)
      .joinToString(" ")

  /**
   * Returns the generated SQL query as a statement.
   *
   * @return The complete SQL query.
   */
  public override fun toStatementString(): String = toString()
}

/**
 * Converts ordering definitions into a SQL ORDER BY clause.
 *
 * @return The formatted ORDER BY clause.
 */
@JvmName("orderByMutableListToStatementString")
internal fun MutableList<OrderStatement>.toStatementString(): String =
    joinToString(", ", prefix = "order by ", transform = OrderStatement::toOrderString)
