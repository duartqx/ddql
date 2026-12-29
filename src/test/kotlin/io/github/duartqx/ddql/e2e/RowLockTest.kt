package io.github.duartqx.ddql.e2e

import io.github.duartqx.ddql.e2e.fixtures.ZooTest
import io.github.duartqx.ddql.jpa.eq
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.Lock
import io.github.duartqx.ddql.sql.forKeyShare
import io.github.duartqx.ddql.sql.forNoKeyUpdate
import io.github.duartqx.ddql.sql.forShare
import io.github.duartqx.ddql.sql.forUpdate
import io.github.duartqx.ddql.zoo.Enclosure
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.postgresql.util.PSQLException
import org.springframework.dao.DataAccessException

private const val LOCK_NOT_AVAILABLE = "55P03"

class RowLockTest : ZooTest() {
  private val strengths = listOf(::forUpdate, ::forNoKeyUpdate, ::forShare, ::forKeyShare)

  private fun lockFirstEnclosure(lock: Lock) =
      column(
          select(Enclosure::id) {
            from(Enclosure::class)
            where(Enclosure::id eq 1)
            lock(lock)
          }
      )

  private fun lockEveryEnclosure(lock: Lock) =
      column(
          select(Enclosure::id) {
            from(Enclosure::class)
            orderBy { asc(Enclosure::id) }
            lock(lock)
          }
      )

  @Test
  fun `each strength locks a free row`() {
    strengths.forEach { strength ->
      rolledBack {
        assertEquals(listOf<Any?>(1L), lockFirstEnclosure(strength()))
        assertEquals(listOf<Any?>(1L), lockFirstEnclosure(strength().nowait()))
        assertEquals(listOf<Any?>(1L), lockFirstEnclosure(strength().skipLocked()))
      }
    }
  }

  @Test
  fun `nowait fails while another transaction holds the row`() {
    rolledBack {
      lockFirstEnclosure(forUpdate())

      strengths.forEach { strength ->
        val failure =
            assertFailsWith<DataAccessException> {
              rolledBack { lockFirstEnclosure(strength().nowait()) }
            }

        assertEquals(LOCK_NOT_AVAILABLE, (failure.rootCause as PSQLException).sqlState)
      }
    }
  }

  @Test
  fun `skip locked skips the row that another transaction holds`() {
    rolledBack {
      lockFirstEnclosure(forUpdate())

      strengths.forEach { strength ->
        rolledBack {
          assertEquals(listOf<Any?>(2L, 3L), lockEveryEnclosure(strength().skipLocked()))
        }
      }
    }
  }
}
