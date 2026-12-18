package com.tsv3.mobile.data.repository

import com.tsv3.mobile.data.network.ApiClient
import com.tsv3.mobile.data.network.dto.MapPoint
import com.tsv3.mobile.data.network.dto.MapPointsResponse
import com.tsv3.mobile.data.network.dto.TicketItem
import org.json.JSONObject
import java.net.URLEncoder

/** Потолок точек за один запрос. Сервер режет сам, но клиент тоже ограничен. */
private const val MAX_POINTS = 800
private const val MAX_QUERY = 200

class TicketsRepository(private val api: ApiClient) {

    suspend fun search(query: String): List<TicketItem> {
        val q = query.trim()
        if (q.length < 2) return emptyList()
        val json = api.get("/api/quick-search?q=${encode(q.take(MAX_QUERY))}")
        val items = json.optJSONArray("items") ?: return emptyList()
        val result = mutableListOf<TicketItem>()
        for (i in 0 until items.length()) {
            runCatching { result.add(TicketItem.fromJson(items.getJSONObject(i))) }
        }
        return result
    }

    suspend fun points(
        west: Double, south: Double, east: Double, north: Double, zoom: Int,
        status: String? = null, category: String? = null, query: String? = null
    ): MapPointsResponse {
        require(west.isFinite() && south.isFinite() && east.isFinite() && north.isFinite()) {
            "Невалидные границы карты"
        }
        require(east > west && north > south) { "Перевёрнутая область карты" }

        val params = mutableListOf(
            "west" to west,
            "south" to south,
            "east" to east,
            "north" to north,
            "zoom" to zoom.coerceIn(1, 22),
            "mode" to "points",
            "limit" to MAX_POINTS
        )
        status?.takeIf { it.isNotBlank() }?.let { params.add("status" to it) }
        category?.takeIf { it.isNotBlank() }?.let { params.add("category" to it) }
        query?.takeIf { it.length >= 2 }?.let { params.add("q" to encode(it.take(MAX_QUERY))) }
        val queryString = params.joinToString("&") { (k, v) ->
            if (v is String) "$k=${encode(v)}" else "$k=$v"
        }
        return MapPointsResponse.fromJson(api.get("/api/map/points?$queryString"))
    }

    /** Детали заявки строятся из точек карты по номеру — отдельного JSON-роута у портала нет. */
    suspend fun pointByNumber(number: String): MapPoint? {
        val clean = number.trim()
        if (clean.isEmpty()) return null
        val response = points(
            west = -180.0, south = -85.0, east = 180.0, north = 85.0,
            zoom = 12, query = clean
        )
        return response.points.firstOrNull { it.number.equals(clean, ignoreCase = true) }
    }

    private companion object {
        fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
    }
}
