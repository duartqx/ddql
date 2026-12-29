package io.github.duartqx.ddql

import io.github.duartqx.ddql.sql.Delete
import io.github.duartqx.ddql.sql.Insert
import io.github.duartqx.ddql.sql.Select
import io.github.duartqx.ddql.sql.Update

public fun stmt(block: () -> Statement): String = block().toStatementString()

/**
 * Builds a finished query that never changes, so threads can share it.
 *
 * @throws IllegalStateException if two clauses of the block cannot be combined.
 */
public fun select(vararg columns: Any, block: (Select.() -> Unit)? = null): Statement =
    Select(*columns).apply { block?.invoke(this) }.toQuery()

public fun insert(block: Insert.() -> Unit): Statement = Insert().apply(block)

public fun update(target: Any, block: Update.() -> Unit): Statement = Update(target).apply(block)

public fun delete(target: Any, block: Delete.() -> Unit): Statement = Delete(target).apply(block)
