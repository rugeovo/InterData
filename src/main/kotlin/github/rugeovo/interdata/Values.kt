package github.rugeovo.interdata

import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonPrimitive
import com.google.gson.Strictness
import java.math.BigDecimal
import java.util.Locale

internal data class Key(val owner: String, val name: String) {
    init {
        require(valid.matches(name)) { "变量名不合法" }
    }

    companion object {
        val valid = Regex("[a-zA-Z0-9_.:-]{1,128}")
    }
}

internal fun duration(input: String): Long {
    val match = Regex("([1-9][0-9]*)([smhd])").matchEntire(input)
        ?: error("TTL 示例 30s、5m、1h、1d")
    val unit = when (match.groupValues[2]) {
        "s" -> 1000L
        "m" -> 60000L
        "h" -> 3600000L
        else -> 86400000L
    }
    return Math.multiplyExact(match.groupValues[1].toLong(), unit)
}

private val gson = GsonBuilder().setStrictness(Strictness.STRICT).serializeNulls().disableHtmlEscaping().create()

private fun parse(input: String): JsonElement {
    require(input.length <= 65536) { "输入过长" }
    val reader = gson.newJsonReader(input.reader())
    reader.setNestingLimit(64)
    val value = gson.fromJson<JsonElement>(reader, JsonElement::class.java)
    require(value != null && reader.peek() == com.google.gson.stream.JsonToken.END_DOCUMENT) { "JSON 格式错误" }
    return value
}

private fun validate(type: String, element: JsonElement) {
    val p = element as? JsonPrimitive
    val valid = when (type) {
        "string" -> p?.isString == true
        "integer" -> p?.isNumber == true && p.asString.toLongOrNull() != null
        "double" -> p?.isNumber == true && p.asDouble.isFinite()
        "boolean" -> p?.isBoolean == true
        "json" -> element.isJsonObject
        else -> false
    }
    require(valid) { "值不符合类型 $type" }
}

internal data class Stored(val type: String, val body: String, val expires: Long = 0) {
    init {
        require(body.toByteArray().size <= 65536) { "值超过 64 KiB" }
    }

    fun live(now: Long) = expires == 0L || expires > now
    fun ttl(now: Long) = if (expires == 0L) -1L else (expires - now - 1) / 1000 + 1

    fun value(): Any = when (type) {
        "string" -> parse(body).asString
        "integer" -> body.toLong()
        "double" -> body.toDouble()
        "boolean" -> body.toBooleanStrict()
        else -> body
    }

    fun append(raw: String): Stored {
        require(type.startsWith("list<")) { "目标不是列表" }
        val element = type.substring(5, type.lastIndex)
        val array = parse(body).asJsonArray
        array.add(parse(of(element, raw).body))
        // The additional array level must still fit the parser's nesting limit.
        return of(type, gson.toJson(array)).copy(expires = expires)
    }

    companion object {
        private val types = setOf("integer", "string", "double", "boolean", "json")

        fun of(declared: String, raw: String): Stored {
            val type = declared.lowercase(Locale.ROOT)
            require(raw.length <= 65536) { "输入过长" }
            val json = when (type) {
                "string" -> JsonPrimitive(raw)
                "integer" -> JsonPrimitive(raw.toLong())
                "double" -> JsonPrimitive(raw.toDouble().also { require(it.isFinite()) { "非法浮点数" } })
                "boolean" -> JsonPrimitive(raw.toBooleanStrict())
                "json" -> parse(raw).also { validate(type, it) }
                else -> {
                    val element = type.removePrefix("list<").removeSuffix(">")
                    require(type == "list<$element>" && element in types) { "不支持该类型" }
                    parse(raw).also { list ->
                        require(list.isJsonArray) { "需要数组" }
                        list.asJsonArray.forEach { validate(element, it) }
                    }
                }
            }
            return Stored(type, gson.toJson(json))
        }

        fun adjust(old: Stored?, amount: String, subtract: Boolean): Stored {
            val delta = BigDecimal(amount)
            val type = old?.type ?: if (amount.toLongOrNull() != null) "integer" else "double"
            require(type == "integer" || type == "double") { "目标不是数值" }
            val start = old?.body?.toBigDecimal() ?: BigDecimal.ZERO
            require(delta.scale() in -400..400 && delta.precision() <= 400) { "数值超出范围" }
            val result = if (subtract) start - delta else start + delta
            val raw = if (type == "integer") result.longValueExact().toString() else result.toString()
            return of(type, raw).copy(expires = old?.expires ?: 0L)
        }
    }
}
