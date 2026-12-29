package io.github.duartqx.ddql.e2e

import io.github.duartqx.ddql.e2e.fixtures.breakfastVisit
import io.github.duartqx.ddql.e2e.fixtures.dinnerVisit
import io.github.duartqx.ddql.e2e.fixtures.otherZooPermitVisit
import io.github.duartqx.ddql.e2e.fixtures.otherZooVisit
import io.github.duartqx.ddql.e2e.fixtures.permitVisit
import io.github.duartqx.ddql.e2e.fixtures.zooVisits
import io.github.duartqx.ddql.zoo.Enclosure
import io.github.duartqx.ddql.zoo.KeeperId
import io.github.duartqx.ddql.zoo.VisitType
import io.github.duartqx.ddql.zoo.ZooDatabase
import kotlin.test.Test
import kotlin.test.assertEquals

class VisitProjectionRepositoryTest {
  private val repository = VisitProjectionRepository(ZooDatabase.jdbc)

  @Test
  fun `find reads the visits of a zoo newest first and skips a renovated enclosure`() {
    assertEquals(
        listOf(permitVisit, dinnerVisit, breakfastVisit),
        repository.find(zooVisits(), page = 0, limit = 20),
    )
    assertEquals(
        listOf(otherZooPermitVisit, otherZooVisit),
        repository.find(zooVisits(zooId = "Z-2"), 0, 20),
    )
  }

  @Test
  fun `find filters by an enclosure entity`() {
    val enclosure = Enclosure().apply { id = 1 }

    assertEquals(
        listOf(permitVisit, breakfastVisit),
        repository.find(zooVisits(enclosure = enclosure), 0, 20),
    )
  }

  @Test
  fun `find filters by visit type`() {
    assertEquals(
        listOf(dinnerVisit, breakfastVisit),
        repository.find(zooVisits(visitType = VisitType.FEEDING), 0, 20),
    )
  }

  @Test
  fun `find filters by the keeper of a feeding`() {
    assertEquals(
        listOf(dinnerVisit),
        repository.find(zooVisits(keeperId = KeeperId("K-2")), 0, 20),
    )
  }

  @Test
  fun `find filters by a created date range`() {
    assertEquals(
        listOf(permitVisit, dinnerVisit),
        repository.find(
            zooVisits(startDate = "2024-01-11 00:00:00", endDate = "2024-01-12 23:59:59"),
            0,
            20,
        ),
    )
  }

  @Test
  fun `find filters by a served date range`() {
    assertEquals(
        listOf(breakfastVisit),
        repository.find(
            zooVisits(
                startServedDate = "2024-01-10 00:00:00",
                endServedDate = "2024-01-10 23:59:59",
            ),
            0,
            20,
        ),
    )
  }

  @Test
  fun `find pages the visits`() {
    assertEquals(listOf(permitVisit, dinnerVisit), repository.find(zooVisits(), 0, 2))
    assertEquals(listOf(breakfastVisit), repository.find(zooVisits(), 1, 2))
  }
}
