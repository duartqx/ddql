package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.delete
import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.Gte.gte
import io.github.duartqx.ddql.sql.Null.isNull
import io.github.duartqx.ddql.update
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class WhereTest {
  @Test
  fun `where renders its expression`() {
    assertStatementEquals("deleted_at is null", Where("deleted_at".isNull()))
  }

  @Test
  fun `where takes a string and a statement as its expression`() {
    val posts = select("id") { from("posts") }

    assertStatementEquals("deleted_at is null", Where("deleted_at is null"))
    assertStatementEquals("exists (select id from posts)", Where(exists(posts)))
    assertStatementEquals("not exists (select id from posts)", Where(!exists(posts)))
  }

  @Test
  fun `where rejects an unsafe string`() {
    assertFailsWith<IllegalArgumentException> { Where("name = 'x'; drop table users") }
  }

  @Test
  fun `where binds no params by default`() {
    assertEquals(emptyMap(), Where("deleted_at".isNull()).params)
  }

  @Test
  fun `and merges the params of both conditions`() {
    val where =
        Where(eq("status"), mapOf("status" to "OPEN")) and
            Where(gte("created_at"), mapOf("created_at" to "2024-01-01"))

    assertStatementEquals("((status = :status) and (created_at >= :created_at))", where)
    assertEquals(mapOf("status" to "OPEN", "created_at" to "2024-01-01"), where.params)
  }

  @Test
  fun `and rejects a parameter bound twice`() {
    assertFailsWith<IllegalArgumentException> {
      Where(eq("id"), mapOf("id" to 1)) and Where(eq("id"), mapOf("id" to 2))
    }
  }

  @Test
  fun `and skips a null side`() {
    val where = Where(eq("id"), mapOf("id" to 1))

    assertNull((null as Where?) and null)
    assertStatementEquals("id = :id", (where and null)!!)
    assertStatementEquals("id = :id", (null and where)!!)
  }

  @Test
  fun `and chains optional conditions`() {
    val tagId: Int? = null
    val where =
        Where(eq("status"), mapOf("status" to "OPEN")) and
            tagId?.let { Where(eq("tag_id"), mapOf("tag_id" to it)) } and
            Where(gte("created_at"), mapOf("created_at" to "2024-01-01"))

    assertStatementEquals("((status = :status) and (created_at >= :created_at))", where!!)
    assertEquals(mapOf("status" to "OPEN", "created_at" to "2024-01-01"), where.params)
  }

  @Test
  fun `select skips a null where`() {
    assertStatementEquals(
        "select * from users",
        select {
          from("users")
          where(null)
        },
    )
  }

  @Test
  fun `or skips a null side`() {
    val where = Where(eq("id"), mapOf("id" to 1))

    assertNull((null as Where?) or null)
    assertStatementEquals("id = :id", (where or null)!!)
    assertStatementEquals("id = :id", (null or where)!!)
  }

  @Test
  fun `or merges the params of both conditions`() {
    val where =
        Where(eq("status"), mapOf("status" to "OPEN")) or Where(eq("tag_id"), mapOf("tag_id" to 1))

    assertStatementEquals("((status = :status) or (tag_id = :tag_id))", where!!)
    assertEquals(mapOf("status" to "OPEN", "tag_id" to 1), where.params)
  }

  @Test
  fun `and and or group a raw condition on each side`() {
    assertStatementEquals(
        "((a = :a or b = :b) and (c = :c or d = :d))",
        Expr("a = :a or b = :b") and "c = :c or d = :d",
    )
    assertStatementEquals(
        "((a = :a and b = :b) or (c = :c and d = :d))",
        Expr("a = :a and b = :b") or "c = :c and d = :d",
    )
  }

  @Test
  fun `select takes a where`() {
    assertStatementEquals(
        "select * from users where deleted_at is null",
        select {
          from("users")
          where(Where("deleted_at".isNull()))
        },
    )
  }

  @Test
  fun `update takes a where`() {
    assertStatementEquals(
        "update users set name = :name where id = :id",
        update("users") {
          set("name", ":name")
          where(Where(eq("id"), mapOf("id" to 1)))
        },
    )
  }

  @Test
  fun `delete takes a where`() {
    assertStatementEquals(
        "delete from users where id = :id",
        delete("users") { where(Where(eq("id"), mapOf("id" to 1))) },
    )
  }

  @Test
  fun `join takes a where`() {
    assertStatementEquals(
        "select * from users join posts on users.id = posts.user_id",
        select {
          from("users")
          join(inner("posts") on Where("users.id" eq "posts.user_id"))
        },
    )
  }
}
