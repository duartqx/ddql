package io.github.duartqx.ddql.jpa

import io.github.duartqx.ddql.DdqlConfig
import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.insert
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.Cast.cast
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.Null.isNull
import io.github.duartqx.ddql.sql.exists
import io.github.duartqx.ddql.update
import io.github.duartqx.ddql.zoo.Animal
import io.github.duartqx.ddql.zoo.Delivery
import io.github.duartqx.ddql.zoo.Enclosure
import io.github.duartqx.ddql.zoo.Feeding
import io.github.duartqx.ddql.zoo.Incident
import io.github.duartqx.ddql.zoo.Permit
import io.github.duartqx.ddql.zoo.Supply
import io.github.duartqx.ddql.zoo.Visit
import io.github.duartqx.ddql.zoo.zooConverters
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class JdbcRepositoryStatementTest {
  @BeforeTest
  fun installJpaStrategy() {
    DdqlConfig.useStrategy(JpaExprStrategy(converters = zooConverters))
  }

  @Test
  fun `update statement sets named columns and guards the row version`() {
    assertStatementEquals(
        buildString {
          append("update enclosures set cleaned_at = :cleaned_at, ")
          append("inspected_at = :inspected_at, renovated_at = :renovated_at, ")
          append("keeper_reference = :keeper_reference, ")
          append("internal_reference = :internal_reference, ")
          append("external_reference = :external_reference, state = :state, ")
          append("updated_at = CURRENT_TIMESTAMP ")
          append("where ((id = :id) and (updated_at is not distinct from :updated_at))")
        },
        update(Enclosure::class) {
          set(Enclosure::cleanedAt)
          set(Enclosure::inspectedAt)
          set(Enclosure::renovatedAt)
          set(Enclosure::keeperReference)
          set(Enclosure::internalReference)
          set(Enclosure::externalReference)
          set(Enclosure::state)
          set(Enclosure::updatedAt, "CURRENT_TIMESTAMP")
          where(eq(Enclosure::id) and Enclosure::updatedAt.isNotDistinctFrom())
        },
    )
  }

  @Test
  fun `update statement writes a tag only while the column is empty`() {
    assertStatementEquals(
        buildString {
          append("update animals set tag_id = :tag_id, updated_at = CURRENT_TIMESTAMP ")
          append("where ((id = :id) and (((tag_id is null) or (tag_id = :tag_id))))")
        },
        update(Animal::class) {
          set(Animal::tagId)
          set(Animal::updatedAt, "CURRENT_TIMESTAMP")
          where(eq(Animal::id) and (Animal::tagId.isNull() or eq(Animal::tagId)))
        },
    )
  }

  @Test
  fun `update statement guards the row by tag or state`() {
    assertStatementEquals(
        buildString {
          append("update animals set state = :state, updated_at = CURRENT_TIMESTAMP ")
          append("where ((id = :id) and (((tag_id = :tag_id) or (state = :state))))")
        },
        update(Animal::class) {
          set(Animal::state)
          set(Animal::updatedAt, "CURRENT_TIMESTAMP")
          where(eq(Animal::id) and (eq(Animal::tagId) or eq(Animal::state)))
        },
    )
  }

  @Test
  fun `insert statement ignores a duplicate feeding and returns the new id`() {
    assertStatementEquals(
        buildString {
          append("insert into feedings (keeper_id, feeding_id, meal_type, source, source_id, ")
          append("state, requested_grams, served_grams, eaten_grams, supplement, enrichment, ")
          append("leftovers, enclosure_id, animal_id, keeper_reference, internal_reference, ")
          append("external_reference, food_origin, diet_class, lot_number, label_url, served_at, ")
          append("finished_at, cleaned_at, batched_at, batch_grams, note, grade, created_at, ")
          append("updated_at) ")
          append("values (:keeper_id, :feeding_id, :meal_type, :source, :source_id, :state, ")
          append(":requested_grams, :served_grams, :eaten_grams, :supplement, :enrichment, ")
          append(":leftovers, :enclosure_id, :animal_id, :keeper_reference, ")
          append(":internal_reference, :external_reference, :food_origin, :diet_class, ")
          append(":lot_number, :label_url, :served_at, :finished_at, :cleaned_at, :batched_at, ")
          append(":batch_grams, :note, :grade, :created_at, :updated_at) ")
          append("on conflict do nothing returning id")
        },
        insert {
          into(Feeding::class)
          columns(
              Feeding::keeper,
              Feeding::feedingId,
              Feeding::mealType,
              Feeding::source,
              Feeding::sourceId,
              Feeding::state,
              Feeding::requestedGrams,
              Feeding::servedGrams,
              Feeding::eatenGrams,
              Feeding::supplement,
              Feeding::enrichment,
              Feeding::leftovers,
              Feeding::enclosure,
              Feeding::animal,
              Feeding::keeperReference,
              Feeding::internalReference,
              Feeding::externalReference,
              Feeding::foodOrigin,
              Feeding::dietClass,
              Feeding::lotNumber,
              Feeding::labelUrl,
              Feeding::servedAt,
              Feeding::finishedAt,
              Feeding::cleanedAt,
              Feeding::batchedAt,
              Feeding::batchGrams,
              Feeding::note,
              Feeding::grade,
              Feeding::createdAt,
              Feeding::updatedAt,
          )
          onConflict { doNothing() }
          returning(Feeding::id)
        },
    )
  }

  @Test
  fun `insert statement names the conflict target of an incident`() {
    assertStatementEquals(
        buildString {
          append("insert into incidents (keeper_id, incident_id, parent, animal_id, trace_id, ")
          append("span_id, created_at, state_updated_at, body, state, origin, kind) ")
          append("values (:keeper_id, :incident_id, :parent, :animal_id, :trace_id, :span_id, ")
          append(":created_at, :state_updated_at, :body, :state, :origin, :kind) ")
          append("on conflict (kind, keeper_id, animal_id) do nothing returning id")
        },
        insert {
          into(Incident::class)
          columns(
              Incident::keeper,
              Incident::incidentId,
              Incident::parent,
              Incident::animal,
              Incident::traceId,
              Incident::spanId,
              Incident::createdAt,
              Incident::stateUpdatedAt,
              Incident::body,
              Incident::state,
              Incident::origin,
              Incident::kind,
          )
          onConflict(Incident::kind, Incident::keeper, Incident::animal) { doNothing() }
          returning(Incident::id)
        },
    )
  }

  @Test
  fun `insert statement names the conflict target of a delivery`() {
    assertStatementEquals(
        buildString {
          append("insert into deliveries (delivery_id, keeper_id, source, source_delivery_id, ")
          append("delivered_at, created_at) ")
          append("values (:delivery_id, :keeper_id, :source, :source_delivery_id, ")
          append(":delivered_at, :created_at) ")
          append("on conflict (keeper_id, source, source_delivery_id) do nothing returning id")
        },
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
          onConflict(Delivery::keeper, Delivery::source, Delivery::sourceDeliveryId) {
            doNothing()
          }
          returning(Delivery::id)
        },
    )
  }

  @Test
  fun `bound property renders the parameter that values builds for its column`() {
    assertEquals(":permit_id", Permit::permitId.bound().toStatementString())
    assertStatementEquals(
        "insert into permits (permit_id) values (:permit_id)",
        insert {
          into(Permit::class)
          columns(Permit::permitId)
        },
    )
    assertStatementEquals(
        "insert into permits (permit_id) select :permit_id",
        insert {
          into(Permit::class)
          columns(Permit::permitId)
          from { select(Permit::permitId.bound()) }
        },
    )
  }

  @Test
  fun `insert statement guards a new permit version with an exists subquery`() {
    assertStatementEquals(
        buildString {
          append("insert into permits (permit_id, previous_id, version_type, permit_type, ")
          append("keeper_id, enclosure_id, fee, expires_at, barcode, created_at) ")
          append("select :permit_id, CAST(:previous_id AS BIGINT), :version_type, :permit_type, ")
          append(":keeper_id, :enclosure_id, :fee, CAST(:expires_at AS TIMESTAMPTZ), ")
          append(":barcode, CAST(:created_at AS TIMESTAMPTZ) ")
          append("where ((CAST(:previous_id AS BIGINT) is null) or (exists (select 1 from permits ")
          append("where ((((id = :previous_id) and (permit_id = :permit_id))) ")
          append("and (version_type = :version_type))))) ")
          append("on conflict do nothing returning id")
        },
        insert {
          into(Permit::class)
          columns(
              Permit::permitId,
              Permit::previous,
              Permit::versionType,
              Permit::permitType,
              Permit::keeper,
              Permit::enclosure,
              Permit::fee,
              Permit::expiresAt,
              Permit::barcode,
              Permit::createdAt,
          )
          from {
            select(
                Permit::permitId.bound(),
                Permit::previous.bound().cast("BIGINT"),
                Permit::versionType.bound(),
                Permit::permitType.bound(),
                Permit::keeper.bound(),
                Permit::enclosure.bound(),
                Permit::fee.bound(),
                Permit::expiresAt.bound().cast("TIMESTAMPTZ"),
                Permit::barcode.bound(),
                Permit::createdAt.bound().cast("TIMESTAMPTZ"),
            ) {
              where(
                  Permit::previous.bound().cast("BIGINT").isNull() or
                      exists(
                          select("1") {
                            from(Permit::class)
                            where(
                                (Permit::id eq Permit::previous.bound()) and
                                    eq(Permit::permitId) and
                                    eq(Permit::versionType),
                            )
                          },
                      ),
              )
            }
          }
          onConflict { doNothing() }
          returning(Permit::id)
        },
    )
  }

  @Test
  fun `insert statement writes every supply of an enclosure in one text`() {
    assertStatementEquals(
        buildString {
          append("insert into supplies (enclosure_id, permit_id, name, description, quantity, ")
          append("unit_price, amount, created_at, updated_at) ")
          append(
              "values (CAST(:enclosure_id AS BIGINT), CAST(:permit_id AS BIGINT), :name, :description, "
          )
          append(":quantity, :unit_price, :amount, CAST(:created_at AS TIMESTAMPTZ), ")
          append("CAST(:updated_at AS TIMESTAMPTZ)), ")
          append(
              "(CAST(:enclosure_id AS BIGINT), CAST(:permit_id AS BIGINT), :name, :description, :quantity, "
          )
          append(
              ":unit_price, :amount, CAST(:created_at AS TIMESTAMPTZ), CAST(:updated_at AS TIMESTAMPTZ))"
          )
        },
        insert {
          into(Supply::class)
          columns(
              Supply::enclosure,
              Supply::permit,
              Supply::name,
              Supply::description,
              Supply::quantity,
              Supply::unitPrice,
              Supply::amount,
              Supply::createdAt,
              Supply::updatedAt,
          )
          values(
              Supply::enclosure.bound().cast("BIGINT"),
              Supply::permit.bound().cast("BIGINT"),
              Supply::name.bound(),
              Supply::description.bound(),
              Supply::quantity.bound(),
              Supply::unitPrice.bound(),
              Supply::amount.bound(),
              Supply::createdAt.bound().cast("TIMESTAMPTZ"),
              Supply::updatedAt.bound().cast("TIMESTAMPTZ"),
          )
          values(
              Supply::enclosure.bound().cast("BIGINT"),
              Supply::permit.bound().cast("BIGINT"),
              Supply::name.bound(),
              Supply::description.bound(),
              Supply::quantity.bound(),
              Supply::unitPrice.bound(),
              Supply::amount.bound(),
              Supply::createdAt.bound().cast("TIMESTAMPTZ"),
              Supply::updatedAt.bound().cast("TIMESTAMPTZ"),
          )
        },
    )
  }

  @Test
  fun `insert statement returns the id of a new visit`() {
    assertStatementEquals(
        buildString {
          append("insert into visits (zoo_id, visit_id, ticket_id, visit_type, amount, ")
          append("created_at) ")
          append("values (:zoo_id, :visit_id, :ticket_id, :visit_type, :amount, ")
          append(":created_at) returning id")
        },
        insert {
          into(Visit::class)
          columns(
              Visit::zooId,
              Visit::visitId,
              Visit::ticketId,
              Visit::visitType,
              Visit::amount,
              Visit::createdAt,
          )
          returning(Visit::id)
        },
    )
  }
}
