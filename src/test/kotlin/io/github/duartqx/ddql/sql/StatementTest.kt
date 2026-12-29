package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.delete
import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.insert
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.As.`as`
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.update
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class StatementTest {
  @Test
  fun `to string renders the statement`() {
    val users = select("id") { from("users") }
    val statements =
        listOf(
            users,
            users union users,
            table("users"),
            lateral(users),
            distinct("id") on "name",
            rollup("id"),
            forUpdate().nowait(),
            first(1).only(),
            Asc("id"),
            OrderBy().desc("id"),
            exists(users),
            any(users),
            case { `when`(eq("id")) then ":id" },
            When(eq("id")) then ":id",
            window { partitionBy("id") },
            window("w") { partitionBy("id") },
            currentRow(),
            insert { into("users").columns("id") },
            update("users") { set("id") },
            delete("users") {},
            values(1),
            with("u" `as` users) { users },
            Where(eq("id")),
            alias("u"),
            OnConflict("id").apply { doNothing() },
            Do.Nothing(),
            Do.Update().apply { set("id", ":id") },
            Do.Select().apply { forUpdate() },
        )

    statements.forEach { assertStatementEquals(it.toString(), it) }
  }

  @Test
  fun `to string renders the join`() {
    val joins =
        listOf(inner("users") on "true", cross("users"), crossLateral("users"), natural("users"))

    joins.forEach { assertEquals(it.toJoinString(), it.toString()) }
  }

  @Test
  fun `join takes exactly one condition`() {
    assertFailsWith<IllegalStateException> { inner("users").toJoinString() }
    assertFailsWith<IllegalStateException> { inner("users").on("true").using("id") }
    assertFailsWith<IllegalStateException> { inner("users").using("id").on("true") }
    assertFailsWith<IllegalStateException> { inner("users").using("id").on = Expr("true") }
  }

  @Test
  fun `not negates exists into a new expression`() {
    val exists = exists(values(1))

    assertStatementEquals("not exists (values (1))", !exists)
    assertStatementEquals("exists (values (1))", exists.not().not())
    assertStatementEquals("exists (values (1))", exists)
  }

  @Test
  fun `exists renders a subquery that is not a select`() {
    assertStatementEquals("exists (values (1))", exists(values(1)))
    assertStatementEquals(
        "exists (with u as (select 1) select * from u)",
        exists(with("u" `as` select(1)) { select { from("u") } }),
    )
  }
}
