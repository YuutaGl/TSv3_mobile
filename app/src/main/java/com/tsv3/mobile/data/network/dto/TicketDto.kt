package com.tsv3.mobile.data.network.dto

import org.json.JSONObject

data class TicketItem(
    val number: String,
    val address: String,
    val category: String,
    val status: String,
    val createdAt: String
) {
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
    val accuracyLabel: String,
    val createdAt: String,
    val description: String
) {
    companion object {
        fun fromJson(json: JSONObject) = MapPoint(
            number = json.optString("number"),
            lat = json.optDouble("lat", Double.NaN),
            lon = json.optDouble("lon", Double.NaN),
            category = json.optString("category"),
            status = json.optString("status"),
            address = json.optString("address"),
            accuracyLabel = json.optString("accuracy_label"),
            createdAt = json.optString("created_at"),
            description = json.optString("description")
        )
    }
}
