package io.github.duartqx.ddql.e2e.fixtures

import io.github.duartqx.ddql.Statement
import io.github.duartqx.ddql.sql.Bound
import io.github.duartqx.ddql.zoo.ZooDatabase
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.TransactionTemplate

abstract class ZooTest {
  private val zoo = ZooDatabase

  protected fun rows(statement: Statement, params: Map<String, Any?>): List<List<Any?>> =
      zoo.jdbc.query(statement.toStatementString(), params) { row, _ ->
        List(row.metaData.columnCount) { row.getObject(it + 1) }
      }

  /** The last value wins when two values bind the same parameter. */
  protected fun rows(statement: Statement, vararg bounds: Bound): List<List<Any?>> =
      rows(statement, bounds.associate { it.param to it.value })

  protected fun column(statement: Statement, params: Map<String, Any?>): List<Any?> =
      rows(statement, params).map { it.single() }

  protected fun column(statement: Statement, vararg bounds: Bound): List<Any?> =
      rows(statement, *bounds).map { it.single() }

  /** Runs the block in a new transaction on its own connection, and rolls the transaction back. */
  protected fun rolledBack(block: () -> Unit) {
    TransactionTemplate(zoo.transactionManager)
        .apply { propagationBehavior = TransactionDefinition.PROPAGATION_REQUIRES_NEW }
        .executeWithoutResult {
          it.setRollbackOnly()
          block()
        }
  }
}
