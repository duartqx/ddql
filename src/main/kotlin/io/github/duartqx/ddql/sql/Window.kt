package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.Statement

/** Builds the contents of a SQL window specification. */
public class Window : Statement {
  private var partitionByClause: String? = null
  private var order: OrderBy? = null
  private var frame: FrameClause? = null

  /** Sets the PARTITION BY clause. */
  public fun partitionBy(vararg expressions: Any): Window = apply {
    require(expressions.isNotEmpty()) { "window partition by requires at least one expression" }

    partitionByClause = "partition by ${expressions.joinToString(", ") { Expr(it) }}"
  }

  /** Sets the ORDER BY clause. */
  public fun orderBy(builder: OrderBy.() -> Unit): Window = apply {
    order =
        OrderBy().apply(builder).also {
          require(it.orders.isNotEmpty()) {
            "window order by requires at least one ordering expression"
          }
        }
  }

  /** Sets a ROWS frame. */
  public fun rows(builder: Frame.() -> Unit): Window = applyFrame(FrameMode.ROWS, builder)

  /** Sets a RANGE frame. */
  public fun range(builder: Frame.() -> Unit): Window = applyFrame(FrameMode.RANGE, builder)

  /** Sets a GROUPS frame. */
  public fun groups(builder: Frame.() -> Unit): Window = applyFrame(FrameMode.GROUPS, builder)

  private fun applyFrame(mode: FrameMode, builder: Frame.() -> Unit): Window = apply {
    check(frame == null) { "window cannot combine frame clauses" }

    frame = Frame(mode).apply(builder).clause
  }

  override fun toStatementString(): String = buildList {
    frame?.let {
      check(it.mode != FrameMode.GROUPS || order != null) { "a groups frame requires order by" }
      check(it.mode != FrameMode.RANGE || it.offsets.isEmpty() || order?.orders?.size == 1) {
        "a range offset requires exactly one order by expression"
      }
    }

    partitionByClause?.let(::add)
    order?.let { add("order by $it") }
    frame?.let { add(it.toStatementString()) }
  }
      .joinToString(" ")

  override fun toString(): String = toStatementString()
}

internal enum class FrameMode {
  ROWS,
  RANGE,
  GROUPS,
}

internal class FrameClause(
    val mode: FrameMode,
    val offsets: List<FrameBound>,
    private val sql: String,
) : Statement {
  override fun toStatementString(): String = sql

  override fun toString(): String = toStatementString()
}

/** Declared from the first row of a partition to the last. */
internal enum class FramePosition {
  UNBOUNDED_PRECEDING,
  PRECEDING,
  CURRENT_ROW,
  FOLLOWING,
  UNBOUNDED_FOLLOWING,
}

/** Represents a boundary in a SQL window frame. */
public class FrameBound
internal constructor(private val sql: String, internal val position: FramePosition) : Statement {
  override fun toStatementString(): String = sql

  override fun toString(): String = toStatementString()
}

/** Creates an UNBOUNDED PRECEDING frame boundary. */
public fun unboundedPreceding(): FrameBound =
    FrameBound("unbounded preceding", FramePosition.UNBOUNDED_PRECEDING)

/** Creates an UNBOUNDED FOLLOWING frame boundary. */
public fun unboundedFollowing(): FrameBound =
    FrameBound("unbounded following", FramePosition.UNBOUNDED_FOLLOWING)

/** Creates a CURRENT ROW frame boundary. */
public fun currentRow(): FrameBound = FrameBound("current row", FramePosition.CURRENT_ROW)

/** Creates an offset PRECEDING frame boundary. */
public fun preceding(offset: Any): FrameBound =
    FrameBound("${Expr(offset)} preceding", FramePosition.PRECEDING)

/** Creates an offset FOLLOWING frame boundary. */
public fun following(offset: Any): FrameBound =
    FrameBound("${Expr(offset)} following", FramePosition.FOLLOWING)

/** Builds a ROWS, RANGE, or GROUPS frame clause. */
public class Frame internal constructor(private val mode: FrameMode) : Statement {
  private var start: FrameBound? = null
  private var end: FrameBound? = null

  /** Starts a bounded frame. */
  public infix fun between(bound: FrameBound): Frame = apply {
    check(start == null) { "frame already has a start bound" }

    start = bound
  }

  /** Ends a bounded frame. */
  public infix fun and(bound: FrameBound): Frame = apply {
    check(start != null) { "frame and requires between" }
    check(end == null) { "frame already has an end bound" }

    end = bound
  }

  /** Sets a frame with one boundary. */
  public fun bound(bound: FrameBound): Frame = apply {
    check(start == null && end == null) { "frame already has a bound" }

    start = bound
  }

  internal val clause: FrameClause
    get() {
      val start = requireNotNull(start) { "frame requires a start bound" }
      val last = end?.position ?: FramePosition.CURRENT_ROW
      check(start.position <= last) { "frame cannot start after its end" }
      check(start.position != FramePosition.UNBOUNDED_FOLLOWING) {
        "frame cannot start at unbounded following"
      }
      check(last != FramePosition.UNBOUNDED_PRECEDING) { "frame cannot end at unbounded preceding" }
      val bounds = end?.let { "between $start and $it" } ?: "$start"
      val offsets =
          listOfNotNull(start, end).filter {
            it.position == FramePosition.PRECEDING || it.position == FramePosition.FOLLOWING
          }

      return FrameClause(mode, offsets, "${mode.name.lowercase()} $bounds")
    }

  override fun toStatementString(): String = clause.toStatementString()

  override fun toString(): String = toStatementString()
}

/** Represents a named WINDOW clause in a SELECT statement. */
public class NamedWindow
internal constructor(private val name: String, private val window: Window) : Statement {
  internal val reference: String
    get() = Expr(name).toString()

  internal fun toDefinitionString(): String = "$reference as ($window)"

  override fun toStatementString(): String = "window ${toDefinitionString()}"

  override fun toString(): String = toStatementString()
}

/** Creates a window specification. */
public fun window(builder: Window.() -> Unit): Window = Window().apply(builder)

/** Creates a named WINDOW definition. */
public fun window(name: String, builder: Window.() -> Unit): NamedWindow {
  require(name.isNotBlank()) { "window requires a name" }

  return NamedWindow(name, Window().apply(builder))
}

/** Applies a SQL OVER clause to an expression. */
public object Over {
  private fun withSpecification(expression: Any, window: Window): Expr =
      Expr("${Expr(expression)} over (${window.toStatementString()})")

  private fun withName(expression: Any, window: NamedWindow): Expr =
      Expr("${Expr(expression)} over ${window.reference}")

  public infix fun String.over(builder: Window.() -> Unit): Expr =
      withSpecification(this, Window().apply(builder))

  public infix fun Expr.over(builder: Window.() -> Unit): Expr =
      withSpecification(this, Window().apply(builder))

  public infix fun String.over(specification: Window): Expr = withSpecification(this, specification)

  public infix fun Expr.over(specification: Window): Expr = withSpecification(this, specification)

  public infix fun String.over(window: NamedWindow): Expr = withName(this, window)

  public infix fun Expr.over(window: NamedWindow): Expr = withName(this, window)
}
