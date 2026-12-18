package com.tsv3.mobile.data.network.dto

import org.json.JSONObject

data class AuthSession(
    val authenticated: Boolean,
    val username: String?,
    val displayName: String?,
    val csrf: String
) {
    companion object {
        fun fromJson(json: JSONObject) = AuthSession(
            authenticated = json.optBoolean("authenticated", false),
            username = json.optString("username").takeIf { it.isNotBlank() },
            displayName = json.optString("display_name").takeIf { it.isNotBlank() },
            csrf = json.optString("csrf")
        )
    }
}

data class AuthLogin(
    val ok: Boolean, val username: String?, val csrf: String, val error: String?
) {
    companion object {
        fun fromJson(json: JSONObject) = AuthLogin(
            ok = json.optBoolean("ok", false),
            username = json.optString("username").takeIf { it.isNotBlank() },
            csrf = json.optString("csrf"),
            error = json.optString("error").takeIf { it.isNotBlank() }
        )
    }
}
