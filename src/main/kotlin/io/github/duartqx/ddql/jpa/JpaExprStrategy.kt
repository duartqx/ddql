package io.github.duartqx.ddql.jpa

import io.github.duartqx.ddql.sql.DefaultExprStrategy
import io.github.duartqx.ddql.sql.ExprStrategy
import io.github.duartqx.ddql.sql.isIdentifier
import jakarta.persistence.AttributeConverter
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.Table
import kotlin.jvm.java
import kotlin.reflect.KClass
import kotlin.reflect.KProperty1
import kotlin.reflect.full.allSupertypes
import kotlin.reflect.full.isSuperclassOf
import kotlin.reflect.full.memberProperties
import kotlin.reflect.jvm.isAccessible
import kotlin.reflect.jvm.javaField
import kotlin.reflect.jvm.javaGetter
import kotlin.reflect.jvm.jvmErasure

/**
 * Resolves an entity class to a table name and a `KProperty1` to a column name.
 *
 * A name comes from `@Table(name)`, `@Column(name)`, or `@JoinColumn(name)` when present, otherwise
 * from the matching naming strategy. Every other value is resolved by [fallback].
 *
 * A bound value binds through the first of [converters] whose attribute type it is an instance of.
 * An `@Entity` binds as its `@Id` value, an enum as its name, and a collection element by element.
 *
 * Two strategies are equal when their naming strategies, their fallbacks, and the classes of their
 * converters are equal.
 */
public class JpaExprStrategy(
    private val columnNamingStrategy: ColumnNamingStrategy = SnakeCaseColumnNamingStrategy,
    private val tableNamingStrategy: TableNamingStrategy = SnakeCaseTableNamingStrategy,
    private val fallback: ExprStrategy = DefaultExprStrategy,
    converters: List<AttributeConverter<*, *>> = emptyList(),
) : ExprStrategy() {
  private val attributeConverters: List<Pair<KClass<*>, AttributeConverter<*, *>>> =
      converters.map { converter ->
        val attributeType =
            converter::class
                .allSupertypes
                .first { it.classifier == AttributeConverter::class }
                .arguments
                .first()
                .type
                ?.classifier as? KClass<*>

        requireNotNull(attributeType) {
          "Converter ${converter::class.qualifiedName} has no attribute type"
        }

        attributeType to converter
      }

  @JvmSynthetic
  override fun resolve(value: Any?): String =
      when (value) {
        is KProperty1<*, *> -> columnName(value)
        is KClass<*> -> tableName(value)
        else -> fallback.resolve(value)
      }

  @JvmSynthetic
  override fun resolveParameter(value: Any?): String? =
      when (value) {
        is KProperty1<*, *> -> ":${columnName(value)}"
        else -> fallback.resolveParameter(value)
      }

  @JvmSynthetic
  override fun resolveValue(value: Any?): Any? {
    val converter = attributeConverters.firstOrNull { (type, _) -> type.isInstance(value) }?.second
    val entity = value?.let { instance ->
      generateSequence(instance.javaClass) { it.superclass }
          .firstOrNull { it.isAnnotationPresent(Entity::class.java) }
    }

    return when {
      converter != null ->
          (AttributeConverter<*, *>::convertToDatabaseColumn).call(converter, value)
      entity != null -> {
        val id =
            entity.kotlin.memberProperties.singleOrNull {
              it.javaField?.isAnnotationPresent(Id::class.java) == true ||
                  it.javaGetter?.isAnnotationPresent(Id::class.java) == true
            }

        requireNotNull(id) { "Entity ${entity.name} has no single @Id property" }

        id.isAccessible = true
        resolveValue(id.getter.call(value))
      }
      value is Enum<*> -> value.name
      value is Collection<*> -> value.map(::resolveValue)
      else -> fallback.resolveValue(value)
    }
  }

  @PublishedApi
  @JvmSynthetic
  internal fun readValue(property: KProperty1<*, *>, value: Any?): Any? {
    if (value == null) return null
    val type = property.returnType.jvmErasure
    val converter = attributeConverters.firstOrNull { (t, _) -> t.isSuperclassOf(type) }?.second
    return when {
      converter != null ->
          (AttributeConverter<*, *>::convertToEntityAttribute).call(converter, value)
      type.java.isEnum -> type.java.enumConstants.single { (it as Enum<*>).name == value }
      else -> value
    }
  }

  private val converterClasses: List<KClass<*>>
    get() = attributeConverters.map { (_, converter) -> converter::class }

  override fun equals(other: Any?): Boolean =
      other is JpaExprStrategy &&
          columnNamingStrategy == other.columnNamingStrategy &&
          tableNamingStrategy == other.tableNamingStrategy &&
          fallback == other.fallback &&
          converterClasses == other.converterClasses

  override fun hashCode(): Int =
      listOf(columnNamingStrategy, tableNamingStrategy, fallback, converterClasses).hashCode()

  @JvmSynthetic
  internal fun columnName(property: KProperty1<*, *>): String {
    val declared = declaredColumnName(property)
    val name = declared ?: columnNamingStrategy.columnName(property.name)

    require(isIdentifier(name)) { "Invalid column name: $name" }

    return name
  }

  @JvmSynthetic
  internal fun tableName(entity: KClass<*>): String {
    val declared = entity.java.getAnnotation(Table::class.java)?.name?.takeIf(String::isNotEmpty)
    val name = declared ?: tableNamingStrategy.tableName(entity)

    require(isIdentifier(name)) { "Invalid table name: $name" }

    return name
  }

  private fun declaredColumnName(property: KProperty1<*, *>): String? =
      property.javaField?.getAnnotation(Column::class.java)?.name?.takeIf(String::isNotEmpty)
          ?: property.javaGetter
              ?.getAnnotation(Column::class.java)
              ?.name
              ?.takeIf(String::isNotEmpty)
          ?: property.javaField
              ?.getAnnotation(JoinColumn::class.java)
              ?.name
              ?.takeIf(String::isNotEmpty)
          ?: property.javaGetter
              ?.getAnnotation(JoinColumn::class.java)
              ?.name
              ?.takeIf(String::isNotEmpty)
}
