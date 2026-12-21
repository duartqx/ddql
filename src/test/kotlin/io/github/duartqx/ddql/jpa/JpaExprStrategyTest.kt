package io.github.duartqx.ddql.jpa

import io.github.duartqx.ddql.DdqlConfig
import io.github.duartqx.ddql.delete
import io.github.duartqx.ddql.fixtures.Feeding
import io.github.duartqx.ddql.fixtures.FeedingId
import io.github.duartqx.ddql.fixtures.FeedingIdConverter
import io.github.duartqx.ddql.fixtures.FeedingState
import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.fixtures.resultSetOf
import io.github.duartqx.ddql.insert
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.As.`as`
import io.github.duartqx.ddql.sql.DefaultExprStrategy
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.Expr
import io.github.duartqx.ddql.sql.ExprStrategy
import io.github.duartqx.ddql.sql.alias
import io.github.duartqx.ddql.sql.bind
import io.github.duartqx.ddql.sql.eq
import io.github.duartqx.ddql.sql.`in`
import io.github.duartqx.ddql.sql.left
import io.github.duartqx.ddql.sql.table
import io.github.duartqx.ddql.stmt
import io.github.duartqx.ddql.update
import jakarta.persistence.AttributeConverter
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.Table
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

private class User {
  var id: Long = 0

  var createdAt: String = ""

  @Column(name = "user_name") var fullName: String = ""
}

private class UserProfile {
  var id: Long = 0
}

@Entity
@Table(name = "accounts_table")
private class Account {
  @Id var id: Long = 0
}

private data class TypeId(val value: String)

private class TypeIdConverter : AttributeConverter<TypeId, String> {
  override fun convertToDatabaseColumn(attribute: TypeId): String = attribute.value

  override fun convertToEntityAttribute(dbData: String): TypeId = TypeId(dbData)
}

private class UppercaseTypeIdConverter : AttributeConverter<TypeId, String> {
  override fun convertToDatabaseColumn(attribute: TypeId): String = attribute.value.uppercase()

  override fun convertToEntityAttribute(dbData: String): TypeId = TypeId(dbData)
}

private class LongConverter : AttributeConverter<Long, String> {
  override fun convertToDatabaseColumn(attribute: Long): String = attribute.toString()

  override fun convertToEntityAttribute(dbData: String): Long = dbData.toLong()
}

@Entity
private class Vet(id: TypeId) {
  @Id val id: TypeId = id
}

private enum class Status {
  OPEN
}

@Table(name = "bad table")
private class InvalidTable {
  var id: Long = 0
}

private class Checkup {
  @JoinColumn(name = "vet_id") var vet: Account = Account()

  @get:JoinColumn(name = "account_id") var account: Account = Account()
}

private class InvalidColumn {
  @Column(name = "bad name") var value: String = ""
}

class JpaExprStrategyTest {
  private val default = DdqlConfig.strategy

  @BeforeTest
  fun installJpaStrategy() {
    DdqlConfig.strategy = JpaExprStrategy()
  }

  @AfterTest
  fun restoreDefaultStrategy() {
    DdqlConfig.strategy = default
  }

  @Test
  fun `property resolves to a snake case column`() {
    assertEquals("created_at", User::createdAt.column)
  }

  @Test
  fun `property resolves to its column annotation`() {
    assertEquals("user_name", User::fullName.column)
  }

  @Test
  fun `property resolves to its join column annotation`() {
    assertEquals("vet_id", Checkup::vet.column)
    assertEquals("account_id", Checkup::account.column)
  }

  @Test
  fun `join column property binds a parameter named after its column`() {
    assertEquals(
        "insert into checkups (vet_id) values (:vet_id)",
        stmt {
          insert {
            into(Checkup::class)
            columns(Checkup::vet)
            values(Checkup::vet)
          }
        },
    )
  }

  @Test
  fun `entity resolves to a pluralized snake case table`() {
    assertEquals("users", User::class.table)
    assertEquals("user_profiles", UserProfile::class.table)
  }

  @Test
  fun `entity resolves to its table annotation`() {
    assertEquals("accounts_table", Account::class.table)
  }

  @Test
  fun `naming strategy is configurable`() {
    DdqlConfig.strategy = JpaExprStrategy(ColumnNamingStrategy { name -> name.uppercase() })

    assertEquals("CREATEDAT", User::createdAt.column)
  }

  @Test
  fun `invalid column name is rejected`() {
    assertFailsWith<IllegalArgumentException> { InvalidColumn::value.column }
  }

  @Test
  fun `invalid table name is rejected`() {
    assertFailsWith<IllegalArgumentException> { InvalidTable::class.table }
  }

  @Test
  fun `properties compose with the dsl`() {
    assertStatementEquals(
        "select id from users where (created_at > :since and id = :id) " +
            "order by created_at asc limit 10",
        select(User::id) {
          from(User::class)
          where((User::createdAt gt ":since") and (User::id eq ":id"))
          orderBy { asc(User::createdAt) }
          limit(10)
        },
    )
  }

  @Test
  fun `entities compose with from update and delete`() {
    assertStatementEquals(
        "update users set user_name = :user_name where id = :id",
        update(User::class) {
          set(User::fullName, ":user_name")
          where(User::id eq ":id")
        },
    )

    assertStatementEquals(
        "delete from users where id = :id",
        delete(User::class) { where(User::id eq ":id") },
    )
  }

  @Test
  fun `property operators render sql`() {
    assertEquals("id != :id", (User::id neq ":id").toStatementString())
    assertEquals("id >= :id", (User::id gte ":id").toStatementString())
    assertEquals("id < :id", (User::id lt ":id").toStatementString())
    assertEquals("id <= :id", (User::id lte ":id").toStatementString())
    assertEquals("id in (:ids)", (User::id `in` ":ids").toStatementString())
    assertEquals("id is null", User::id.isNull().toStatementString())
    assertEquals("id is not null", User::id.isNotNull().toStatementString())
    assertEquals("id is distinct from :id", (User::id isDistinctFrom ":id").toStatementString())
    assertEquals(
        "id is not distinct from :id",
        (User::id isNotDistinctFrom ":id").toStatementString(),
    )
    assertEquals("created_at as created", Expr(User::createdAt `as` "created").toStatementString())
  }

  @Test
  fun `property bind names the parameter after the column`() {
    val where = eq(User::fullName.bind("Duarte"))

    assertEquals("user_name = :user_name", where.toStatementString())
    assertEquals(mapOf("user_name" to "Duarte"), where.params)
  }

  @Test
  fun `property bind resolves the value through the fallback`() {
    DdqlConfig.strategy =
        JpaExprStrategy(
            fallback =
                object : ExprStrategy() {
                  override fun resolve(value: Any?): String = DefaultExprStrategy.resolve(value)

                  override fun resolveValue(value: Any?): Any? = (value as String).uppercase()
                }
        )

    assertEquals(mapOf("user_name" to "DUARTE"), eq(User::fullName.bind("Duarte")).params)
  }

  @Test
  fun `entity binds as its id`() {
    val vet = Account().apply { id = 7 }
    val where = eq(alias("pt")[Checkup::vet].bind(vet))

    assertEquals("pt.vet_id = :pt_vet_id", where.toStatementString())
    assertEquals(mapOf("pt_vet_id" to 7L), where.params)
  }

  @Test
  fun `enum binds as its name`() {
    val where = eq(User::fullName.bind(Status.OPEN))

    assertEquals("user_name = :user_name", where.toStatementString())
    assertEquals(mapOf("user_name" to "OPEN"), where.params)
  }

  @Test
  fun `value binds through its converter`() {
    DdqlConfig.strategy = JpaExprStrategy(converters = listOf(TypeIdConverter()))

    val where = eq(User::id.bind(TypeId("keeper_1")))

    assertEquals("id = :id", where.toStatementString())
    assertEquals(mapOf("id" to "keeper_1"), where.params)
  }

  @Test
  fun `value binds through the first converter of its attribute type`() {
    DdqlConfig.strategy =
        JpaExprStrategy(
            converters = listOf(LongConverter(), TypeIdConverter(), UppercaseTypeIdConverter())
        )

    assertEquals(mapOf("id" to "keeper_1"), eq(User::id.bind(TypeId("keeper_1"))).params)
  }

  @Test
  fun `entity id binds through its converter`() {
    DdqlConfig.strategy = JpaExprStrategy(converters = listOf(TypeIdConverter()))

    val where = eq(Checkup::vet.bind(Vet(TypeId("vet_1"))))

    assertEquals("vet_id = :vet_id", where.toStatementString())
    assertEquals(mapOf("vet_id" to "vet_1"), where.params)
  }

  @Test
  fun `collection binds element by element`() {
    DdqlConfig.strategy = JpaExprStrategy(converters = listOf(TypeIdConverter()))

    val vets = listOf(Vet(TypeId("vet_1")), Vet(TypeId("vet_2")))

    assertEquals(
        mapOf("vet_id" to listOf("vet_1", "vet_2")),
        eq(Checkup::vet.bind(vets)).params,
    )
    assertEquals(
        mapOf("id" to listOf("keeper_1", "keeper_2")),
        eq(User::id.bind(listOf(TypeId("keeper_1"), TypeId("keeper_2")))).params,
    )
  }

  @Test
  fun `in binds a list of entities as their ids`() {
    DdqlConfig.strategy = JpaExprStrategy(converters = listOf(TypeIdConverter()))

    val where =
        `in`(
            Checkup::vet.bind(
                listOf(Vet(TypeId("vet_1")), Vet(TypeId("vet_2")))
            )
        )

    assertStatementEquals("vet_id in (:vet_id_in)", where)
    assertEquals(mapOf("vet_id_in" to listOf("vet_1", "vet_2")), where.params)
  }

  @Test
  fun `property bind takes an explicit parameter name`() {
    assertEquals("id = :user_id", eq(User::id.bind("user_id", 1)).toStatementString())
  }

  @Test
  fun `alias qualifies a property`() {
    assertEquals("c.id", alias("c")[User::id].toStatementString())
  }

  @Test
  fun `properties work in group by returning columns and values`() {
    assertStatementEquals(
        "select created_at, count(*) from users group by created_at",
        select(User::createdAt, "count(*)") {
          from(User::class)
          groupBy(User::createdAt)
        },
    )

    assertEquals(
        "insert into users (created_at, user_name) values (:created_at, :user_name) returning id",
        stmt {
          insert {
            into(User::class)
            columns(User::createdAt, User::fullName)
            values(User::createdAt, User::fullName)
            returning(User::id)
          }
        },
    )
  }

  @Test
  fun `bound alias names its table as a from and join target`() {
    val i = alias(Checkup::class, "i")
    val a = alias(Account::class, "a")

    assertStatementEquals(
        "select i.vet_id as i_vet_id from checkups as i " +
            "left join accounts_table as a on a.id = i.vet_id",
        select(i[Checkup::vet]) {
          from(i)
          join(left(a) on (a[Account::id] eq i[Checkup::vet]))
        },
    )
  }

  @Test
  fun `bound alias renders its name as an as operand`() {
    val u = alias(User::class, "u")

    assertStatementEquals("select * from people as u", select { from("people" `as` u) })
    assertEquals("u as v", (u `as` "v").toStatementString())
  }

  @Test
  fun `bound alias names its table as a dml target`() {
    val u = alias(User::class, "u")
    val a = alias(Account::class, "a")

    assertStatementEquals(
        "update users as u set user_name = :user_name from accounts_table as a where a.id = u.id",
        update(u) {
          set(User::fullName, ":user_name")
          from(a)
          where(a[Account::id] eq u[User::id])
        },
    )
    assertStatementEquals(
        "delete from users as u using accounts_table as a where a.id = u.id",
        delete(u) {
          using(a)
          where(a[Account::id] eq u[User::id])
        },
    )
    assertEquals(
        "insert into users as u (user_name) values (:user_name)",
        stmt {
          insert {
            into(u)
            columns(User::fullName)
            values(User::fullName)
          }
        },
    )
    assertStatementEquals("table users", table(u))
  }

  @Test
  fun `bound alias resolves its table when it renders`() {
    val u = alias(User::class, "u")
    DdqlConfig.strategy = JpaExprStrategy(tableNamingStrategy = { "people" })

    assertStatementEquals("select * from people as u", select { from(u) })
  }

  @Test
  fun `result set reads a column as the type of its property`() {
    DdqlConfig.strategy = JpaExprStrategy(converters = listOf(FeedingIdConverter()))
    val p = alias("p")
    val row =
        resultSetOf(
            "p_feeding_id" to "feeding_1",
            "p_status" to "OPEN",
            "p_amount" to 250L,
            "p_note" to null,
        )

    assertEquals(FeedingId("feeding_1"), row.required(p, Feeding::feedingId))
    assertEquals(FeedingState.OPEN, row.required(p, Feeding::status))
    assertEquals(250L, row.required(p, Feeding::amount))
    assertNull(row.optional(p, Feeding::note))
  }

  @Test
  fun `result set read rejects a value that does not fit its property`() {
    val p = alias("p")

    assertFailsWith<IllegalStateException> {
      resultSetOf("p_amount" to null).required(p, Feeding::amount)
    }
    assertFailsWith<ClassCastException> {
      resultSetOf("p_amount" to "250").required(p, Feeding::amount)
    }
  }

  @Test
  fun `result set reads a null column of a non-null property as null`() {
    DdqlConfig.strategy = JpaExprStrategy(converters = listOf(FeedingIdConverter()))
    val p = alias("p")

    assertNull(resultSetOf("p_feeding_id" to null).optional(p, Feeding::feedingId))
    assertEquals(
        FeedingId("feeding_1"),
        resultSetOf("p_feeding_id" to "feeding_1").optional(p, Feeding::feedingId),
    )
  }

  @Test
  fun `strategies with the same configuration are equal`() {
    assertEquals(
        JpaExprStrategy(converters = listOf(FeedingIdConverter())),
        JpaExprStrategy(converters = listOf(FeedingIdConverter())),
    )
    assertEquals(
        JpaExprStrategy(converters = listOf(FeedingIdConverter())).hashCode(),
        JpaExprStrategy(converters = listOf(FeedingIdConverter())).hashCode(),
    )
    assertNotEquals(JpaExprStrategy(converters = listOf(FeedingIdConverter())), JpaExprStrategy())
  }

  @Test
  fun `use strategy keeps the first of equal strategies and rejects a different one`() {
    val first = JpaExprStrategy(converters = listOf(FeedingIdConverter()))

    DdqlConfig.useStrategy(first)
    DdqlConfig.useStrategy(JpaExprStrategy(converters = listOf(FeedingIdConverter())))

    assertSame(first, DdqlConfig.strategy)
    assertFailsWith<IllegalStateException> { DdqlConfig.useStrategy(JpaExprStrategy()) }
  }
}
