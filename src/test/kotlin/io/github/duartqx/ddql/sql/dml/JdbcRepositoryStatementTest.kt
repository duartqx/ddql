package io.github.duartqx.ddql.sql.dml

import io.github.duartqx.ddql.expr.Cast.cast
import io.github.duartqx.ddql.expr.Distinct.Companion.isNotDistinctFrom
import io.github.duartqx.ddql.expr.Eq.eq
import io.github.duartqx.ddql.expr.Null.isNull
import io.github.duartqx.ddql.expr.exists
import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.insert
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.update
import kotlin.test.Test

class JdbcRepositoryStatementTest {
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
          append("where (id = :id and updated_at is not distinct from :updated_at)")
        },
        update("enclosures") {
          set("cleaned_at", ":cleaned_at")
          set("inspected_at", ":inspected_at")
          set("renovated_at", ":renovated_at")
          set("keeper_reference", ":keeper_reference")
          set("internal_reference", ":internal_reference")
          set("external_reference", ":external_reference")
          set("state", ":state")
          set("updated_at", "CURRENT_TIMESTAMP")
          where(eq("id") and "updated_at".isNotDistinctFrom())
        },
    )
  }

  @Test
  fun `update statement writes a tag only while the column is empty`() {
    assertStatementEquals(
        buildString {
          append("update animals set tag_id = :tag_id, updated_at = CURRENT_TIMESTAMP ")
          append("where (id = :id and (tag_id is null or tag_id = :tag_id))")
        },
        update("animals") {
          set("tag_id", ":tag_id")
          set("updated_at", "CURRENT_TIMESTAMP")
          where(eq("id") and ("tag_id".isNull() or eq("tag_id")))
        },
    )
  }

  @Test
  fun `update statement moves a row out of quarantine`() {
    assertStatementEquals(
        buildString {
          append("update animals set state = :state, updated_at = CURRENT_TIMESTAMP ")
          append("where (id = :id and (state = :quarantined or state = :state))")
        },
        update("animals") {
          set("state", ":state")
          set("updated_at", "CURRENT_TIMESTAMP")
          where(eq("id") and (("state" eq ":quarantined") or eq("state")))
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
          into("feedings")
          columns(
              "keeper_id",
              "feeding_id",
              "meal_type",
              "source",
              "source_id",
              "state",
              "requested_grams",
              "served_grams",
              "eaten_grams",
              "supplement",
              "enrichment",
              "leftovers",
              "enclosure_id",
              "animal_id",
              "keeper_reference",
              "internal_reference",
              "external_reference",
              "food_origin",
              "diet_class",
              "lot_number",
              "label_url",
              "served_at",
              "finished_at",
              "cleaned_at",
              "batched_at",
              "batch_grams",
              "note",
              "grade",
              "created_at",
              "updated_at",
          )
          values(
              ":keeper_id",
              ":feeding_id",
              ":meal_type",
              ":source",
              ":source_id",
              ":state",
              ":requested_grams",
              ":served_grams",
              ":eaten_grams",
              ":supplement",
              ":enrichment",
              ":leftovers",
              ":enclosure_id",
              ":animal_id",
              ":keeper_reference",
              ":internal_reference",
              ":external_reference",
              ":food_origin",
              ":diet_class",
              ":lot_number",
              ":label_url",
              ":served_at",
              ":finished_at",
              ":cleaned_at",
              ":batched_at",
              ":batch_grams",
              ":note",
              ":grade",
              ":created_at",
              ":updated_at",
          )
          onConflict { doNothing() }
          returning("id")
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
          into("incidents")
          columns(
              "keeper_id",
              "incident_id",
              "parent",
              "animal_id",
              "trace_id",
              "span_id",
              "created_at",
              "state_updated_at",
              "body",
              "state",
              "origin",
              "kind",
          )
          values(
              ":keeper_id",
              ":incident_id",
              ":parent",
              ":animal_id",
              ":trace_id",
              ":span_id",
              ":created_at",
              ":state_updated_at",
              ":body",
              ":state",
              ":origin",
              ":kind",
          )
          onConflict("kind", "keeper_id", "animal_id") { doNothing() }
          returning("id")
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
          into("deliveries")
          columns(
              "delivery_id",
              "keeper_id",
              "source",
              "source_delivery_id",
              "delivered_at",
              "created_at",
          )
          values(
              ":delivery_id",
              ":keeper_id",
              ":source",
              ":source_delivery_id",
              ":delivered_at",
              ":created_at",
          )
          onConflict("keeper_id", "source", "source_delivery_id") { doNothing() }
          returning("id")
        },
    )
  }

  @Test
  fun `insert statement guards a new permit version with an exists subquery`() {
    assertStatementEquals(
        buildString {
          append("insert into permits (permit_id, previous_id, version_type, permit_type, ")
          append("keeper_id, enclosure_id, fee, expires_at, idempotency_key, created_at) ")
          append("select :permit_id, :previous_id::BIGINT, :version_type, :permit_type, ")
          append(":keeper_id, :enclosure_id, :fee, :expires_at::TIMESTAMPTZ, ")
          append(":idempotency_key, :created_at::TIMESTAMPTZ ")
          append("where (:previous_id::BIGINT is null or exists (select 1 from permits ")
          append("previous where ((previous.id = :previous_id and previous.permit_id = ")
          append(":permit_id) and previous.version_type = :previous_version_type))) ")
          append("on conflict do nothing returning id")
        },
        insert {
          into("permits")
          columns(
              "permit_id",
              "previous_id",
              "version_type",
              "permit_type",
              "keeper_id",
              "enclosure_id",
              "fee",
              "expires_at",
              "idempotency_key",
              "created_at",
          )
          from {
            select(
                ":permit_id",
                ":previous_id".cast("BIGINT"),
                ":version_type",
                ":permit_type",
                ":keeper_id",
                ":enclosure_id",
                ":fee",
                ":expires_at".cast("TIMESTAMPTZ"),
                ":idempotency_key",
                ":created_at".cast("TIMESTAMPTZ"),
            ) {
              where(
                  ":previous_id".cast("BIGINT").isNull() or
                      exists(
                          select("1") {
                            from("permits previous")
                            where(
                                ("previous.id" eq ":previous_id") and
                                    ("previous.permit_id" eq ":permit_id") and
                                    ("previous.version_type" eq ":previous_version_type"),
                            )
                          },
                      ),
              )
            }
          }
          onConflict { doNothing() }
          returning("id")
        },
    )
  }

  @Test
  fun `insert statement writes every supply of an enclosure in one text`() {
    assertStatementEquals(
        buildString {
          append("insert into supplies (enclosure_id, permit_id, name, description, quantity, ")
          append("unit_price, amount, created_at, updated_at) ")
          append("values (:enclosure_id::BIGINT, :permit_id::BIGINT, :name, :description, ")
          append(":quantity, :unit_price, :amount, :created_at::TIMESTAMPTZ, ")
          append(":updated_at::TIMESTAMPTZ), ")
          append("(:enclosure_id::BIGINT, :permit_id::BIGINT, :name, :description, :quantity, ")
          append(":unit_price, :amount, :created_at::TIMESTAMPTZ, :updated_at::TIMESTAMPTZ)")
        },
        insert {
          into("supplies")
          columns(
              "enclosure_id",
              "permit_id",
              "name",
              "description",
              "quantity",
              "unit_price",
              "amount",
              "created_at",
              "updated_at",
          )
          values(
              ":enclosure_id".cast("BIGINT"),
              ":permit_id".cast("BIGINT"),
              ":name",
              ":description",
              ":quantity",
              ":unit_price",
              ":amount",
              ":created_at".cast("TIMESTAMPTZ"),
              ":updated_at".cast("TIMESTAMPTZ"),
          )
          values(
              ":enclosure_id".cast("BIGINT"),
              ":permit_id".cast("BIGINT"),
              ":name",
              ":description",
              ":quantity",
              ":unit_price",
              ":amount",
              ":created_at".cast("TIMESTAMPTZ"),
              ":updated_at".cast("TIMESTAMPTZ"),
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
          into("visits")
          columns(
              "zoo_id",
              "visit_id",
              "ticket_id",
              "visit_type",
              "amount",
              "created_at",
          )
          values(
              ":zoo_id",
              ":visit_id",
              ":ticket_id",
              ":visit_type",
              ":amount",
              ":created_at",
          )
          returning("id")
        },
    )
  }
}
