package io.github.duartqx.ddql.e2e.fixtures

import io.github.duartqx.ddql.e2e.zoo.Enclosure
import io.github.duartqx.ddql.e2e.zoo.EnclosureId
import io.github.duartqx.ddql.e2e.zoo.FeedingDTO
import io.github.duartqx.ddql.e2e.zoo.FeedingId
import io.github.duartqx.ddql.e2e.zoo.FeedingState
import io.github.duartqx.ddql.e2e.zoo.KeeperId
import io.github.duartqx.ddql.e2e.zoo.MealType
import io.github.duartqx.ddql.e2e.zoo.PermitDTO
import io.github.duartqx.ddql.e2e.zoo.PermitId
import io.github.duartqx.ddql.e2e.zoo.PermitType
import io.github.duartqx.ddql.e2e.zoo.VisitDTO
import io.github.duartqx.ddql.e2e.zoo.VisitId
import io.github.duartqx.ddql.e2e.zoo.VisitSpecifications
import io.github.duartqx.ddql.e2e.zoo.VisitType
import io.github.duartqx.ddql.sql.Spec
import java.sql.Timestamp

fun millis(timestamp: String): Long = Timestamp.valueOf(timestamp).time

fun zooVisits(
    zooId: String = "Z-1",
    enclosure: Enclosure? = null,
    visitType: VisitType? = null,
    keeperId: KeeperId? = null,
    startDate: String? = null,
    endDate: String? = null,
    startServedDate: String? = null,
    endServedDate: String? = null,
): Spec =
    VisitSpecifications.visits(
        zooId = zooId,
        enclosure = enclosure,
        visitType = visitType,
        keeperId = keeperId,
        startDate = startDate?.let(Timestamp::valueOf),
        endDate = endDate?.let(Timestamp::valueOf),
        startServedDate = startServedDate?.let(Timestamp::valueOf),
        endServedDate = endServedDate?.let(Timestamp::valueOf),
    )

val breakfastVisit =
    VisitDTO(
        id = VisitId("V-1"),
        zooId = "Z-1",
        enclosureId = EnclosureId("ENC-1"),
        visitType = VisitType.FEEDING,
        amount = 100,
        createdAt = millis("2024-01-10 10:00:00"),
        source =
            FeedingDTO(
                id = FeedingId("F-1"),
                keeperId = KeeperId("K-1"),
                animalTagId = "TAG-1",
                mealType = MealType.BREAKFAST,
                state = FeedingState.FINISHED,
                requestedGrams = 500,
                servedGrams = 450,
                eatenGrams = 400,
                servedAt = millis("2024-01-10 10:05:00"),
                createdAt = millis("2024-01-10 10:00:00"),
            ),
    )

val dinnerVisit =
    VisitDTO(
        id = VisitId("V-2"),
        zooId = "Z-1",
        enclosureId = EnclosureId("ENC-2"),
        visitType = VisitType.FEEDING,
        amount = 200,
        createdAt = millis("2024-01-11 10:00:00"),
        source =
            FeedingDTO(
                id = FeedingId("F-2"),
                keeperId = KeeperId("K-2"),
                animalTagId = null,
                mealType = MealType.DINNER,
                state = FeedingState.SERVED,
                requestedGrams = 700,
                servedGrams = null,
                eatenGrams = null,
                servedAt = null,
                createdAt = millis("2024-01-11 10:00:00"),
            ),
    )

val permitVisit =
    VisitDTO(
        id = VisitId("V-3"),
        zooId = "Z-1",
        enclosureId = EnclosureId("ENC-1"),
        visitType = VisitType.PERMIT,
        amount = 300,
        createdAt = millis("2024-01-12 10:00:00"),
        source =
            PermitDTO(
                id = PermitId("P-1"),
                keeperId = KeeperId("K-2"),
                previousId = PermitId("P-0"),
                permitType = PermitType.CLEANING,
                fee = 75,
                expiresAt = null,
                createdAt = millis("2024-01-12 10:00:00"),
            ),
    )

val otherZooVisit =
    VisitDTO(
        id = VisitId("V-5"),
        zooId = "Z-2",
        enclosureId = EnclosureId("ENC-1"),
        visitType = VisitType.FEEDING,
        amount = 500,
        createdAt = millis("2024-01-14 10:00:00"),
        source =
            FeedingDTO(
                id = FeedingId("F-5"),
                keeperId = KeeperId("K-1"),
                animalTagId = "TAG-1",
                mealType = MealType.BREAKFAST,
                state = FeedingState.SERVED,
                requestedGrams = 300,
                servedGrams = 300,
                eatenGrams = null,
                servedAt = millis("2024-01-14 10:05:00"),
                createdAt = millis("2024-01-14 10:00:00"),
            ),
    )

val otherZooPermitVisit =
    VisitDTO(
        id = VisitId("V-6"),
        zooId = "Z-2",
        enclosureId = EnclosureId("ENC-2"),
        visitType = VisitType.PERMIT,
        amount = 600,
        createdAt = millis("2024-01-15 10:00:00"),
        source =
            PermitDTO(
                id = PermitId("P-2"),
                keeperId = KeeperId("K-1"),
                previousId = null,
                permitType = PermitType.RENOVATION,
                fee = 90,
                expiresAt = millis("2024-02-01 00:00:00"),
                createdAt = millis("2024-01-15 10:00:00"),
            ),
    )
