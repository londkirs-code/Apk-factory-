package com.londkirs.barcodia.model

import org.json.JSONObject

enum class ItemSource { SCANNED, CREATED }

data class HistoryItem(
    val id: Long,
    val timestamp: Long,
    val source: ItemSource,
    val type: BarcodeType,
    val text: String,
    val favorite: Boolean = false,
    val note: String = "",
    val ecLevel: String = "",
    val byteCount: Int = 0,
    val isBinary: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("ts", timestamp)
        put("src", source.name)
        put("type", type.name)
        put("text", text)
        put("fav", favorite)
        put("note", note)
        put("ec", ecLevel)
        put("bytes", byteCount)
        put("bin", isBinary)
    }

    companion object {
        fun fromJson(o: JSONObject): HistoryItem? {
            val type = BarcodeType.byName(o.optString("type")) ?: return null
            return HistoryItem(
                id = o.optLong("id"),
                timestamp = o.optLong("ts"),
                source = if (o.optString("src") == ItemSource.CREATED.name) ItemSource.CREATED else ItemSource.SCANNED,
                type = type,
                text = o.optString("text"),
                favorite = o.optBoolean("fav"),
                note = o.optString("note"),
                ecLevel = o.optString("ec"),
                byteCount = o.optInt("bytes"),
                isBinary = o.optBoolean("bin"),
            )
        }
    }
}
