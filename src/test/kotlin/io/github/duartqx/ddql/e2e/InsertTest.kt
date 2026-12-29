package io.github.duartqx.ddql.e2e

import io.github.duartqx.ddql.e2e.fixtures.ZooTest
import io.github.duartqx.ddql.insert
import io.github.duartqx.ddql.jpa.alias
import io.github.duartqx.ddql.jpa.bind
import io.github.duartqx.ddql.jpa.bound
import io.github.duartqx.ddql.jpa.isNotNull
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.Distinct.Companion.isDistinctFrom
import io.github.duartqx.ddql.sql.Dml
import io.github.duartqx.ddql.sql.Do
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.OnConflict
import io.github.duartqx.ddql.zoo.Animal
import io.github.duartqx.ddql.zoo.Delivery
import io.github.duartqx.ddql.zoo.DeliveryId
import io.github.duartqx.ddql.zoo.Keeper
import io.github.duartqx.ddql.zoo.KeeperId
import io.github.duartqx.ddql.zoo.Permit
import io.github.duartqx.ddql.zoo.PermitId
import io.github.duartqx.ddql.zoo.PermitType
import io.github.duartqx.ddql.zoo.Turnstile
import java.sql.Timestamp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class InsertTest : ZooTest() {
  private val k = alias(Keeper::class, "k")
  private val now = Timestamp.valueOf("2024-02-01 10:00:00")

  /** Conflicts with the keeper `K-1`, whose badge number is 7. */
  private fun insertKeeper(conflict: OnConflict.() -> Unit) =
      rows(
          insert {
            into(k)
            columns(Keeper::badgeNumber, Keeper::keeperId)
            onConflict(Keeper::keeperId, block = conflict)
            returning(k[Keeper::id], k[Keeper::badgeNumber])
          },
          Keeper::badgeNumber.bind(9L),
          Keeper::keeperId.bind(KeeperId("K-1")),
      )

  private fun insertDelivery(sourceDeliveryId: String, conflict: OnConflict.() -> Unit) =
      rows(
          insert {
            into(Delivery::class)
            columns(
                Delivery::deliveryId,
                Delivery::keeper,
                Delivery::source,
                Delivery::sourceDeliveryId,
                Delivery::deliveredAt,
                Delivery::createdAt,
            )
            onConflict {
              onConstraint("deliveries_source_key")
              conflict()
            }
            returning(Delivery::deliveryId, Delivery::deliveredAt)
          },
          Delivery::deliveryId.bind(DeliveryId("D-9")),
          Delivery::keeper.bind(1L),
          Delivery::source.bind("farm"),
          Delivery::sourceDeliveryId.bind(sourceDeliveryId),
          Delivery::deliveredAt.bind(now),
          Delivery::createdAt.bind(now),
      )

  /** Conflicts with the permit `P-1`, which has the same visit. */
  private fun insertPermit(conflict: OnConflict.() -> Unit) =
      rows(
          insert {
            into(Permit::class)
            columns(
                Permit::permitId,
                Permit::versionType,
                Permit::permitType,
                Permit::keeper,
                Permit::enclosure,
                Permit::visit,
                Permit::fee,
                Permit::barcode,
                Permit::createdAt,
            )
            onConflict(Permit::visit) {
              where(Permit::visit.isNotNull())
              conflict()
            }
            returning(Permit::permitId, Permit::fee)
          },
          Permit::permitId.bind(PermitId("P-9")),
          Permit::versionType.bind("ORIGINAL"),
          Permit::permitType.bind(PermitType.CLEANING),
          Permit::keeper.bind(1L),
          Permit::enclosure.bind(1L),
          Permit::visit.bind(3L),
          Permit::fee.bind(99L),
          Permit::barcode.bind("BC-9"),
          Permit::createdAt.bind(now),
      )

  @Test
  fun `insert writes the named parameter of each column`() {
    rolledBack {
      assertEquals(
          listOf(listOf<Any?>(9L, "K-3")),
          rows(
              insert {
                into(Keeper::class)
                columns(Keeper::badgeNumber, Keeper::keeperId)
                returning(Keeper::badgeNumber, Keeper::keeperId)
              },
              Keeper::badgeNumber.bind(9L),
              Keeper::keeperId.bind(KeeperId("K-3")),
          ),
      )
    }
  }

  @Test
  fun `insert writes several rows`() {
    rolledBack {
      assertEquals(
          listOf<Any?>(5L, 6L),
          column(
              insert {
                into(Turnstile::class)
                columns(Turnstile::entries, Turnstile::openedAt)
                values(5, Turnstile::openedAt)
                values(6, Turnstile::openedAt.bound())
                returning(Turnstile::entries)
              },
              Turnstile::openedAt.bind(now),
          ),
      )
    }
  }

  @Test
  fun `insert writes the rows of a select`() {
    rolledBack {
      assertEquals(
          listOf<Any?>("TAG-1"),
          column(
              insert {
                into(Keeper::class)
                columns(Keeper::badgeNumber, Keeper::keeperId)
                from {
                  select(Animal::id, Animal::tagId) {
                    from(Animal::class)
                    where(Animal::tagId.isNotNull())
                  }
                }
                returning(Keeper::keeperId)
              }
          ),
      )
    }
  }

  @Test
  fun `insert writes the default values`() {
    rolledBack {
      assertEquals(
          listOf<Any?>(0L),
          column(
              insert {
                into(Turnstile::class)
                defaultValues()
                returning(Turnstile::entries)
              }
          ),
      )
    }
  }

  @Test
  fun `overriding system value keeps the given id and user value replaces the id`() {
    rolledBack {
      assertEquals(
          listOf<Any?>(900L),
          column(
              insert {
                into(Turnstile::class)
                columns(Turnstile::id)
                overridingSystemValue()
                values(900)
                returning(Turnstile::id)
              }
          ),
      )
      assertNotEquals(
          listOf<Any?>(901L),
          column(
              insert {
                into(Turnstile::class)
                columns(Turnstile::id)
                overridingUserValue()
                values(901)
                returning(Turnstile::id)
              }
          ),
      )
    }
  }

  @Test
  fun `dml insert writes a row`() {
    rolledBack {
      assertEquals(
          listOf<Any?>("K-8"),
          column(
              Dml()
                  .insert()
                  .into(Keeper::class)
                  .columns(Keeper::badgeNumber, Keeper::keeperId)
                  .returning(Keeper::keeperId),
              Keeper::badgeNumber.bind(9L),
              Keeper::keeperId.bind(KeeperId("K-8")),
          ),
      )
    }
  }

  @Test
  fun `conflict without a target does nothing`() {
    rolledBack {
      assertEquals(
          emptyList(),
          rows(
              insert {
                into(Keeper::class)
                columns(Keeper::badgeNumber, Keeper::keeperId)
                onConflict { doNothing() }
                returning(Keeper::id)
              },
              Keeper::badgeNumber.bind(9L),
              Keeper::keeperId.bind(KeeperId("K-1")),
          ),
      )
    }
  }

  @Test
  fun `conflict columns do nothing or update the row`() {
    val changeBadge: OnConflict.() -> Unit = {
      doUpdate {
        set(Keeper::badgeNumber, excluded(Keeper::badgeNumber))
        where(k[Keeper::badgeNumber] isDistinctFrom excluded(Keeper::badgeNumber))
      }
    }

    rolledBack {
      assertEquals(emptyList(), insertKeeper { doNothing() })
      assertEquals(listOf(listOf<Any?>(1L, 9L)), insertKeeper(changeBadge))
      assertEquals(emptyList(), insertKeeper(changeBadge))
    }
  }

  @Test
  fun `do select reads the existing row under each lock`() {
    val locks =
        listOf<Do.Select.() -> Unit>(
            {},
            { forUpdate() },
            { forNoKeyUpdate() },
            { forShare() },
            { forKeyShare() },
        )

    locks.forEach { lock ->
      rolledBack {
        assertEquals(listOf(listOf<Any?>(1L, 7L)), insertKeeper { doSelect(lock) })
        assertEquals(
            emptyList(),
            insertKeeper {
              doSelect {
                lock()
                where(k[Keeper::badgeNumber] eq Keeper::badgeNumber.bound())
              }
            },
        )
      }
    }
  }

  @Test
  fun `constraint decides the conflict`() {
    rolledBack {
      assertEquals(emptyList(), insertDelivery("SD-1") { doNothing() })
      assertEquals(
          listOf(listOf<Any?>("D-1", Timestamp.valueOf("2024-01-09 07:00:00"))),
          insertDelivery("SD-1") { doSelect() },
      )
      assertEquals(
          listOf(listOf<Any?>("D-1", now)),
          insertDelivery("SD-1") {
            doUpdate { set(Delivery::deliveredAt, excluded(Delivery::deliveredAt)) }
          },
      )
      assertEquals(listOf(listOf<Any?>("D-9", now)), insertDelivery("SD-9") { doNothing() })
    }
  }

  @Test
  fun `partial index decides the conflict`() {
    rolledBack {
      assertEquals(emptyList(), insertPermit { doNothing() })
      assertEquals(listOf(listOf<Any?>("P-1", 75L)), insertPermit { doSelect() })
      assertEquals(
          listOf(listOf<Any?>("P-1", 99L)),
          insertPermit { doUpdate { set(Permit::fee, excluded(Permit::fee)) } },
      )
    }
  }
}
