package io.github.duartqx.ddql.jpa

import io.github.duartqx.ddql.DdqlConfig
import io.github.duartqx.ddql.delete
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
import io.github.duartqx.ddql.zoo.Feeding
import io.github.duartqx.ddql.zoo.FeedingId
import io.github.duartqx.ddql.zoo.FeedingState
import io.github.duartqx.ddql.zoo.KeeperId
import io.github.duartqx.ddql.zoo.KeeperIdConverter
import io.github.duartqx.ddql.zoo.zooConverters
import jakarta.persistence.AttributeConverter
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.Table
import kotlin.reflect.KClass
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
@Table(name = "rangers_table")
private class Ranger {
  @Id var id: Long = 0
}

private class UppercaseKeeperIdConverter : AttributeConverter<KeeperId, String> {
  override fun convertToDatabaseColumn(attribute: KeeperId): String = attribute.value.uppercase()

  override fun convertToEntityAttribute(dbData: String): KeeperId = KeeperId(dbData)
}

private class LongConverter : AttributeConverter<Long, String> {
  override fun convertToDatabaseColumn(attribute: Long): String = attribute.toString()

  override fun convertToEntityAttribute(dbData: String): Long = dbData.toLong()
}

@Entity
private class Vet(id: KeeperId) {
  @Id val id: KeeperId = id
}

@Table(name = "bad table")
private class InvalidTable {
  var id: Long = 0
}

private class Checkup {
  @JoinColumn(name = "vet_id") var vet: Ranger = Ranger()

  @get:JoinColumn(name = "ranger_id") var ranger: Ranger = Ranger()
}

private class InvalidColumn {
  @Column(name = "bad name") var value: String = ""
}

private class UppercaseColumns : ColumnNamingStrategy {
  override fun columnName(propertyName: String): String = propertyName.uppercase()
}

private class PeopleTable : TableNamingStrategy {
  override fun tableName(entity: KClass<*>): String = "people"
}

class JpaExprStrategyTest {
  @BeforeTest
  fun installJpaStrategy() {
    DdqlConfig.useStrategy(JpaExprStrategy(converters = zooConverters))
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
    assertEquals("ranger_id", Checkup::ranger.column)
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
    assertEquals("rangers_table", Ranger::class.table)
  }

  @Test
  fun `naming strategy is configurable`() {
    val strategy = JpaExprStrategy(UppercaseColumns(), PeopleTable())

    assertEquals("CREATEDAT", strategy.columnName(User::createdAt))
    assertEquals("people", strategy.tableName(User::class))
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
        "select id from users where ((created_at > :since) and (id = :id)) " +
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
    assertEquals(
        "created_at as created",
        Expr(User::createdAt `as` "created").toStatementString(),
    )
  }

  @Test
  fun `property bind names the parameter after the column`() {
    val where = eq(User::fullName.bind("Duarte"))

    assertEquals("user_name = :user_name", where.toStatementString())
    assertEquals(mapOf("user_name" to "Duarte"), where.params)
  }

  @Test
  fun `value resolves through the fallback`() {
    val strategy =
        JpaExprStrategy(
            fallback =
                object : ExprStrategy() {
                  override fun resolve(value: Any?): String = DefaultExprStrategy.resolve(value)

                  override fun resolveValue(value: Any?): Any? = (value as String).uppercase()
                }
        )

    assertEquals("DUARTE", strategy.resolveValue("Duarte"))
  }

  @Test
  fun `property and entity are rejected without a strategy`() {
    assertFailsWith<IllegalStateException> { DefaultExprStrategy.resolve(User::fullName) }
    assertFailsWith<IllegalStateException> { DefaultExprStrategy.resolve(User::class) }
  }

  @Test
  fun `entity binds as its id`() {
    val vet = Ranger().apply { id = 7 }
    val where = eq(alias("c")[Checkup::vet].bind(vet))

    assertEquals("c.vet_id = :c_vet_id", where.toStatementString())
    assertEquals(mapOf("c_vet_id" to 7L), where.params)
  }

  @Test
  fun `enum binds as its name`() {
    val where = eq(User::fullName.bind(FeedingState.SERVED))

    assertEquals("user_name = :user_name", where.toStatementString())
    assertEquals(mapOf("user_name" to "SERVED"), where.params)
  }

  @Test
  fun `value binds through its converter`() {
    val where = eq(User::id.bind(KeeperId("keeper_1")))

    assertEquals("id = :id", where.toStatementString())
    assertEquals(mapOf("id" to "keeper_1"), where.params)
  }

  @Test
  fun `value binds through the first converter of its attribute type`() {
    val strategy =
        JpaExprStrategy(
            converters = listOf(LongConverter(), KeeperIdConverter(), UppercaseKeeperIdConverter())
        )

    assertEquals("keeper_1", strategy.resolveValue(KeeperId("keeper_1")))
  }

  @Test
  fun `entity id binds through its converter`() {
    val where = eq(Checkup::vet.bind(Vet(KeeperId("vet_1"))))

    assertEquals("vet_id = :vet_id", where.toStatementString())
    assertEquals(mapOf("vet_id" to "vet_1"), where.params)
  }

  @Test
  fun `collection binds element by element`() {
    val vets = listOf(Vet(KeeperId("vet_1")), Vet(KeeperId("vet_2")))

    assertEquals(
        mapOf("vet_id" to listOf("vet_1", "vet_2")),
        eq(Checkup::vet.bind(vets)).params,
    )
    assertEquals(
        mapOf("id" to listOf("keeper_1", "keeper_2")),
        eq(User::id.bind(listOf(KeeperId("keeper_1"), KeeperId("keeper_2")))).params,
    )
  }

  @Test
  fun `in binds a list of entities as their ids`() {
    val where = `in`(Checkup::vet.bind(listOf(Vet(KeeperId("vet_1")), Vet(KeeperId("vet_2")))))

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
    val c = alias(Checkup::class, "c")
    val r = alias(Ranger::class, "r")

    assertStatementEquals(
        "select c.vet_id as c_vet_id from checkups as c " +
            "left join rangers_table as r on r.id = c.vet_id",
        select(c[Checkup::vet]) {
          from(c)
          join(left(r) on (r[Ranger::id] eq c[Checkup::vet]))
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
    val a = alias(Ranger::class, "a")

    assertStatementEquals(
        "update users as u set user_name = :user_name from rangers_table as a where a.id = u.id",
        update(u) {
          set(User::fullName, ":user_name")
          from(a)
          where(a[Ranger::id] eq u[User::id])
        },
    )
    assertStatementEquals(
        "delete from users as u using rangers_table as a where a.id = u.id",
        delete(u) {
          using(a)
          where(a[Ranger::id] eq u[User::id])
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
    val t = alias(InvalidTable::class, "t")

    assertFailsWith<IllegalArgumentException> { select { from(t) }.toStatementString() }
  }

  @Test
  fun `result set reads a column as the type of its property`() {
    val f = alias("f")
    val row =
        resultSetOf(
            "f_feeding_id" to "feeding_1",
            "f_state" to "SERVED",
            "f_requested_grams" to 250L,
            "f_note" to null,
        )

    assertEquals(FeedingId("feeding_1"), row.required(f, Feeding::feedingId))
    assertEquals(FeedingState.SERVED, row.required(f, Feeding::state))
    assertEquals(250L, row.required(f, Feeding::requestedGrams))
    assertNull(row.optional(f, Feeding::note))
  }

  @Test
  fun `result set reads a column under the label of its select item`() {
    val feedings = alias("zoo.feedings")
    val label = feedings[Feeding::requestedGrams].label

    assertEquals(250L, resultSetOf(label to 250L).required(feedings, Feeding::requestedGrams))
  }

  @Test
  fun `value reads through the converter of its property type`() {
    val strategy = JpaExprStrategy(converters = listOf(KeeperIdConverter(), LongConverter()))

    assertEquals(250L, strategy.readValue(Feeding::requestedGrams, "250"))
    assertEquals(250L, strategy.readValue(Feeding::servedGrams, "250"))
    assertEquals("oats", strategy.readValue(Feeding::note, "oats"))
  }

  @Test
  fun `result set read rejects a value that does not fit its property`() {
    val f = alias("f")

    assertFailsWith<IllegalStateException> {
      resultSetOf("f_requested_grams" to null).required(f, Feeding::requestedGrams)
    }
    assertFailsWith<ClassCastException> {
      resultSetOf("f_requested_grams" to "250").required(f, Feeding::requestedGrams)
    }
  }

  @Test
  fun `result set reads a null column of a non-null property as null`() {
    val f = alias("f")

    assertNull(resultSetOf("f_feeding_id" to null).optional(f, Feeding::feedingId))
    assertEquals(
        FeedingId("feeding_1"),
        resultSetOf("f_feeding_id" to "feeding_1").optional(f, Feeding::feedingId),
    )
  }

  @Test
  fun `strategies with the same configuration are equal`() {
    assertEquals(
        JpaExprStrategy(converters = listOf(KeeperIdConverter())),
        JpaExprStrategy(converters = listOf(KeeperIdConverter())),
    )
    assertEquals(
        JpaExprStrategy(converters = listOf(KeeperIdConverter())).hashCode(),
        JpaExprStrategy(converters = listOf(KeeperIdConverter())).hashCode(),
    )
    assertEquals(
        JpaExprStrategy(UppercaseColumns(), PeopleTable()),
        JpaExprStrategy(UppercaseColumns(), PeopleTable()),
    )
    assertNotEquals(JpaExprStrategy(converters = listOf(KeeperIdConverter())), JpaExprStrategy())
  }

  @Test
  fun `use strategy keeps the first of equal strategies and rejects a different one`() {
    val first = DdqlConfig.strategy

    DdqlConfig.useStrategy(JpaExprStrategy(converters = zooConverters))

    assertSame(first, DdqlConfig.strategy)
    assertFailsWith<IllegalStateException> { DdqlConfig.useStrategy(JpaExprStrategy()) }
  }
}
