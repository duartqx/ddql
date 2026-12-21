package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.As.`as`
import kotlin.test.Test
import kotlin.test.assertEquals

class AliasTest {
  @Test
  fun `alias renders its name`() {
    assertStatementEquals("c", alias("c"))
  }

  @Test
  fun `alias qualifies a column`() {
    assertStatementEquals("c.status", alias("c")["status"])
  }

  @Test
  fun `select labels a column read through an alias`() {
    val c = alias("c")

    assertStatementEquals(
        "select c.id as c_id, c.status as state, id, count(*) from charges as c",
        select(c["id"], c["status"] `as` "state", "id", "count(*)") { from("charges" `as` c) },
    )
  }

  @Test
  fun `as labels an expression`() {
    assertEquals("state", (alias("c")["status"] `as` "state").label)
  }

  @Test
  fun `alias names a from item`() {
    val c = alias("c")

    assertStatementEquals("select * from charges as c", select { from("charges" `as` c) })
  }
}
