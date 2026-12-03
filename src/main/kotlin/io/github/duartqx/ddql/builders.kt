package io.github.duartqx.ddql

import io.github.duartqx.ddql.interfaces.Statement
import io.github.duartqx.ddql.sql.Select
import io.github.duartqx.ddql.sql.dml.Delete
import io.github.duartqx.ddql.sql.dml.Insert
import io.github.duartqx.ddql.sql.dml.Update

public fun stmt(block: () -> Statement): String = block().toStatementString()

public fun select(vararg columns: Any, block: (Select.() -> Unit)? = null): Statement {
  return block?.let { Select(*columns).apply(it) } ?: Select(*columns)
}

public fun insert(block: Insert.() -> Unit): Statement = Insert().apply(block)

public fun update(target: Any, block: Update.() -> Unit): Statement = Update(target).apply(block)

public fun delete(target: Any, block: Delete.() -> Unit): Statement = Delete(target).apply(block)
