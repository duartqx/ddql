package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.DdqlConfig
import io.github.duartqx.ddql.Statement

public class Dml {
  public fun insert(): Insert = Insert()

  public fun update(target: Any): Update = Update(target)

  public fun delete(target: Any): Delete = Delete(target)
}

public class Insert : Statement {
  private var table: Expr? = null
  private var columns = listOf<Any>()
  private var source: InsertSource = InsertSource.ColumnParameters
  private var onConflict: OnConflict? = null
  private var overriding: String? = null
  private val returns: MutableList<Expr> = mutableListOf()

  public fun into(dest: Any): Insert = apply {
    table = Expr(renderTarget(dest))
  }

  public fun columns(vararg cols: Any): Insert = apply {
    columns = cols.toList()
  }

  public fun values(vararg args: Any): Insert = apply {
    when (val current = source) {
      is InsertSource.Rows -> current.values.add(*args)
      InsertSource.ColumnParameters -> source = InsertSource.Rows(Values().add(*args))
      InsertSource.DefaultValues,
      is InsertSource.Query -> error(ONE_SOURCE)
    }
  }

  public fun defaultValues(): Insert = apply {
    check(source !is InsertSource.Rows && source !is InsertSource.Query) { ONE_SOURCE }
    source = InsertSource.DefaultValues
  }

  public fun overridingSystemValue(): Insert = apply {
    overriding = "overriding system value"
  }

  public fun overridingUserValue(): Insert = apply {
    overriding = "overriding user value"
  }

  public fun from(block: () -> Statement): Insert = apply {
    check(source !is InsertSource.Rows && source != InsertSource.DefaultValues) { ONE_SOURCE }
    source = InsertSource.Query(block())
  }

  public fun onConflict(block: OnConflict.() -> Unit): Insert = apply {
    onConflict = OnConflict().apply(block)
  }

  public fun onConflict(vararg columns: Any, block: OnConflict.() -> Unit): Insert = apply {
    onConflict = OnConflict(*columns).apply(block)
  }

  public fun returning(vararg columns: Any): Insert = apply {
    returns.addAll(columns.map { Expr(it) })
  }

  override fun toStatementString(): String {
    check(table?.isNotEmpty() == true) { "You need to provide into what the insert will go" }
    if (source == InsertSource.DefaultValues) {
      check(columns.isEmpty() && overriding == null) {
        "Default values cannot be combined with columns or an overriding clause"
      }
    } else {
      check(columns.isNotEmpty()) { "You need to provide at least one column" }
    }
    check(onConflict?.action !is Do.Select || returns.isNotEmpty()) {
      "On conflict do select requires returning"
    }

    return buildList {
          add("insert into $table")
          if (columns.isNotEmpty()) {
            add(columns.joinToString(", ", prefix = "(", postfix = ")") { Expr(it) })
          }
          overriding?.let { add(it) }
          add(
              when (val source = source) {
                InsertSource.ColumnParameters ->
                    Values().add(*columns.map { ":${Expr(it)}" }.toTypedArray()).toStatementString()
                InsertSource.DefaultValues -> "default values"
                is InsertSource.Rows -> source.values.toStatementString()
                is InsertSource.Query -> source.statement.toStatementString()
              }
          )
          onConflict?.let { add(it.toStatementString()) }
          if (returns.isNotEmpty()) add(returns.joinToString(", ", prefix = "returning "))
        }
        .joinToString(" ")
  }

  override fun toString(): String = toStatementString()
}

private const val ONE_SOURCE =
    "You need to provide values, default values, or a source statement, not more than one"

/** The rows an insert writes. */
private sealed interface InsertSource {
  /** One row that holds the named parameter of each column. */
  object ColumnParameters : InsertSource

  object DefaultValues : InsertSource

  class Rows(val values: Values) : InsertSource

  class Query(val statement: Statement) : InsertSource
}

public class Update(target: Any) : Statement {
  private val table = Expr(renderTarget(target))
  private val sets = mutableListOf<Pair<Expr, Expr>>()
  private var from = mutableListOf<Expr>()
  private var where: Expr? = null
  private val returns: MutableList<Expr> = mutableListOf()

  public fun set(column: Any, value: Any): Update = apply {
    sets.add(Expr(column) to Expr(value))
  }

  /** Sets the column to its own named parameter. */
  public fun set(column: Any): Update = set(column, ":${Expr(column)}")

  public fun from(vararg sources: Any): Update = apply {
    from.addAll(sources.map { Expr(renderTarget(it)) })
  }

  public fun where(expr: Any): Update = apply {
    where = Expr(expr)
  }

  public fun returning(vararg columns: Any): Update = apply {
    returns.addAll(columns.map { Expr(it) })
  }

  override fun toStatementString(): String {
    check(table.isNotEmpty()) { "You need to provide what table the update will target" }
    check(sets.isNotEmpty()) { "You need to provide at least one set" }

    return buildList {
          add("update $table")
          add(sets.joinToString(", ", prefix = "set ") { "${it.first} = ${it.second}" })
          if (from.isNotEmpty()) add(from.joinToString(", ", prefix = "from "))
          if (where != null) add("where $where")
          if (returns.isNotEmpty()) add(returns.joinToString(", ", prefix = "returning "))
        }
        .joinToString(" ")
  }

  override fun toString(): String = toStatementString()
}

public class Delete(target: Any) : Statement {
  private val table = Expr(renderTarget(target))
  private val using = mutableListOf<Expr>()
  private var where: Expr? = null
  private val returns: MutableList<Expr> = mutableListOf()

  public fun using(vararg sources: Any): Delete = apply {
    using.addAll(sources.map { Expr(renderTarget(it)) })
  }

  public fun where(expr: Any): Delete = apply {
    where = Expr(expr)
  }

  public fun returning(vararg columns: Any): Delete = apply {
    returns.addAll(columns.map { Expr(it) })
  }

  override fun toStatementString(): String {
    check(table.isNotEmpty()) { "You need to provide what table the delete will target" }

    return buildList {
          add("delete from $table")
          if (using.isNotEmpty()) add(using.joinToString(", ", prefix = "using "))
          if (where != null) add("where $where")
          if (returns.isNotEmpty()) add(returns.joinToString(", ", prefix = "returning "))
        }
        .joinToString(" ")
  }

  override fun toString(): String = toStatementString()
}

public class Values : Statement {

  private val rows = mutableListOf<List<Expr>>()

  public fun add(vararg values: Any): Values = apply {
    rows.add(values.map(::value))
  }

  private fun value(source: Any): Expr {
    val parameter = DdqlConfig.strategy.resolveParameter(source)

    return if (parameter == null) Expr(source) else Expr(parameter)
  }

  override fun toStatementString(): String {
    require(rows.isNotEmpty() && rows.none { it.isEmpty() }) { "Values must not be empty" }
    require(rows.all { it.size == rows.first().size }) { "Values rows must have the same length" }
    val formatted =
        rows.joinToString(separator = ", ") {
          it.joinToString(separator = ", ", prefix = "(", postfix = ")")
        }
    return "values $formatted"
  }

  override fun toString(): String = toStatementString()
}

/** Creates a standalone `VALUES` statement with a single row. */
public fun values(vararg values: Any): Values = Values().add(*values)

public class OnConflict(vararg columns: Any) : Statement {
  internal val columns = columns.toList()
  internal var action: Do? = null
  private var constraint: Expr? = null
  private var where: Expr? = null

  public fun onConstraint(name: Any) {
    constraint = Expr(name)
  }

  public fun where(expr: Any) {
    where = Expr(expr)
  }

  public fun doNothing() {
    action = Do.Nothing()
  }

  public fun doUpdate(block: Do.Update.() -> Unit) {
    action = Do.Update().apply(block)
  }

  public fun doSelect(block: Do.Select.() -> Unit = {}) {
    action = Do.Select().apply(block)
  }

  override fun toStatementString(): String {
    val action = checkNotNull(action) { "You need to provide values or a update" }
    check(constraint == null || columns.isEmpty()) {
      "On conflict cannot combine a constraint with columns"
    }
    check(where == null || (columns.isNotEmpty() && constraint == null)) {
      "On conflict where requires conflict target columns"
    }
    check(action is Do.Nothing || constraint != null || columns.isNotEmpty()) {
      "On conflict do update and do select require conflict columns or a constraint"
    }

    return buildList {
          add("on conflict")
          if (constraint != null) {
            add("on constraint $constraint")
          } else if (columns.isNotEmpty()) {
            add(columns.joinToString(", ", prefix = "(", postfix = ")") { Expr(it) })
            if (where != null) add("where $where")
          }
          add(action.toStatementString())
        }
        .joinToString(" ")
  }

  override fun toString(): String = toStatementString()
}

public sealed class Do : Statement {
  override fun toString(): String = toStatementString()

  public class Nothing : Do() {
    override fun toStatementString(): String = "do nothing"
  }

  public class Update : Do() {
    private val sets = mutableListOf<Pair<Expr, Expr>>()
    private var where: Expr? = null

    public fun set(column: Any, value: Any) {
      sets.add(Expr(column) to Expr(value))
    }

    public fun excluded(column: Any): String = "excluded.${Expr(column)}"

    public fun where(expr: Any) {
      where = Expr(expr)
    }

    override fun toStatementString(): String {
      check(sets.isNotEmpty()) { "You need to provide what must be set" }
      val sets = sets.joinToString(", ") { "${it.first} = ${it.second}" }
      return buildList {
            add("do update set $sets")
            if (where != null) add("where $where")
          }
          .joinToString(" ")
    }
  }

  public class Select : Do() {
    private var lock: String? = null
    private var where: Expr? = null

    public fun forUpdate() {
      lock = "update"
    }

    public fun forNoKeyUpdate() {
      lock = "no key update"
    }

    public fun forShare() {
      lock = "share"
    }

    public fun forKeyShare() {
      lock = "key share"
    }

    public fun where(expr: Any) {
      where = Expr(expr)
    }

    override fun toStatementString(): String = buildList {
      add("do select")
      if (lock != null) add("for $lock")
      if (where != null) add("where $where")
    }
        .joinToString(" ")
  }
}
