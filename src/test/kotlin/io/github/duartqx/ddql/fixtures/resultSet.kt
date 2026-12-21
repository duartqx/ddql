package io.github.duartqx.ddql.fixtures

import jakarta.persistence.AttributeConverter
import java.lang.reflect.Proxy
import java.sql.ResultSet

data class FeedingId(val value: String)

class FeedingIdConverter : AttributeConverter<FeedingId, String> {
  override fun convertToDatabaseColumn(attribute: FeedingId): String = attribute.value

  override fun convertToEntityAttribute(dbData: String): FeedingId = FeedingId(dbData)
}

enum class FeedingState {
  OPEN
}

class Feeding {
  var feedingId: FeedingId = FeedingId("")
  var status: FeedingState = FeedingState.OPEN
  var amount: Long = 0
  var note: String? = null
}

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
