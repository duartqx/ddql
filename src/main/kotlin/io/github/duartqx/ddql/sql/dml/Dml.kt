package io.github.duartqx.ddql.sql.dml

import io.github.duartqx.ddql.expr.Expr
import io.github.duartqx.ddql.interfaces.Statement

public class Dml {
  public fun insert(): Insert = Insert()

  public fun update(target: Any): Update = Update(target)
}

public class Insert : Statement {
  private var table: Expr? = null
  private var columns = listOf<Any>()
  private val values = Values()
  private var from: Statement? = null
  private var onConflict: OnConflict? = null
  private val returns: MutableList<Expr> = mutableListOf()

  public fun into(dest: Any): Insert = apply {
    table = Expr(dest)
  }

  public fun columns(vararg cols: Any): Insert = apply {
    columns = cols.toList()
  }

  public fun values(vararg args: Any): Insert = apply {
    values.add(*args)
  }

  public fun from(block: () -> Statement): Insert = apply {
    from = block()
  }

  public fun onConflict(block: OnConflict.() -> Unit): Insert = apply {
    onConflict = OnConflict().apply(block)
  }

  public fun returning(vararg columns: Any): Insert = apply {
    returns.addAll(columns.map { Expr(it) })
  }

  override fun toStatementString(): String {
    check(table != null) { "You need to provide into what the insert will go" }
    check(columns.isNotEmpty()) { "You need to provide at least one column" }
    check(from != null || values.rows.isNotEmpty()) {
      "You need to provide at least values or a source statement"
    }

    return buildList {
          add("insert into $table")
          add(columns.joinToString(", ", prefix = "(", postfix = ")") { Expr(it) })
          add(from?.toStatementString() ?: values.toStatementString())
          if (onConflict != null) add(onConflict)
          if (returns.isNotEmpty()) add(returns.joinToString(", ", prefix = "returning "))
        }
        .joinToString(" ")
  }
}

public class Update(target: Any) : Statement {
  private val table = Expr(target)
  private val sets = mutableListOf<Pair<Expr, Expr>>()
  private var from: Expr? = null
  private var where: Expr? = null
  private val returns: MutableList<Expr> = mutableListOf()

  public fun set(column: Any, value: Any): Update = apply {
    sets.add(Expr(column) to Expr(value))
  }

  public fun from(source: Any): Update = apply {
    from = Expr(source)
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
          if (from != null) add("from $from")
          if (where != null) add("where $where")
          if (returns.isNotEmpty()) add(returns.joinToString(", ", prefix = "returning "))
        }
        .joinToString(" ")
  }
}

public class Values : Statement {

  internal val rows = mutableListOf<List<Expr>>()

  public fun add(vararg values: Any): Values = apply {
    rows.add(values.map { Expr(it) })
  }

  override fun toStatementString(): String {
    require(rows.isNotEmpty()) { "Values must not be empty" }
    val formatted =
        rows.joinToString(separator = ", ") {
          it.joinToString(separator = ", ", prefix = "(", postfix = ")")
        }
    return "values $formatted"
  }
}

public class OnConflict(vararg columns: Any) {
  internal val columns = columns.toList()
  internal var action: Do? = null

  public fun doNothing() {
    action = Do.Nothing()
  }

  public fun doUpdate(block: Do.Update.() -> Unit) {
    action = Do.Update().apply(block)
  }

  override fun toString(): String {
    checkNotNull(action) { "You need to provide values or a update" }

    return buildList {
          add("on conflict")
          if (columns.isNotEmpty()) {
            add(columns.joinToString(", ", prefix = "(", postfix = ")") { Expr(it) })
          }
          add(action)
        }
        .joinToString(" ")
  }
}

public sealed class Do {
  public class Nothing : Do() {
    override fun toString(): String = "do nothing"
  }

  public class Update : Do() {
    private val sets = mutableListOf<Pair<Expr, Expr>>()

    public fun set(column: Any, value: Any) {
      sets.add(Expr(column) to Expr(value))
    }

    public fun excluded(column: Any): String = "excluded.${Expr(column)}"

    override fun toString(): String {
      check(sets.isNotEmpty()) { "You need to provide what must be set" }
      val sets = sets.joinToString(", ") { "${it.first} = ${it.second}" }
      return "do update set $sets"
    }
  }
}
