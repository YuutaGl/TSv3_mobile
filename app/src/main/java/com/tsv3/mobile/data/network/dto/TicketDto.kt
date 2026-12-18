package com.tsv3.mobile.data.network.dto

import org.json.JSONObject

/** Статусы портала. Цвет и фильтр считаются от строки статуса, а не от id. */
object TicketStatus {
    const val NEW = "Новая"
    const val WORK = "В работе"
    const val DONE = "Выполнено"
    const val OVERDUE = "Просрочено"

    val ALL = listOf(NEW, WORK, DONE, OVERDUE)

    /** Ключ для расцветки бейджа в карточке и на маркере. */
    fun tone(status: String): String = when {
        status.equals(NEW, true) -> "new"
        status.equals(WORK, true) -> "work"
        status.equals(DONE, true) -> "done"
        status.equals(OVERDUE, true) -> "overdue"
        else -> "other"
    }
}

data class TicketItem(
    val number: String,
    val address: String,
    val category: String,
    val status: String,
    val createdAt: String
) {
    val statusTone: String get() = TicketStatus.tone(status)

    companion object {
        fun fromJson(json: JSONObject) = TicketItem(
            number = json.optString("number"),
            address = json.optString("address"),
            category = json.optString("category"),
            status = json.optString("status"),
            createdAt = json.optString("created_at")
        )
    }
}

data class MapPoint(
    val number: String,
    val lat: Double,
    val lon: Double,
    val category: String,
    val status: String,
    val address: String,
    val accuracy: String,
    val accuracyLabel: String,
    val createdAt: String,
    val description: String
) {
    val statusTone: String get() = TicketStatus.tone(status)

    val isUsable: Boolean get() = !lat.isNaN() && !lon.isNaN() &&
            lat in -85.0..85.0 && lon in -180.0..180.0

    companion object {
        fun fromJson(json: JSONObject) = MapPoint(
            number = json.optString("number"),
            lat = json.optDouble("lat", Double.NaN),
            lon = json.optDouble("lon", Double.NaN),
            category = json.optString("category"),
            status = json.optString("status"),
            address = json.optString("address"),
            accuracy = json.optString("accuracy"),
            accuracyLabel = json.optString("accuracy_label"),
            createdAt = json.optString("created_at"),
            description = json.optString("description")
        )
    }
}

/** Ответ /api/map/points: помимо точек несёт границы, число в сайд-баксе и флаг обрезки. */
data class MapPointsResponse(
    val points: List<MapPoint>,
    val totalInView: Int,
    val truncated: Boolean,
    val unmapped: Int,
    val west: Double,
    val south: Double,
    val east: Double,
    val north: Double
) {
    companion object {
        fun fromJson(json: JSONObject): MapPointsResponse {
            val arr = json.optJSONArray("points")
            val points = if (arr == null) emptyList() else
                (0 until arr.length()).mapNotNull { i ->
                    val point = MapPoint.fromJson(arr.getJSONObject(i))
                    if (point.isUsable) point else null
                }
            val bbox = json.optJSONObject("bbox")
            return MapPointsResponse(
                points = points,
                totalInView = json.optInt("total_in_view", points.size),
                truncated = json.optBoolean("truncated", false),
                unmapped = json.optInt("unmapped", 0),
                west = bbox?.optDouble("west", Double.NaN) ?: Double.NaN,
                south = bbox?.optDouble("south", Double.NaN) ?: Double.NaN,
                east = bbox?.optDouble("east", Double.NaN) ?: Double.NaN,
                north = bbox?.optDouble("north", Double.NaN) ?: Double.NaN
            )
        }
    }
}
