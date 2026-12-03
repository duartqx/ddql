package io.github.duartqx.ddql.hibernate

/** Turns a Kotlin property name into a database column name. */
public fun interface ColumnNamingStrategy {
  /** Returns the column name for the given property name. */
  public fun columnName(propertyName: String): String
}

/** Converts camelCase property names into snake_case column names. */
public object SnakeCaseColumnNamingStrategy : ColumnNamingStrategy {
  private val camelHump = Regex("([a-z0-9])([A-Z])")

  override fun columnName(propertyName: String): String =
      propertyName.replace(camelHump, "$1_$2").lowercase()
}
