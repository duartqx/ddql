package io.github.duartqx.ddql.e2e

import io.github.duartqx.ddql.Statement
import io.github.duartqx.ddql.delete
import io.github.duartqx.ddql.e2e.fixtures.ZooTest
import io.github.duartqx.ddql.insert
import io.github.duartqx.ddql.jpa.alias
import io.github.duartqx.ddql.jpa.bind
import io.github.duartqx.ddql.jpa.eq
import io.github.duartqx.ddql.jpa.gt
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.As.`as`
import io.github.duartqx.ddql.sql.Bound
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.Lt.lt
import io.github.duartqx.ddql.sql.alias
import io.github.duartqx.ddql.sql.inner
import io.github.duartqx.ddql.sql.table
import io.github.duartqx.ddql.sql.union
import io.github.duartqx.ddql.sql.unionAll
import io.github.duartqx.ddql.sql.values
import io.github.duartqx.ddql.sql.with
import io.github.duartqx.ddql.sql.withRecursive
import io.github.duartqx.ddql.update
import io.github.duartqx.ddql.zoo.Enclosure
import io.github.duartqx.ddql.zoo.EnclosureState
import io.github.duartqx.ddql.zoo.Keeper
import io.github.duartqx.ddql.zoo.KeeperId
import io.github.duartqx.ddql.zoo.Permit
import io.github.duartqx.ddql.zoo.PermitId
import io.github.duartqx.ddql.zoo.Supply
import io.github.duartqx.ddql.zoo.Visit
import kotlin.test.Test
import kotlin.test.assertEquals

class CteTest : ZooTest() {
  private fun cteRows(body: Statement, vararg bounds: Bound): List<List<Any?>> {
    val t = alias("t")

    return rows(with(t `as` body) { select { from(t) } }, *bounds)
  }

  @Test
  fun `with reads one cte`() {
    assertEquals(
        listOf(listOf<Any?>("V-6")),
        cteRows(
            select(Visit::visitId) {
              from(Visit::class)
              where(Visit::amount gt 500)
            }
        ),
    )
  }

  @Test
  fun `with joins several ctes`() {
    val closed = alias("closed")
    val stays = alias("stays")

    assertEquals(
        listOf(listOf<Any?>("V-4", "ENC-3")),
        rows(
            with(
                closed `as`
                    select(Enclosure::id, Enclosure::enclosureId) {
                      from(Enclosure::class)
                      where(eq(Enclosure::state))
                    },
                stays `as` select(Visit::visitId, Visit::enclosure) { from(Visit::class) },
            ) {
              select(stays[Visit::visitId], closed[Enclosure::enclosureId]) {
                from(stays)
                join(inner(closed) on (closed[Enclosure::id] eq stays[Visit::enclosure]))
              }
            },
            Enclosure::state.bind(EnclosureState.CLOSED),
        ),
    )
  }

  @Test
  fun `cte body is a values or a table statement`() {
    assertEquals(listOf(listOf<Any?>(1, 2)), cteRows(values(1, 2)))
    assertEquals(
        setOf(listOf<Any?>(1L, 7L, "K-1"), listOf<Any?>(2L, 8L, "K-2")),
        cteRows(table(Keeper::class)).toSet(),
    )
  }

  @Test
  fun `cte body is a write`() {
    rolledBack {
      assertEquals(
          listOf(listOf<Any?>("K-9")),
          cteRows(
              insert {
                into(Keeper::class)
                columns(Keeper::badgeNumber, Keeper::keeperId)
                returning(Keeper::keeperId)
              },
              Keeper::badgeNumber.bind(9L),
              Keeper::keeperId.bind(KeeperId("K-9")),
          ),
      )
      assertEquals(
          listOf(listOf<Any?>("ENC-1", "CLOSED")),
          cteRows(
              update(Enclosure::class) {
                set(Enclosure::state)
                where(Enclosure::id eq 1)
                returning(Enclosure::enclosureId, Enclosure::state)
              },
              Enclosure::state.bind(EnclosureState.CLOSED),
          ),
      )
      assertEquals(
          listOf(listOf<Any?>("broom")),
          cteRows(
              delete(Supply::class) {
                where(eq(Supply::name))
                returning(Supply::name)
              },
              Supply::name.bind("broom"),
          ),
      )
    }
  }

  @Test
  fun `recursive cte walks a permit through its previous permits`() {
    val chain = alias("chain")
    val p = alias(Permit::class, "p")

    assertEquals(
        listOf(listOf<Any?>("P-0", null), listOf<Any?>("P-1", 1L)),
        rows(
            withRecursive(
                chain `as`
                    (select(Permit::permitId, Permit::previous) {
                      from(Permit::class)
                      where(eq(Permit::permitId))
                    } unionAll
                        select(p[Permit::permitId], p[Permit::previous]) {
                          from(p)
                          join(inner(chain) on (chain[Permit::previous] eq p[Permit::id]))
                        })
            ) {
              select(Permit::permitId, Permit::previous) {
                from(chain)
                orderBy { asc(Permit::permitId) }
              }
            },
            Permit::permitId.bind(PermitId("P-1")),
        ),
    )
  }

  @Test
  fun `recursive cte takes its column names from the list or from the first branch`() {
    val step =
        select("n + 1") {
          from("t")
          where("n" lt 3)
        }

    listOf("t(n)" `as` (select(1) union step), "t" `as` (select(1 `as` "n") unionAll step))
        .forEach { counter ->
          assertEquals(
              listOf<Any?>(1, 2, 3),
              column(
                  withRecursive(counter) {
                    select("n") {
                      from("t")
                      orderBy { asc("n") }
                    }
                  }
              ),
          )
        }
  }
}
