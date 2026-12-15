package com.tsv3.mobile.data.config

import android.content.Context

/** Адрес портала. Временный trycloudflare-URL NEVER не шьётся в сборку:
 *  единственное допустимое значение по умолчанию — заглушка FILL. */
class ServerConfigStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val baseUrl: String?
        get() = normalize(prefs.getString(KEY_BASE_URL, null))

    val hasBaseUrl: Boolean
        get() = baseUrl != null

    fun save(rawUrl: String) {
        val normalized = normalize(rawUrl) ?: return
        prefs.edit().putString(KEY_BASE_URL, normalized).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_BASE_URL).apply()
    }

    companion object {
        // FILL: <актуальный https-адрес портала, задаётся в UI при первом запуске>
        const val PLACEHOLDER = "https://example.trycloudflare.com"

        fun normalize(raw: String?): String? {
            var value = raw?.trim()?.replace("\u00a0", "") ?: return null
            while (value.endsWith("/")) value = value.dropLast(1)
            if (value.isEmpty()) return null
            if (!value.startsWith("http://") && !value.startsWith("https://")) {
                value = "https://$value"
            }
            return if (isValid(value)) value else null
        }

        private fun isValid(value: String): Boolean {
            val host = runCatching { java.net.URI(value).host }.getOrNull() ?: return false
            if (host.isEmpty()) return false
            return host.contains('.') || host.equals("localhost", ignoreCase = true)
        }

        private const val PREFS_NAME = "tsv3_server"
        private const val KEY_BASE_URL = "base_url"
    }
}
