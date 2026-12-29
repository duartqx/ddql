package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.JoinStatement
import io.github.duartqx.ddql.OrderStatement
import io.github.duartqx.ddql.Statement

/**
 * Builds SQL SELECT statements using a fluent Kotlin DSL.
 *
 * A selected column is selected under its [Expr.label], so `c.id` renders `c.id as c_id`. An `as`
 * alias replaces the label.
 *
 * Supports common query clauses, including CTEs, joins, filtering, grouping, aggregation, and
 * ordering.
 */
public open class Select(vararg columns: Any) : Statement {
  init {
    require(columns.drop(1).none { Expr(it).startsWith("distinct ") }) { "distinct must be first" }
  }

  private var selection = columns.joinToString(", ") { Expr(it).toSelectString() }.ifEmpty { "*" }
  private var table: Expr? = null
  private var condition: Expr? = null
  private var groupByClause = ""
  private var havingClause = ""
  private var limitClause = ""
  private var offsetClause = ""
  private var fetch: FetchClause? = null
  private var lock: LockClause? = null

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
   * Replaces any previously defined WHERE clause. A `null` expression renders no WHERE clause.
   *
   * @param expr The filtering expression.
   * @return This query instance.
   */
  public fun where(expr: Any?): Select = apply {
    condition = expr?.let { Expr(it) }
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
    fetch = statement.clause
  }

  /**
   * Defines the row locking clause.
   *
   * @param statement The row lock definition.
   * @return This query instance.
   */
  public fun lock(statement: Lock): Select = apply {
    lock = statement.clause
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
   * @throws IllegalStateException if two clauses cannot be combined.
   */
  public override fun toStatementString(): String = toQuery().toStatementString()

  /** Renders every clause into a query that keeps no reference to this builder. */
  @JvmName("toQuery")
  internal fun toQuery(): Query {
    check(limitClause.isEmpty() || fetch == null) { "limit cannot combine with fetch" }
    if (fetch is FetchClause.WithTies) {
      check(orderBys.isNotEmpty()) { "fetch with ties requires order by" }
      check(lock !is LockClause.SkipLocked) { "with ties cannot combine with skip locked" }
    }
    if (lock != null) {
      check("$groupByClause$havingClause".isEmpty() && !selection.startsWith("distinct ")) {
        "row lock cannot combine with distinct, group by, or having"
      }
    }
    check(windows.distinctBy(NamedWindow::reference).size == windows.size) {
      "select cannot define two windows with the same name"
    }

    val source = buildList {
      add("select $selection")
      if (table != null) add("from $table")
      addAll(joins.map(JoinStatement::toJoinString))
    }
    val modifiers = buildList {
      add(groupByClause)
      add(havingClause)
      if (windows.isNotEmpty()) {
        add("window " + windows.joinToString(", ", transform = NamedWindow::toDefinitionString))
      }

      if (orderBys.isNotEmpty()) add(orderBys.toStatementString())
      add(limitClause)
      add(offsetClause)
      fetch?.let { add(it.toStatementString()) }
      lock?.let { add(it.toStatementString()) }
    }

    return Query(
        source.joinToString(" "),
        condition,
        modifiers.filter(String::isNotEmpty).joinToString("") { " $it" },
    )
  }

  public override fun toString(): String = toStatementString()
}

/**
 * Converts ordering definitions into a SQL ORDER BY clause.
 *
 * @return The formatted ORDER BY clause.
 */
@JvmName("orderByMutableListToStatementString")
internal fun MutableList<OrderStatement>.toStatementString(): String {
  val orders = map(OrderStatement::toOrderString)
  require(orders.none(String::isEmpty)) { "order by requires at least one ordering expression" }

  return orders.joinToString(", ", prefix = "order by ")
}

/**
 * Renders a FROM item.
 *
 * A query statement is wrapped in parentheses so it can carry an alias. A statement that is already
 * a FROM item renders as is.
 */
internal fun renderTarget(target: Any): String =
    when (target) {
      is Alias -> target.toTargetString()
      is Lateral,
      is Distinct,
      is Expr -> target.toStatementString()
      is Statement -> "(${target.toStatementString()})"
      else -> "${Expr(target)}"
    }

/** Represents a standalone SQL `TABLE` statement. */
public class Table(target: Any) : Statement {
  private val table = Expr(if (target is Alias) target.toTableString() else target)

  override fun toStatementString(): String = "table $table"

  override fun toString(): String = toStatementString()
}

/** Creates a standalone `TABLE` statement from a table name or expression. */
public fun table(target: Any): Table = Table(target)

/**
 * Represents a SQL LATERAL subquery used as a FROM source.
 *
 * @property target The lateral subquery or expression, optionally aliased.
 */
public class Lateral(public val target: Any) : Statement {

  /** Builds the LATERAL FROM item. */
  override fun toStatementString(): String = "lateral ${renderTarget(target)}"

  override fun toString(): String = toStatementString()
}

/**
 * Creates a LATERAL subquery for use in a FROM clause.
 *
 * Example:
 * ```kotlin
 * from(lateral(select("id") { from("orders") } `as` "o"))
 * ```
 *
 * @param target The lateral subquery or expression, optionally aliased.
 * @return A [Lateral] from item.
 */
public fun lateral(target: Any): Lateral = Lateral(target)

/**
 * Represents a SQL DISTINCT or DISTINCT ON selection.
 *
 * @param target The selected expression.
 */
public class Distinct(private val target: Any) : Statement {
  private var onExpressions: List<Any>? = null

  /** Adds a single DISTINCT ON expression. */
  public infix fun on(expression: Any): Distinct = apply {
    onExpressions = listOf(expression)
  }

  /**
   * Adds DISTINCT ON expressions.
   *
   * @param expressions The expressions that define distinct rows.
   * @return This selection.
   */
  public fun on(vararg expressions: Any): Distinct = apply {
    require(expressions.isNotEmpty()) { "distinct on requires at least one expression" }
    onExpressions = expressions.toList()
  }

  /** Returns the DISTINCT or DISTINCT ON expression. */
  override fun toStatementString(): String {
    val expressions = onExpressions
    return if (expressions == null) {
      "distinct ${Expr(target)}"
    } else {
      "distinct on (${expressions.joinToString(", ") { Expr(it) }}) ${Expr(target)}"
    }
  }

  override fun toString(): String = toStatementString()

  /**
   * Provides SQL DISTINCT FROM comparison operators.
   *
   * Unlike regular equality operators, these operators treat NULL as a comparable value, following
   * SQL's NULL-safe comparison semantics.
   */
  public companion object {
    private fun isDistinctFrom(target: Any, other: Any): Expr =
        Expr("${Expr(target)} is distinct from ${Expr(other)}")

    private fun isNotDistinctFrom(target: Any, other: Any): Expr =
        Expr("${Expr(target)} is not distinct from ${Expr(other)}")

    /**
     * Checks whether this expression is distinct from another expression.
     *
     * NULL is treated as a comparable value.
     *
     * @param left The value or expression to compare against.
     * @return A `IS DISTINCT FROM` expression.
     */
    public infix fun String.isDistinctFrom(left: Any): Expr = isDistinctFrom(this, left)

    /** Checks whether this expression is distinct from another expression. */
    public infix fun Expr.isDistinctFrom(left: Any): Expr = isDistinctFrom(this, left)

    /**
     * Checks whether this expression is not distinct from another expression.
     *
     * NULL is treated as a comparable value.
     *
     * @param left The value or expression to compare against.
     * @return A `IS NOT DISTINCT FROM` expression.
     */
    public infix fun String.isNotDistinctFrom(left: Any): Expr = isNotDistinctFrom(this, left)

    /** Checks whether this expression is not distinct from another expression. */
    public infix fun Expr.isNotDistinctFrom(left: Any): Expr = isNotDistinctFrom(this, left)

    /**
     * Checks whether this column is not distinct from the named parameter of the same name.
     *
     * NULL is treated as a comparable value.
     *
     * @return A `IS NOT DISTINCT FROM` expression.
     */
    public fun String.isNotDistinctFrom(): Expr = isNotDistinctFrom(this, namedParam(this))

    /** Checks whether this expression is not distinct from its named parameter of the same name. */
    public fun Expr.isNotDistinctFrom(): Expr = isNotDistinctFrom(this, namedParam(this))

    /** Creates an `IS DISTINCT FROM` comparison using a named parameter. */
    public fun isDistinctFrom(right: Any): Expr = isDistinctFrom(right, namedParam(right))

    /** Creates an `IS NOT DISTINCT FROM` comparison using a named parameter. */
    public fun isNotDistinctFrom(right: Any): Expr = isNotDistinctFrom(right, namedParam(right))
  }
}

/** Applies SQL DISTINCT to an expression. */
public fun distinct(expr: Any): Distinct = Distinct(expr)

/** A grouping expression for a SQL GROUP BY clause. */
public class GroupingExpression internal constructor(private val sql: String) : Statement {
  override fun toStatementString(): String = sql

  override fun toString(): String = toStatementString()
}

/** Creates a GROUPING SETS expression from one or more sets. */
public fun groupingSets(vararg sets: Collection<*>): GroupingExpression {
  require(sets.isNotEmpty()) { "grouping sets requires at least one set" }

  val renderedSets = sets.joinToString(", ") { set -> "(${set.joinToString(", ") { Expr(it) }})" }
  return GroupingExpression("grouping sets ($renderedSets)")
}

/** Creates a ROLLUP expression over the given columns or expressions. */
public fun rollup(vararg expressions: Any): GroupingExpression {
  require(expressions.isNotEmpty()) { "rollup requires at least one expression" }

  return GroupingExpression("rollup (${expressions.joinToString(", ") { Expr(it) }})")
}

/** Creates a CUBE expression over the given columns or expressions. */
public fun cube(vararg expressions: Any): GroupingExpression {
  require(expressions.isNotEmpty()) { "cube requires at least one expression" }

  return GroupingExpression("cube (${expressions.joinToString(", ") { Expr(it) }})")
}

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

  override fun toStatementString(): String = buildList {
    val branches = listOf(left, right).map(Statement::toStatementString)
    check(branches.none(rowLock::containsMatchIn)) { "a set operation branch cannot lock rows" }

    add(branches.joinToString(" $operator ") { "($it)" })
    if (orderBys.isNotEmpty()) add(orderBys.toStatementString())
    add(limitClause)
    add(offsetClause)
  }
      .filter(String::isNotEmpty)
      .joinToString(" ")

  override fun toString(): String = toStatementString()
}

private val rowLock = Regex(" for (update|no key update|share|key share)( nowait| skip locked)?$")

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

/**
 * Builds a SQL row locking clause.
 *
 * @property strength The lock strength, such as `update` or `share`.
 */
public class Lock internal constructor(private val strength: String) : Statement {
  internal var clause: LockClause = LockClause.Waiting("for $strength")
    private set

  /** Fails the statement when a requested row is already locked. */
  public fun nowait(): Lock = apply {
    check(clause is LockClause.Waiting) { "row lock cannot combine nowait and skip locked" }
    clause = LockClause.Nowait("for $strength nowait")
  }

  /** Skips rows that are already locked. */
  public fun skipLocked(): Lock = apply {
    check(clause is LockClause.Waiting) { "row lock cannot combine nowait and skip locked" }
    clause = LockClause.SkipLocked("for $strength skip locked")
  }

  /** Returns the row locking clause. */
  override fun toStatementString(): String = clause.toStatementString()

  override fun toString(): String = toStatementString()
}

internal sealed class LockClause(private val sql: String) : Statement {
  override fun toStatementString(): String = sql

  override fun toString(): String = toStatementString()

  class Waiting(sql: String) : LockClause(sql)

  class Nowait(sql: String) : LockClause(sql)

  class SkipLocked(sql: String) : LockClause(sql)
}

/** Creates a `FOR UPDATE` row lock. */
public fun forUpdate(): Lock = Lock("update")

/** Creates a `FOR NO KEY UPDATE` row lock. */
public fun forNoKeyUpdate(): Lock = Lock("no key update")

/** Creates a `FOR SHARE` row lock. */
public fun forShare(): Lock = Lock("share")

/** Creates a `FOR KEY SHARE` row lock. */
public fun forKeyShare(): Lock = Lock("key share")

/** Builds a SQL FETCH clause with FIRST or NEXT and its row limit. */
public class Fetch internal constructor(direction: String, count: Any) : Statement {
  private val rows = "fetch $direction ${Expr(count)} rows"
  private var tie: FetchClause? = null

  internal val clause: FetchClause
    get() = requireNotNull(tie) { "fetch requires only or with ties" }

  public fun only(): Fetch = apply {
    check(tie == null) { "fetch cannot combine only and with ties" }
    tie = FetchClause.Only("$rows only")
  }

  public fun withTies(): Fetch = apply {
    check(tie == null) { "fetch cannot combine only and with ties" }
    tie = FetchClause.WithTies("$rows with ties")
  }

  override fun toStatementString(): String = clause.toStatementString()

  override fun toString(): String = toStatementString()
}

internal sealed class FetchClause(private val sql: String) : Statement {
  override fun toStatementString(): String = sql

  override fun toString(): String = toStatementString()

  class Only(sql: String) : FetchClause(sql)

  class WithTies(sql: String) : FetchClause(sql)
}

/** Creates a FETCH FIRST clause for the given row count. */
public fun first(count: Any): Fetch = Fetch("first", count)

/** Creates a FETCH NEXT clause for the given row count. */
public fun next(count: Any): Fetch = Fetch("next", count)
