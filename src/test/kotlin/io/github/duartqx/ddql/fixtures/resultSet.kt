package io.github.duartqx.ddql.fixtures

import java.lang.reflect.Proxy
import java.sql.ResultSet

fun resultSetOf(vararg columns: Pair<String, Any?>): ResultSet {
  val values = mapOf(*columns)

  return Proxy.newProxyInstance(
      ResultSet::class.java.classLoader,
      arrayOf(ResultSet::class.java),
  ) { _, method, args ->
    val label = args?.singleOrNull()
    check(method.name == "getObject" && label is String) { "Unsupported call: ${method.name}" }
    require(label in values) { "No column labeled $label" }
    values[label]
  } as ResultSet
}
