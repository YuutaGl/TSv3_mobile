package com.tsv3.mobile.data.repository

import com.tsv3.mobile.data.network.ApiClient
import com.tsv3.mobile.data.network.dto.MapPoint
import com.tsv3.mobile.data.network.dto.TicketItem
import org.json.JSONObject
import java.net.URLEncoder

class TicketsRepository(private val api: ApiClient) {

    suspend fun search(query: String): List<TicketItem> {
        if (query.length < 2) return emptyList()
        val q = URLEncoder.encode(query, "UTF-8")
        val json = api.get("/api/quick-search?q=$q")
        val items = json.optJSONArray("items") ?: return emptyList()
        return (0 until items.length()).map { i -> TicketItem.fromJson(items.getJSONObject(i)) }
    }

    suspend fun points(
        west: Double, south: Double, east: Double, north: Double, zoom: Int
    ): List<MapPoint> {
        val params = listOf(
            "west" to west, "south" to south, "east" to east, "north" to north
        ).joinToString("&") { (k, v) -> "$k=$v" } + "&zoom=$zoom&mode=points"
        val json = api.get("/api/map/points?$params")
        val arr = json.optJSONArray("points") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val point = MapPoint.fromJson(arr.getJSONObject(i))
            if (point.lat.isNaN() || point.lon.isNaN()) null else point
        }
    }
}
