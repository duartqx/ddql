package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.Statement

public typealias CteStatement = Expr

public typealias CteStatements = List<CteStatement>

public open class Cte(private val ctes: CteStatements, private val primary: Statement) : Statement {
  protected open val prefix: String
    get() = "with"

  init {
    require(ctes.isNotEmpty()) { "no statements specified" }
  }

  /**
   * Converts CTE definitions into a SQL WITH clause.
   *
   * Each entry consists of a CTE alias and its corresponding statement.
   *
   * @return The formatted WITH clause.
   */
  override fun toStatementString(): String = buildList {
    add(prefix)
    add(ctes.joinToString(", ", transform = Expr::toStatementString))
    add(primary.toStatementString())
  }
      .joinToString(" ")

  override fun toString(): String = toStatementString()
}

public class RecursiveCte(cte: CteStatements, endStatement: Statement) : Cte(cte, endStatement) {
  override val prefix: String
    get() = "with recursive"
}

public fun with(vararg cte: CteStatement, endStatement: () -> Statement): Cte =
    Cte(cte.toList(), endStatement())

public fun withRecursive(
    vararg cte: CteStatement,
    endStatement: () -> Statement,
): RecursiveCte = RecursiveCte(cte.toList(), endStatement())
