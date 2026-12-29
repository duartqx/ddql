package io.github.duartqx.ddql.zoo

import jakarta.persistence.AttributeConverter
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Converter
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.sql.Timestamp

data class EnclosureId(val value: String)

data class KeeperId(val value: String)

data class VisitId(val value: String)

data class FeedingId(val value: String)

data class PermitId(val value: String)

data class IncidentId(val value: String)

data class DeliveryId(val value: String)

@Converter
class EnclosureIdConverter : AttributeConverter<EnclosureId, String> {
  override fun convertToDatabaseColumn(attribute: EnclosureId): String = attribute.value

  override fun convertToEntityAttribute(dbData: String): EnclosureId = EnclosureId(dbData)
}

@Converter
class KeeperIdConverter : AttributeConverter<KeeperId, String> {
  override fun convertToDatabaseColumn(attribute: KeeperId): String = attribute.value

  override fun convertToEntityAttribute(dbData: String): KeeperId = KeeperId(dbData)
}

@Converter
class VisitIdConverter : AttributeConverter<VisitId, String> {
  override fun convertToDatabaseColumn(attribute: VisitId): String = attribute.value

  override fun convertToEntityAttribute(dbData: String): VisitId = VisitId(dbData)
}

@Converter
class FeedingIdConverter : AttributeConverter<FeedingId, String> {
  override fun convertToDatabaseColumn(attribute: FeedingId): String = attribute.value

  override fun convertToEntityAttribute(dbData: String): FeedingId = FeedingId(dbData)
}

@Converter
class PermitIdConverter : AttributeConverter<PermitId, String> {
  override fun convertToDatabaseColumn(attribute: PermitId): String = attribute.value

  override fun convertToEntityAttribute(dbData: String): PermitId = PermitId(dbData)
}

@Converter
class IncidentIdConverter : AttributeConverter<IncidentId, String> {
  override fun convertToDatabaseColumn(attribute: IncidentId): String = attribute.value

  override fun convertToEntityAttribute(dbData: String): IncidentId = IncidentId(dbData)
}

@Converter
class DeliveryIdConverter : AttributeConverter<DeliveryId, String> {
  override fun convertToDatabaseColumn(attribute: DeliveryId): String = attribute.value

  override fun convertToEntityAttribute(dbData: String): DeliveryId = DeliveryId(dbData)
}

val zooConverters: List<AttributeConverter<*, *>> =
    listOf(
        EnclosureIdConverter(),
        KeeperIdConverter(),
        VisitIdConverter(),
        FeedingIdConverter(),
        PermitIdConverter(),
        IncidentIdConverter(),
        DeliveryIdConverter(),
    )

enum class EnclosureState {
  OPEN,
  CLOSED,
}

enum class AnimalState {
  HEALTHY,
  SICK,
}

enum class VisitType {
  FEEDING,
  PERMIT,
}

enum class MealType {
  BREAKFAST,
  DINNER,
}

enum class FeedingState {
  SERVED,
  FINISHED,
}

enum class PermitType {
  CLEANING,
  RENOVATION,
}

enum class IncidentKind {
  INJURY,
  ESCAPE,
}

enum class IncidentState {
  OPEN,
  RESOLVED,
}

@Entity
@Table(name = "enclosures")
class Enclosure {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0

  @Column(name = "enclosure_id")
  @Convert(converter = EnclosureIdConverter::class)
  lateinit var enclosureId: EnclosureId

  @Column(name = "cleaned_at") var cleanedAt: Timestamp? = null
  @Column(name = "inspected_at") var inspectedAt: Timestamp? = null
  @Column(name = "renovated_at") var renovatedAt: Timestamp? = null
  @Column(name = "keeper_reference") var keeperReference: String? = null
  @Column(name = "internal_reference") var internalReference: String? = null
  @Column(name = "external_reference") var externalReference: String? = null
  @Enumerated(EnumType.STRING) lateinit var state: EnclosureState
  @Column(name = "updated_at") lateinit var updatedAt: Timestamp
}

@Entity
@Table(name = "animals")
class Animal {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0
  @Column(name = "tag_id") var tagId: String? = null
  @Enumerated(EnumType.STRING) lateinit var state: AnimalState
  @Column(columnDefinition = "jsonb") var diet: String? = null
  @Column(name = "updated_at") lateinit var updatedAt: Timestamp
}

@Entity
@Table(name = "keepers")
class Keeper {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0
  @Column(name = "badge_number") var badgeNumber: Long = 0

  @Column(name = "keeper_id")
  @Convert(converter = KeeperIdConverter::class)
  lateinit var keeperId: KeeperId
}

@Entity
@Table(name = "visits")
class Visit {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0
  @ManyToOne @JoinColumn(name = "enclosure_id") lateinit var enclosure: Enclosure
  @Column(name = "zoo_id") lateinit var zooId: String

  @Column(name = "visit_id")
  @Convert(converter = VisitIdConverter::class)
  lateinit var visitId: VisitId

  @Column(name = "ticket_id") lateinit var ticketId: String
  @Column(name = "visit_type") @Enumerated(EnumType.STRING) lateinit var visitType: VisitType
  var amount: Long = 0
  @Column(name = "created_at") lateinit var createdAt: Timestamp
}

@Entity
@Table(name = "feedings")
class Feeding {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0
  @ManyToOne @JoinColumn(name = "visit_id") lateinit var visit: Visit
  @ManyToOne @JoinColumn(name = "keeper_id") lateinit var keeper: Keeper

  @Column(name = "feeding_id")
  @Convert(converter = FeedingIdConverter::class)
  lateinit var feedingId: FeedingId

  @Column(name = "meal_type") @Enumerated(EnumType.STRING) lateinit var mealType: MealType
  lateinit var source: String
  @Column(name = "source_id") lateinit var sourceId: String
  @Enumerated(EnumType.STRING) lateinit var state: FeedingState
  @Column(name = "requested_grams") var requestedGrams: Long = 0
  @Column(name = "served_grams") var servedGrams: Long? = null
  @Column(name = "eaten_grams") var eatenGrams: Long? = null
  var supplement: String? = null
  var enrichment: String? = null
  var leftovers: Long? = null
  @ManyToOne @JoinColumn(name = "enclosure_id") lateinit var enclosure: Enclosure
  @ManyToOne @JoinColumn(name = "animal_id") lateinit var animal: Animal
  @Column(name = "keeper_reference") var keeperReference: String? = null
  @Column(name = "internal_reference") var internalReference: String? = null
  @Column(name = "external_reference") var externalReference: String? = null
  @Column(name = "food_origin") var foodOrigin: String? = null
  @Column(name = "diet_class") var dietClass: String? = null
  @Column(name = "lot_number") var lotNumber: String? = null
  @Column(name = "label_url") var labelUrl: String? = null
  @Column(name = "served_at") var servedAt: Timestamp? = null
  @Column(name = "finished_at") var finishedAt: Timestamp? = null
  @Column(name = "cleaned_at") var cleanedAt: Timestamp? = null
  @Column(name = "batched_at") var batchedAt: Timestamp? = null
  @Column(name = "batch_grams") var batchGrams: Long? = null
  var note: String? = null
  var grade: String? = null
  @Column(name = "created_at") lateinit var createdAt: Timestamp
  @Column(name = "updated_at") lateinit var updatedAt: Timestamp
}

@Entity
@Table(name = "permits")
class Permit {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0

  @Column(name = "permit_id")
  @Convert(converter = PermitIdConverter::class)
  lateinit var permitId: PermitId

  @ManyToOne @JoinColumn(name = "previous_id") var previous: Permit? = null
  @Column(name = "version_type") lateinit var versionType: String
  @Column(name = "permit_type") @Enumerated(EnumType.STRING) lateinit var permitType: PermitType
  @ManyToOne @JoinColumn(name = "keeper_id") lateinit var keeper: Keeper
  @ManyToOne @JoinColumn(name = "enclosure_id") lateinit var enclosure: Enclosure
  @ManyToOne @JoinColumn(name = "visit_id") var visit: Visit? = null
  var fee: Long = 0
  @Column(name = "expires_at") var expiresAt: Timestamp? = null
  @Column(name = "barcode") lateinit var barcode: String
  @Column(name = "created_at") lateinit var createdAt: Timestamp
}

@Entity
@Table(name = "incidents")
class Incident {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0
  @ManyToOne @JoinColumn(name = "keeper_id") lateinit var keeper: Keeper

  @Column(name = "incident_id")
  @Convert(converter = IncidentIdConverter::class)
  lateinit var incidentId: IncidentId

  @ManyToOne @JoinColumn(name = "parent") var parent: Incident? = null
  @ManyToOne @JoinColumn(name = "animal_id") lateinit var animal: Animal
  @Column(name = "trace_id") lateinit var traceId: String
  @Column(name = "span_id") lateinit var spanId: String
  @Column(name = "created_at") lateinit var createdAt: Timestamp
  @Column(name = "state_updated_at") lateinit var stateUpdatedAt: Timestamp
  lateinit var body: String
  @Enumerated(EnumType.STRING) lateinit var state: IncidentState
  lateinit var origin: String
  @Enumerated(EnumType.STRING) lateinit var kind: IncidentKind
}

@Entity
@Table(name = "deliveries")
class Delivery {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0

  @Column(name = "delivery_id")
  @Convert(converter = DeliveryIdConverter::class)
  lateinit var deliveryId: DeliveryId

  @ManyToOne @JoinColumn(name = "keeper_id") lateinit var keeper: Keeper
  lateinit var source: String
  @Column(name = "source_delivery_id") lateinit var sourceDeliveryId: String
  @Column(name = "delivered_at") lateinit var deliveredAt: Timestamp
  @Column(name = "created_at") lateinit var createdAt: Timestamp
}

@Entity
class Supply {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0
  @ManyToOne @get:JoinColumn(name = "enclosure_id") lateinit var enclosure: Enclosure
  @ManyToOne @JoinColumn(name = "permit_id") var permit: Permit? = null
  lateinit var name: String
  var description: String? = null
  var quantity: Long = 0
  var unitPrice: Long = 0
  var amount: Long = 0
  lateinit var createdAt: Timestamp
  lateinit var updatedAt: Timestamp
}

@Entity
@Table(name = "turnstiles")
class Turnstile {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0
  var entries: Long = 0
  @Column(name = "opened_at") lateinit var openedAt: Timestamp
}
