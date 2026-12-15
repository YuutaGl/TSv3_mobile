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

    suspend fun session(): AuthSession {
        val result = AuthSession.fromJson(api.get("/api/auth/session"))
        csrf = result.csrf
        return result
    }

    suspend fun login(username: String, password: String): Result<AuthLogin> = runCatching {
        // Перед POST нужен свежий csrf: сессия может быть новая.
        if (csrf.isNullOrEmpty()) session()
        val body = JSONObject()
            .put("username", username)
            .put("password", password)
        val result = AuthLogin.fromJson(api.postJson("/api/auth/login", body))
        if (result.ok) {
            // session.clear() на сервере → старый токен мёртв, берём новый.
            csrf = result.csrf
        } else if (result.error == "invalid_csrf") {
            session()
        }
        result
    }.recoverCatching { error ->
        if (error is ApiException && error.code == 400) {
            session()
            val retry = JSONObject().put("username", username).put("password", password)
            AuthLogin.fromJson(api.postJson("/api/auth/login", retry)).also {
                if (it.ok) csrf = it.csrf
            }
        } else throw error
    }

    fun logout() {
        if (cookies is com.tsv3.mobile.data.network.PersistentCookieJar) {
            cookies.clear()
        }
        csrf = null
    }
}
