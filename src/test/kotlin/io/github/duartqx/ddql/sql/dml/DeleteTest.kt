package io.github.duartqx.ddql.sql.dml

import io.github.duartqx.ddql.delete
import io.github.duartqx.ddql.expr.As.`as`
import io.github.duartqx.ddql.expr.Eq.eq
import io.github.duartqx.ddql.expr.Expr
import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.with
import kotlin.test.Test

class DeleteTest {
  @Test
  fun `delete from table`() {
    assertStatementEquals(
        "delete from users",
        delete("users") {},
    )
  }

  @Test
  fun `delete with expr target`() {
    assertStatementEquals(
        "delete from users where id = :id",
        delete(Expr("users")) {
          where("id" eq ":id")
        },
    )
  }

  @Test
  fun `delete from table where`() {
    assertStatementEquals(
        "delete from users where id = :id",
        delete("users") {
          where(Expr("id = :id"))
        },
    )
  }

  @Test
  fun `delete from table using`() {
    assertStatementEquals(
        "delete from users using admins where users.id = admins.id",
        delete("users") {
          using("admins")
          where("users.id" eq "admins.id")
        },
    )
  }

  @Test
  fun `delete from table using multiple sources`() {
    assertStatementEquals(
        "delete from users using admins, roles where users.id = admins.id",
        delete("users") {
          using("admins", Expr("roles"))
          where("users.id" eq "admins.id")
        },
    )
  }

  @Test
  fun `delete from table returning id`() {
    assertStatementEquals(
        "delete from users where id = :id returning id",
        delete("users") {
          where("id" eq ":id")
          returning("id")
        },
    )
  }

  @Test
  fun `delete returning multiple columns`() {
    assertStatementEquals(
        "delete from users where id = :id returning id, first_name",
        delete("users") {
          where("id" eq ":id")
          returning("id", Expr("first_name"))
        },
    )
  }

  @Test
  fun `delete as cte primary statement`() {
    assertStatementEquals(
        "with u as (select id from users) delete from users where id = :id",
        with(
            "u" `as` select("id") { from("users") },
        ) {
          delete("users") {
            where("id" eq ":id")
          }
        },
    )
  }

  @Test
  fun `delete as cte body`() {
    assertStatementEquals(
        "with deleted as (delete from users where id = :id returning id) select * from deleted",
        with(
            "deleted" `as`
                delete("users") {
                  where("id" eq ":id")
                  returning("id")
                },
        ) {
          select { from("deleted") }
        },
    )
  }
}
