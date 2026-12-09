package io.github.duartqx.ddql.jpa

import io.github.duartqx.ddql.sql.DefaultExprStrategy
import io.github.duartqx.ddql.sql.ExprStrategy
import io.github.duartqx.ddql.sql.isIdentifier
import jakarta.persistence.Column
import jakarta.persistence.JoinColumn
import jakarta.persistence.Table
import kotlin.jvm.java
import kotlin.reflect.KClass
import kotlin.reflect.KProperty1
import kotlin.reflect.jvm.javaField
import kotlin.reflect.jvm.javaGetter

/**
 * Resolves an entity class to a table name and a `KProperty1` to a column name.
 *
 * A name comes from `@Table(name)`, `@Column(name)`, or `@JoinColumn(name)` when present, otherwise
 * from the matching naming strategy. Every other value is resolved by [fallback].
 */
public class JpaExprStrategy(
    private val columnNamingStrategy: ColumnNamingStrategy = SnakeCaseColumnNamingStrategy,
    private val tableNamingStrategy: TableNamingStrategy = SnakeCaseTableNamingStrategy,
    private val fallback: ExprStrategy = DefaultExprStrategy,
) : ExprStrategy {
  override fun resolve(value: Any?): String =
      when (value) {
        is KProperty1<*, *> -> columnName(value)
        is KClass<*> -> tableName(value)
        else -> fallback.resolve(value)
      }

  override fun resolveParameter(value: Any?): String? =
      when (value) {
        is KProperty1<*, *> -> ":${columnName(value)}"
        else -> fallback.resolveParameter(value)
      }

  override fun resolveValue(value: Any?): Any? = fallback.resolveValue(value)

  private fun columnName(property: KProperty1<*, *>): String {
    val declared = declaredColumnName(property)
    val name = declared ?: columnNamingStrategy.columnName(property.name)

    require(isIdentifier(name)) { "Invalid column name: $name" }

    return name
  }

  private fun tableName(entity: KClass<*>): String {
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
