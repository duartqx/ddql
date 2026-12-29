package io.github.duartqx.ddql.e2e

import io.github.duartqx.ddql.delete
import io.github.duartqx.ddql.e2e.fixtures.ZooTest
import io.github.duartqx.ddql.jpa.alias
import io.github.duartqx.ddql.jpa.bind
import io.github.duartqx.ddql.jpa.bound
import io.github.duartqx.ddql.jpa.table
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.Dml
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.alias
import io.github.duartqx.ddql.sql.count
import io.github.duartqx.ddql.update
import io.github.duartqx.ddql.zoo.Enclosure
import io.github.duartqx.ddql.zoo.EnclosureState
import io.github.duartqx.ddql.zoo.Feeding
import io.github.duartqx.ddql.zoo.Keeper
import io.github.duartqx.ddql.zoo.KeeperId
import io.github.duartqx.ddql.zoo.Supply
import io.github.duartqx.ddql.zoo.Visit
import io.github.duartqx.ddql.zoo.VisitId
import kotlin.test.Test
import kotlin.test.assertEquals

class UpdateDeleteTest : ZooTest() {
  @Test
  fun `update without a condition writes every row`() {
    rolledBack {
      assertEquals(
          listOf<Any?>("CLOSED", "CLOSED", "CLOSED"),
          column(
              update(Enclosure::class) {
                set(Enclosure::state)
                returning(Enclosure::state)
              },
              Enclosure::state.bind(EnclosureState.CLOSED),
          ),
      )
    }
  }

  @Test
  fun `update from matches the rows of another table`() {
    val e = alias(Enclosure::class, "e")
    val v = alias(Visit::class, "v")
    val enclosures = alias(Enclosure::class.table)
    val visits = alias(Visit::class.table)

    listOf(
            update(e) {
              set(Enclosure::state)
              from(v)
              where((v[Visit::enclosure] eq e[Enclosure::id]) and eq(Visit::visitId))
              returning(e[Enclosure::enclosureId], e[Enclosure::state])
            },
            update(Enclosure::class) {
              set(Enclosure::state)
              from(Visit::class)
              where((visits[Visit::enclosure] eq enclosures[Enclosure::id]) and eq(Visit::visitId))
              returning(enclosures[Enclosure::enclosureId], enclosures[Enclosure::state])
            },
        )
        .forEach { statement ->
          rolledBack {
            assertEquals(
                listOf(listOf<Any?>("ENC-2", "CLOSED")),
                rows(
                    statement,
                    Enclosure::state.bind(EnclosureState.CLOSED),
                    Visit::visitId.bind(VisitId("V-2")),
                ),
            )
          }
        }
  }

  @Test
  fun `delete using matches the rows of another table`() {
    val f = alias(Feeding::class, "f")
    val k = alias(Keeper::class, "k")
    val feedings = alias(Feeding::class.table)
    val keepers = alias(Keeper::class.table)
    val keeperId = Keeper::keeperId.bound()

    listOf(
            delete(f) {
              using(k)
              where((f[Feeding::keeper] eq k[Keeper::id]) and (k[Keeper::keeperId] eq keeperId))
              returning(f[Feeding::feedingId])
            },
            delete(Feeding::class) {
              using(Keeper::class)
              where(
                  (feedings[Feeding::keeper] eq keepers[Keeper::id]) and
                      (keepers[Keeper::keeperId] eq keeperId)
              )
              returning(feedings[Feeding::feedingId])
            },
        )
        .forEach { statement ->
          rolledBack {
            assertEquals(
                listOf<Any?>("F-2"),
                column(statement, Keeper::keeperId.bind(KeeperId("K-2"))),
            )
          }
        }
  }

  @Test
  fun `delete without a condition removes every row`() {
    rolledBack {
      assertEquals(3, rows(delete(Supply::class) { returning(Supply::id) }).size)
      assertEquals(listOf<Any?>(0L), column(select(count()) { from(Supply::class) }))
    }
  }

  @Test
  fun `dml update and delete write a row`() {
    rolledBack {
      assertEquals(
          listOf<Any?>(9L),
          column(
              Dml()
                  .update(Supply::class)
                  .set(Supply::quantity)
                  .where(eq(Supply::name))
                  .returning(Supply::quantity),
              Supply::quantity.bind(9L),
              Supply::name.bind("hose"),
          ),
      )
      assertEquals(
          listOf<Any?>("hose"),
          column(
              Dml().delete(Supply::class).where(eq(Supply::name)).returning(Supply::name),
              Supply::name.bind("hose"),
          ),
      )
    }
  }
}
