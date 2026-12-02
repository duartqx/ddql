package io.github.duartqx.ddql.expr

import io.github.duartqx.ddql.expr.As.`as`
import io.github.duartqx.ddql.expr.Eq.eq
import io.github.duartqx.ddql.expr.In.`in`
import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.select
import kotlin.test.Test

class ExprTest {
  @Test
  fun `operators accept expr operands`() {
    assertStatementEquals(
        "select * from users where u.id = :id",
        select {
          from("users")
          where(Expr("u.id") eq Expr(":id"))
        },
    )
  }

  @Test
  fun `aliases accept expr`() {
    assertStatementEquals(
        "select name as first_name from users",
        select("name" `as` Expr("first_name")) { from("users") },
    )
  }

  @Test
  fun `in accepts expr operands`() {
    assertStatementEquals(
        "select * from users where id in (:ids)",
        select {
          from("users")
          where(Expr("id") `in` Expr(":ids"))
        },
    )
  }
}
