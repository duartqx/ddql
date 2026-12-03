package io.github.duartqx.ddql.expr

import io.github.duartqx.ddql.expr.As.`as`
import io.github.duartqx.ddql.expr.AtTimeZone.atTimeZone
import io.github.duartqx.ddql.expr.Between.between
import io.github.duartqx.ddql.expr.Cast.cast
import io.github.duartqx.ddql.expr.Collate.collate
import io.github.duartqx.ddql.expr.Eq.eq
import io.github.duartqx.ddql.expr.Gt.gt
import io.github.duartqx.ddql.expr.In.`in`
import io.github.duartqx.ddql.expr.Like.ilike
import io.github.duartqx.ddql.expr.Like.like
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

  @Test
  fun `in accepts a subquery`() {
    assertStatementEquals(
        "select * from users where id in (select user_id from posts)",
        select {
          from("users")
          where("id" `in` select("user_id") { from("posts") })
        },
    )
  }

  @Test
  fun `between accepts bounds`() {
    assertStatementEquals(
        "select * from users where age between 18 and 65",
        select {
          from("users")
          where("age".between(18, 65))
        },
    )
  }

  @Test
  fun `like accepts a pattern`() {
    assertStatementEquals(
        "select * from users where name like :pattern",
        select {
          from("users")
          where("name" like ":pattern")
        },
    )
  }

  @Test
  fun `ilike accepts a pattern`() {
    assertStatementEquals(
        "select * from users where name ilike :pattern",
        select {
          from("users")
          where("name" ilike ":pattern")
        },
    )
  }

  @Test
  fun `any accepts a subquery`() {
    assertStatementEquals(
        "select * from users where id = any (select user_id from posts)",
        select {
          from("users")
          where("id" eq any(select("user_id") { from("posts") }))
        },
    )
  }

  @Test
  fun `all accepts a subquery`() {
    assertStatementEquals(
        "select * from users where id > all (select user_id from posts)",
        select {
          from("users")
          where("id" gt all(select("user_id") { from("posts") }))
        },
    )
  }

  @Test
  fun `some accepts a subquery`() {
    assertStatementEquals(
        "select * from users where id = some (select user_id from posts)",
        select {
          from("users")
          where("id" eq some(select("user_id") { from("posts") }))
        },
    )
  }

  @Test
  fun `cast accepts a type`() {
    assertStatementEquals(
        "select created_at::date from users",
        select("created_at".cast("date")) { from("users") },
    )
  }

  @Test
  fun `at time zone accepts a zone`() {
    assertStatementEquals(
        "select created_at at time zone :tz from users",
        select("created_at" atTimeZone ":tz") { from("users") },
    )
  }

  @Test
  fun `collate accepts a collation`() {
    assertStatementEquals(
        "select * from users order by name collate posix asc",
        select {
          from("users")
          orderBy { asc("name" collate "posix") }
        },
    )
  }
}
