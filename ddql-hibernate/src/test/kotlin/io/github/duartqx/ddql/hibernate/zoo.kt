package io.github.duartqx.ddql.hibernate

import jakarta.persistence.Column
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Table(name = "enclosures")
internal class Enclosure {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0
  @Column(name = "enclosure_id") lateinit var enclosureId: String
  @Column(name = "cleaned_at") lateinit var cleanedAt: String
  @Column(name = "inspected_at") lateinit var inspectedAt: String
  @Column(name = "renovated_at") lateinit var renovatedAt: String
  @Column(name = "keeper_reference") lateinit var keeperReference: String
  @Column(name = "internal_reference") lateinit var internalReference: String
  @Column(name = "external_reference") lateinit var externalReference: String
  lateinit var state: String
  @Column(name = "updated_at") lateinit var updatedAt: String
}

@Table(name = "animals")
internal class Animal {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0
  @Column(name = "tag_id") lateinit var tagId: String
  lateinit var state: String
  @Column(name = "updated_at") lateinit var updatedAt: String
}

@Table(name = "feedings")
internal class Feeding {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0
  @Column(name = "visit_id") var visitId: Long = 0
  @Column(name = "keeper_id") lateinit var keeperId: String
  @Column(name = "feeding_id") lateinit var feedingId: String
  @Column(name = "meal_type") lateinit var mealType: String
  lateinit var source: String
  @Column(name = "source_id") lateinit var sourceId: String
  lateinit var state: String
  @Column(name = "requested_grams") lateinit var requestedGrams: String
  @Column(name = "served_grams") lateinit var servedGrams: String
  @Column(name = "eaten_grams") lateinit var eatenGrams: String
  lateinit var supplement: String
  lateinit var enrichment: String
  lateinit var leftovers: String
  @Column(name = "enclosure_id") lateinit var enclosureId: String
  @Column(name = "animal_id") lateinit var animalId: String
  @Column(name = "keeper_reference") lateinit var keeperReference: String
  @Column(name = "internal_reference") lateinit var internalReference: String
  @Column(name = "external_reference") lateinit var externalReference: String
  @Column(name = "food_origin") lateinit var foodOrigin: String
  @Column(name = "diet_class") lateinit var dietClass: String
  @Column(name = "lot_number") lateinit var lotNumber: String
  @Column(name = "label_url") lateinit var labelUrl: String
  @Column(name = "served_at") lateinit var servedAt: String
  @Column(name = "finished_at") lateinit var finishedAt: String
  @Column(name = "cleaned_at") lateinit var cleanedAt: String
  @Column(name = "batched_at") lateinit var batchedAt: String
  @Column(name = "batch_grams") lateinit var batchGrams: String
  lateinit var note: String
  lateinit var grade: String
  @Column(name = "created_at") lateinit var createdAt: String
  @Column(name = "updated_at") lateinit var updatedAt: String
}

@Table(name = "keepers")
internal class Keeper {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0
  @Column(name = "account_id") var accountId: Long = 0
  @Column(name = "keeper_id") lateinit var keeperId: String
}

@Table(name = "incidents")
internal class Incident {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0
  @Column(name = "keeper_id") lateinit var keeperId: String
  @Column(name = "incident_id") lateinit var incidentId: String
  lateinit var parent: String
  @Column(name = "animal_id") lateinit var animalId: String
  @Column(name = "trace_id") lateinit var traceId: String
  @Column(name = "span_id") lateinit var spanId: String
  @Column(name = "created_at") lateinit var createdAt: String
  @Column(name = "state_updated_at") lateinit var stateUpdatedAt: String
  lateinit var body: String
  lateinit var state: String
  lateinit var origin: String
  lateinit var kind: String
}

@Table(name = "deliveries")
internal class Delivery {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0
  @Column(name = "delivery_id") lateinit var deliveryId: String
  @Column(name = "keeper_id") lateinit var keeperId: String
  lateinit var source: String
  @Column(name = "source_delivery_id") lateinit var sourceDeliveryId: String
  @Column(name = "delivered_at") lateinit var deliveredAt: String
  @Column(name = "created_at") lateinit var createdAt: String
}

@Table(name = "permits")
internal class Permit {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0
  @Column(name = "permit_id") lateinit var permitId: String
  @Column(name = "previous_id") lateinit var previousId: String
  @Column(name = "version_type") lateinit var versionType: String
  @Column(name = "permit_type") lateinit var permitType: String
  @Column(name = "keeper_id") lateinit var keeperId: String
  @Column(name = "enclosure_id") lateinit var enclosureId: String
  lateinit var fee: String
  @Column(name = "expires_at") lateinit var expiresAt: String
  @Column(name = "idempotency_key") lateinit var idempotencyKey: String
  @Column(name = "created_at") lateinit var createdAt: String
}

@Table(name = "supplies")
internal class Supply {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0
  @Column(name = "enclosure_id") lateinit var enclosureId: String
  @Column(name = "permit_id") lateinit var permitId: String
  lateinit var name: String
  lateinit var description: String
  lateinit var quantity: String
  @Column(name = "unit_price") lateinit var unitPrice: String
  lateinit var amount: String
  @Column(name = "created_at") lateinit var createdAt: String
  @Column(name = "updated_at") lateinit var updatedAt: String
}

@Table(name = "visits")
internal class Visit {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0
  @Column(name = "enclosure_id") var enclosureId: Long = 0
  @Column(name = "zoo_id") lateinit var zooId: String
  @Column(name = "visit_id") lateinit var visitId: String
  @Column(name = "ticket_id") lateinit var ticketId: String
  @Column(name = "visit_type") lateinit var visitType: String
  lateinit var amount: String
  @Column(name = "created_at") lateinit var createdAt: String
}
