package io.github.duartqx.ddql.jpa

import io.github.duartqx.ddql.DdqlConfig
import io.github.duartqx.ddql.delete
import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.insert
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.DefaultExprStrategy
import io.github.duartqx.ddql.sql.Expr
import io.github.duartqx.ddql.sql.ExprStrategy
import io.github.duartqx.ddql.sql.alias
import io.github.duartqx.ddql.sql.bind
import io.github.duartqx.ddql.sql.eq
import io.github.duartqx.ddql.sql.`in`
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
private class Merchant(id: TypeId) {
  @Id val id: TypeId = id
}

private enum class Status {
  PAID
}

@Table(name = "bad table")
private class InvalidTable {
  var id: Long = 0
}

private class Invoice {
  @JoinColumn(name = "merchant_id") var merchant: Account = Account()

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
    assertEquals("created_at", DdqlConfig.strategy.resolve(User::createdAt))
  }

  @Test
  fun `property resolves to its column annotation`() {
    assertEquals("user_name", DdqlConfig.strategy.resolve(User::fullName))
  }

  @Test
  fun `property resolves to its join column annotation`() {
    assertEquals("merchant_id", DdqlConfig.strategy.resolve(Invoice::merchant))
    assertEquals("account_id", DdqlConfig.strategy.resolve(Invoice::account))
  }

  @Test
  fun `join column property binds a parameter named after its column`() {
    assertEquals(
        "insert into invoices (merchant_id) values (:merchant_id)",
        stmt {
          insert {
            into(Invoice::class)
            columns(Invoice::merchant)
            values(Invoice::merchant)
          }
        },
    )
  }

  @Test
  fun `entity resolves to a pluralized snake case table`() {
    assertEquals("users", DdqlConfig.strategy.resolve(User::class))
    assertEquals("user_profiles", DdqlConfig.strategy.resolve(UserProfile::class))
  }

  @Test
  fun `entity resolves to its table annotation`() {
    assertEquals("accounts_table", DdqlConfig.strategy.resolve(Account::class))
  }

  @Test
  fun `naming strategy is configurable`() {
    DdqlConfig.strategy = JpaExprStrategy(ColumnNamingStrategy { name -> name.uppercase() })

    assertEquals("CREATEDAT", DdqlConfig.strategy.resolve(User::createdAt))
  }

  @Test
  fun `invalid column name is rejected`() {
    assertFailsWith<IllegalArgumentException> { DdqlConfig.strategy.resolve(InvalidColumn::value) }
  }

  @Test
  fun `invalid table name is rejected`() {
    assertFailsWith<IllegalArgumentException> { DdqlConfig.strategy.resolve(InvalidTable::class) }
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
    val merchant = Account().apply { id = 7 }
    val where = eq(alias("pt")[Invoice::merchant].bind(merchant))

    assertEquals("pt.merchant_id = :pt_merchant_id", where.toStatementString())
    assertEquals(mapOf("pt_merchant_id" to 7L), where.params)
  }

  @Test
  fun `enum binds as its name`() {
    val where = eq(User::fullName.bind(Status.PAID))

    assertEquals("user_name = :user_name", where.toStatementString())
    assertEquals(mapOf("user_name" to "PAID"), where.params)
  }

  @Test
  fun `value binds through its converter`() {
    DdqlConfig.strategy = JpaExprStrategy(converters = listOf(TypeIdConverter()))

    val where = eq(User::id.bind(TypeId("acct_1")))

    assertEquals("id = :id", where.toStatementString())
    assertEquals(mapOf("id" to "acct_1"), where.params)
  }

  @Test
  fun `value binds through the first converter of its attribute type`() {
    DdqlConfig.strategy =
        JpaExprStrategy(
            converters = listOf(LongConverter(), TypeIdConverter(), UppercaseTypeIdConverter())
        )

    assertEquals(mapOf("id" to "acct_1"), eq(User::id.bind(TypeId("acct_1"))).params)
  }

  @Test
  fun `entity id binds through its converter`() {
    DdqlConfig.strategy = JpaExprStrategy(converters = listOf(TypeIdConverter()))

    val where = eq(Invoice::merchant.bind(Merchant(TypeId("merchant_1"))))

    assertEquals("merchant_id = :merchant_id", where.toStatementString())
    assertEquals(mapOf("merchant_id" to "merchant_1"), where.params)
  }

  @Test
  fun `collection binds element by element`() {
    DdqlConfig.strategy = JpaExprStrategy(converters = listOf(TypeIdConverter()))

    val merchants = listOf(Merchant(TypeId("merchant_1")), Merchant(TypeId("merchant_2")))

    assertEquals(
        mapOf("merchant_id" to listOf("merchant_1", "merchant_2")),
        eq(Invoice::merchant.bind(merchants)).params,
    )
    assertEquals(
        mapOf("id" to listOf("acct_1", "acct_2")),
        eq(User::id.bind(listOf(TypeId("acct_1"), TypeId("acct_2")))).params,
    )
  }

  @Test
  fun `in binds a list of entities as their ids`() {
    DdqlConfig.strategy = JpaExprStrategy(converters = listOf(TypeIdConverter()))

    val where =
        `in`(
            Invoice::merchant.bind(
                listOf(Merchant(TypeId("merchant_1")), Merchant(TypeId("merchant_2")))
            )
        )

    assertStatementEquals("merchant_id in (:merchant_id_in)", where)
    assertEquals(mapOf("merchant_id_in" to listOf("merchant_1", "merchant_2")), where.params)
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
}
