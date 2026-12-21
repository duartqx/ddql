package io.github.duartqx.ddql.fixtures

import jakarta.persistence.AttributeConverter
import java.lang.reflect.Proxy
import java.sql.ResultSet

data class PaymentId(val value: String)

class PaymentIdConverter : AttributeConverter<PaymentId, String> {
  override fun convertToDatabaseColumn(attribute: PaymentId): String = attribute.value

  override fun convertToEntityAttribute(dbData: String): PaymentId = PaymentId(dbData)
}

enum class PaymentStatus {
  PAID
}

class Payment {
  var paymentId: PaymentId = PaymentId("")
  var status: PaymentStatus = PaymentStatus.PAID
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
