package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.insert
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.As.`as`
import io.github.duartqx.ddql.sql.Eq.eq
import kotlin.test.Test
import kotlin.test.assertFailsWith

class InsertTest {
  @Test
  fun `insert into table from values`() {
    assertStatementEquals(
        "insert into users (first_name, last_name) values (:first_name, :last_name)",
        insert {
          into("users")
          columns("first_name, last_name")
          values(":first_name", ":last_name")
        },
    )
  }

  @Test
  fun `insert with expr table and columns`() {
    assertStatementEquals(
        "insert into users (first_name, last_name) values (:first_name, :last_name)",
        insert {
          into(Expr("users"))
          columns(Expr("first_name"), Expr("last_name"))
          values(":first_name", ":last_name")
        },
    )
  }

  @Test
  fun `insert into table from select`() {
    assertStatementEquals(
        "insert into users (first_name, last_name) select first_name, last_name from users where id = :id",
        insert {
          into("users")
          columns("first_name, last_name")
          from {
            select("first_name", "last_name") {
              from("users")
              where(eq("id"))
            }
          }
        },
    )
  }

  @Test
  fun `insert into table on conflict do nothing`() {
    assertStatementEquals(
        "insert into users (first_name, last_name) values (:first_name, :last_name) on conflict do nothing",
        insert {
          into("users")
          columns("first_name, last_name")
          values(":first_name", ":last_name")
          onConflict { doNothing() }
        },
    )
  }

  @Test
  fun `insert into table on conflict do update`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name, last_name) ")
          append("values (:first_name, :last_name) ")
          append("on conflict (last_name) do update set first_name = :first_name")
        },
        insert {
          into("users")
          columns("first_name, last_name")
          values(":first_name", ":last_name")
          onConflict("last_name") { doUpdate { set("first_name", ":first_name") } }
        },
    )
  }

  @Test
  fun `insert into table on conflict do update from excluded`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name, last_name) ")
          append("values (:first_name, :last_name) ")
          append("on conflict (last_name) do update set first_name = excluded.first_name")
        },
        insert {
          into("users")
          columns("first_name, last_name")
          values(":first_name", ":last_name")
          onConflict("last_name") { doUpdate { set("first_name", excluded("first_name")) } }
        },
    )
  }

  @Test
  fun `insert into table from values returning id`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name, last_name) ")
          append("values (:first_name, :last_name) ")
          append("returning id")
        },
        insert {
          into("users")
          columns("first_name, last_name")
          values(":first_name", ":last_name")
          returning("id")
        },
    )
  }

  @Test
  fun `insert into table from values returning id as user_id`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name, last_name) ")
          append("values (:first_name, :last_name) ")
          append("returning id as user_id")
        },
        insert {
          into("users")
          columns("first_name, last_name")
          values(":first_name", ":last_name")
          returning("id" `as` "user_id")
        },
    )
  }

  @Test
  fun `insert into table from values returning id and created_at`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name, last_name) ")
          append("values (:first_name, :last_name) ")
          append("returning id, created_at")
        },
        insert {
          into("users")
          columns("first_name, last_name")
          values(":first_name", ":last_name")
          returning("id", "created_at")
        },
    )
  }

  @Test
  fun `insert into table default values`() {
    assertStatementEquals(
        "insert into users default values",
        insert {
          into("users")
          defaultValues()
        },
    )
  }

  @Test
  fun `insert into table default values returning id`() {
    assertStatementEquals(
        "insert into users default values returning id",
        insert {
          into("users")
          defaultValues()
          returning("id")
        },
    )
  }

  @Test
  fun `insert with overriding system value`() {
    assertStatementEquals(
        buildString {
          append("insert into users (id, first_name) ")
          append("overriding system value values (:id, :first_name)")
        },
        insert {
          into("users")
          columns("id", "first_name")
          overridingSystemValue()
          values(":id", ":first_name")
        },
    )
  }

  @Test
  fun `insert with overriding user value from select`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name) ")
          append("overriding user value select first_name from users")
        },
        insert {
          into("users")
          columns("first_name")
          overridingUserValue()
          from {
            select("first_name") {
              from("users")
            }
          }
        },
    )
  }

  @Test
  fun `insert on conflict target columns`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name) values (:first_name) ")
          append("on conflict (first_name) do nothing")
        },
        insert {
          into("users")
          columns("first_name")
          values(":first_name")
          onConflict("first_name") { doNothing() }
        },
    )
  }

  @Test
  fun `insert on conflict target columns with expr`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name) values (:first_name) ")
          append("on conflict (first_name, last_name) do nothing")
        },
        insert {
          into("users")
          columns("first_name")
          values(":first_name")
          onConflict(Expr("first_name"), "last_name") { doNothing() }
        },
    )
  }

  @Test
  fun `insert on conflict target where`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name) values (:first_name) ")
          append("on conflict (first_name) where first_name = :first_name do nothing")
        },
        insert {
          into("users")
          columns("first_name")
          values(":first_name")
          onConflict("first_name") {
            where(eq("first_name"))
            doNothing()
          }
        },
    )
  }

  @Test
  fun `insert on conflict on constraint`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name) values (:first_name) ")
          append("on conflict on constraint users_pkey do nothing")
        },
        insert {
          into("users")
          columns("first_name")
          values(":first_name")
          onConflict {
            onConstraint("users_pkey")
            doNothing()
          }
        },
    )
  }

  @Test
  fun `insert on conflict do update where`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name) values (:first_name) ")
          append("on conflict (first_name) do update set first_name = :first_name ")
          append("where first_name = :first_name")
        },
        insert {
          into("users")
          columns("first_name")
          values(":first_name")
          onConflict("first_name") {
            doUpdate {
              set("first_name", ":first_name")
              where(eq("first_name"))
            }
          }
        },
    )
  }

  @Test
  fun `insert on conflict do select`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name) values (:first_name) ")
          append("on conflict (first_name) do select returning id")
        },
        insert {
          into("users")
          columns("first_name")
          values(":first_name")
          onConflict("first_name") { doSelect() }
          returning("id")
        },
    )
  }

  @Test
  fun `insert on conflict do select for update where`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name) values (:first_name) ")
          append("on conflict (first_name) do select for update ")
          append("where first_name = :first_name returning id")
        },
        insert {
          into("users")
          columns("first_name")
          values(":first_name")
          onConflict("first_name") {
            doSelect {
              forUpdate()
              where(eq("first_name"))
            }
          }
          returning("id")
        },
    )
  }

  @Test
  fun `insert on conflict do select for no key update`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name) values (:first_name) ")
          append("on conflict (first_name) do select for no key update returning id")
        },
        insert {
          into("users")
          columns("first_name")
          values(":first_name")
          onConflict("first_name") { doSelect { forNoKeyUpdate() } }
          returning("id")
        },
    )
  }

  @Test
  fun `insert on conflict do select for share`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name) values (:first_name) ")
          append("on conflict (first_name) do select for share returning id")
        },
        insert {
          into("users")
          columns("first_name")
          values(":first_name")
          onConflict("first_name") { doSelect { forShare() } }
          returning("id")
        },
    )
  }

  @Test
  fun `insert on conflict do select for key share`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name) values (:first_name) ")
          append("on conflict (first_name) do select for key share returning id")
        },
        insert {
          into("users")
          columns("first_name")
          values(":first_name")
          onConflict("first_name") { doSelect { forKeyShare() } }
          returning("id")
        },
    )
  }

  @Test
  fun `insert on conflict on constraint do update`() {
    assertStatementEquals(
        buildString {
          append("insert into users (first_name) values (:first_name) ")
          append("on conflict on constraint users_pkey do update set first_name = :first_name")
        },
        insert {
          into("users")
          columns("first_name")
          onConflict {
            onConstraint("users_pkey")
            doUpdate { set("first_name", ":first_name") }
          }
        },
    )
  }

  @Test
  fun `insert rejects a conflict update or select without a target`() {
    assertFailsWith<IllegalStateException> {
      insert {
        into("users")
        columns("first_name")
        onConflict { doUpdate { set("first_name", ":first_name") } }
      }
          .toStatementString()
    }
    assertFailsWith<IllegalStateException> {
      insert {
        into("users")
        columns("first_name")
        onConflict { doSelect() }
        returning("id")
      }
          .toStatementString()
    }
  }

  @Test
  fun `insert rejects a conflict select without returning`() {
    assertFailsWith<IllegalStateException> {
      insert {
        into("users")
        columns("first_name")
        onConflict("first_name") { doSelect() }
      }
          .toStatementString()
    }
  }

  @Test
  fun `insert rejects overriding with default values`() {
    assertFailsWith<IllegalStateException> {
      insert { into("users").defaultValues().overridingSystemValue() }.toStatementString()
    }
    assertFailsWith<IllegalStateException> {
      insert { into("users").defaultValues().overridingUserValue() }.toStatementString()
    }
  }

  @Test
  fun `values rejects empty rows and rows of different lengths`() {
    assertFailsWith<IllegalArgumentException> { values().toStatementString() }
    assertFailsWith<IllegalArgumentException> { values(1, 2).add(3).toStatementString() }
  }

  @Test
  fun `insert rejects an empty table`() {
    assertFailsWith<IllegalStateException> {
      insert {
        into("")
        columns("first_name")
        values(":first_name")
      }
          .toStatementString()
    }
  }

  @Test
  fun `insert rejects values and a source statement together`() {
    assertFailsWith<IllegalStateException> {
      insert {
        into("users")
        columns("first_name")
        values(":first_name")
        from {
          select("first_name") {
            from("users")
          }
        }
      }
          .toStatementString()
    }
  }
}
