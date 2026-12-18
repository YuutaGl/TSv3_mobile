package com.tsv3.mobile.data.repository

import com.tsv3.mobile.data.network.ApiClient
import com.tsv3.mobile.data.network.ApiException
import okhttp3.CookieJar
import com.tsv3.mobile.data.network.dto.AuthLogin
import com.tsv3.mobile.data.network.dto.AuthSession
import org.json.JSONObject

class AuthRepository(
    private val api: ApiClient,
    private val cookies: CookieJar,
    private val onCsrfChanged: (String?) -> Unit
) {
    @Volatile
    var csrf: String? = null
        private set(value) {
            field = value
            onCsrfChanged(value)
        }

    @Volatile
    var displayName: String? = null
        private set

    suspend fun session(): AuthSession {
        val result = AuthSession.fromJson(api.get("/api/auth/session"))
        csrf = result.csrf
        if (result.displayName != null) displayName = result.displayName
        return result
    }

    suspend fun login(username: String, password: String): Result<AuthLogin> = runCatching {
        if (csrf.isNullOrEmpty()) session()
        val body = JSONObject().put("username", username).put("password", password)
        val result = AuthLogin.fromJson(api.postJson("/api/auth/login", body))
        if (result.ok) {
            csrf = result.csrf
            displayName = result.username
        } else if (result.error == "invalid_csrf") {
            session()
        }
        result
    }.recoverCatching { error ->
        if (error is ApiException && error.code == 400) {
            session()
            val retry = JSONObject().put("username", username).put("password", password)
            AuthLogin.fromJson(api.postJson("/api/auth/login", retry)).also {
                if (it.ok) {
                    csrf = it.csrf
                    displayName = it.username
                }
            }
        } else throw error
    }

    fun logout() {
        (cookies as? com.tsv3.mobile.data.network.PersistentCookieJar)?.clear()
        csrf = null
        displayName = null
    }
}
