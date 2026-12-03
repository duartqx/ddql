package io.github.duartqx.ddql.sql.dml

import io.github.duartqx.ddql.expr.As.`as`
import io.github.duartqx.ddql.expr.Eq.eq
import io.github.duartqx.ddql.expr.Expr
import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.with
import io.github.duartqx.ddql.update
import kotlin.test.Test

class UpdateTest {
  @Test
  fun `update table set column`() {
    assertStatementEquals(
        "update users set first_name = :first_name",
        update("users") {
          set("first_name", ":first_name")
        },
    )
  }

  @Test
  fun `update with expr params`() {
    assertStatementEquals(
        "update users set first_name = :first_name",
        update(Expr("users")) {
          set(Expr("first_name"), Expr(":first_name"))
        },
    )
  }

  @Test
  fun `update table set multiple columns`() {
    assertStatementEquals(
        "update users set first_name = :first_name, last_name = :last_name",
        update("users") {
          set("first_name", ":first_name")
          set("last_name", ":last_name")
        },
    )
  }

  @Test
  fun `update table from where`() {
    assertStatementEquals(
        "update users set first_name = :first_name from admins where users.id = admins.id",
        update("users") {
          set("first_name", ":first_name")
          from("admins")
          where("users.id" eq "admins.id")
        },
    )
  }

  @Test
  fun `update table from multiple sources`() {
    assertStatementEquals(
        "update users set first_name = :first_name from admins, roles where users.id = admins.id",
        update("users") {
          set("first_name", ":first_name")
          from("admins", Expr("roles"))
          where("users.id" eq "admins.id")
        },
    )
  }

  @Test
  fun `update table returning id`() {
    assertStatementEquals(
        "update users set first_name = :first_name returning id",
        update("users") {
          set("first_name", ":first_name")
          returning("id")
        },
    )
  }

  @Test
  fun `update as cte primary statement`() {
    assertStatementEquals(
        "with u as (select id from users) update users set active = true",
        with(
            "u" `as` select("id") { from("users") },
        ) {
          update("users") {
            set("active", "true")
          }
        },
    )
  }

  @Test
  fun `update as cte body`() {
    assertStatementEquals(
        "with updated as (update users set active = true returning id) select * from updated",
        with(
            "updated" `as`
                update("users") {
                  set("active", "true")
                  returning("id")
                },
        ) {
          select { from("updated") }
        },
    )
  }
}
