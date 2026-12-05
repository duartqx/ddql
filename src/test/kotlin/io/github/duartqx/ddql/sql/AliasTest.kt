package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.As.`as`
import kotlin.test.Test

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
  fun `alias names a from item`() {
    val c = alias("c")

    assertStatementEquals("select * from charges as c", select { from("charges" `as` c) })
  }
}
