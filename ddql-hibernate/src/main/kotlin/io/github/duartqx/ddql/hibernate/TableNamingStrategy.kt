package io.github.duartqx.ddql.hibernate

import kotlin.reflect.KClass

/** Turns an entity class into a database table name. */
public fun interface TableNamingStrategy {
  /** Returns the table name for the given entity class. */
  public fun tableName(entity: KClass<*>): String
}

/** Converts the entity class name into a pluralized snake_case table name. */
public object SnakeCaseTableNamingStrategy : TableNamingStrategy {
  private val camelHump = Regex("([a-z0-9])([A-Z])")

  override fun tableName(entity: KClass<*>): String {
    val simpleName = requireNotNull(entity.simpleName) { "Entity class needs a simple name" }
    val snakeCase = simpleName.replace(camelHump, "$1_$2").lowercase()

    return pluralize(snakeCase)
  }

  private fun pluralize(name: String): String =
      when {
        name.length > 1 && name.endsWith("y") && name[name.length - 2] !in "aeiou" ->
            name.dropLast(1) + "ies"
        name.endsWith("s") ||
            name.endsWith("x") ||
            name.endsWith("z") ||
            name.endsWith("ch") ||
            name.endsWith("sh") -> name + "es"
        else -> name + "s"
      }
}
