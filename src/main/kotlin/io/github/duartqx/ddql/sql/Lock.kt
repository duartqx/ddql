package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.interfaces.Statement

/**
 * Builds a SQL row locking clause.
 *
 * @property strength The lock strength, such as `update` or `share`.
 */
public class Lock internal constructor(private val strength: String) : Statement {
  private var waitClause: String? = null

  /** Fails the statement when a requested row is already locked. */
  public fun nowait(): Lock = apply {
    check(waitClause == null) { "row lock cannot combine nowait and skip locked" }
    waitClause = "nowait"
  }

  /** Skips rows that are already locked. */
  public fun skipLocked(): Lock = apply {
    check(waitClause == null) { "row lock cannot combine nowait and skip locked" }
    waitClause = "skip locked"
  }

  /** Returns the row locking clause. */
  override fun toString(): String = buildString {
    append("for $strength")
    waitClause?.let { append(" $it") }
  }

  /** Returns the row locking clause as a statement. */
  override fun toStatementString(): String = toString()
}

/** Creates a `FOR UPDATE` row lock. */
public fun forUpdate(): Lock = Lock("update")

/** Creates a `FOR NO KEY UPDATE` row lock. */
public fun forNoKeyUpdate(): Lock = Lock("no key update")

/** Creates a `FOR SHARE` row lock. */
public fun forShare(): Lock = Lock("share")

/** Creates a `FOR KEY SHARE` row lock. */
public fun forKeyShare(): Lock = Lock("key share")
