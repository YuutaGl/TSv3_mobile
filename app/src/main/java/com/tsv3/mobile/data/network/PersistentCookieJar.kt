package com.tsv3.mobile.data.network

import android.content.Context
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.io.File

/** Cookie сессии выживают перезапуск процесса: иначе каждый вход начинался бы заново.
 *  Формат строки: name<TAB>value<TAB>domain<TAB>path<TAB>expiresEpochMillis. */
class PersistentCookieJar(context: Context) : CookieJar {
    private val file = File(context.applicationContext.filesDir, "cookies.txt")
    private val store = LinkedHashMap<String, MutableList<Cookie>>()

    init {
        runCatching {
            if (file.exists()) {
                file.readLines().filter { it.isNotBlank() }.forEach { line ->
                    val p = line.split('\t', limit = 5)
                    if (p.size != 5) return@forEach
                    val expires = p[4].toLongOrNull() ?: return@forEach
                    val domain = p[2]
                    val cookie = Cookie.Builder()
                        .name(p[0]).value(p[1]).domain(domain).path(p[3])
                        .expiresAt(expires).build()
                    store.getOrPut(domain) { mutableListOf() }.add(cookie)
                }
            }
        }
    }

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        cookies.forEach { cookie ->
            val key = cookie.domain.ifEmpty { url.host }
            val list = store.getOrPut(key) { mutableListOf() }
            list.removeAll { it.name == cookie.name && it.path == cookie.path }
            if (cookie.expiresAt > System.currentTimeMillis()) list.add(cookie)
        }
        flush()
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        store.values.forEach { list -> list.removeAll { it.expiresAt < System.currentTimeMillis() } }
        store.entries.removeIf { it.value.isEmpty() }
        return store.values.flatten().filter { it.matches(url) }
    }

    @Synchronized
    fun clear() {
        store.clear()
        runCatching { file.writeText("") }
    }

    private fun flush() {
        val lines = store.values.flatten().map { c ->
            listOf(c.name, c.value, c.domain, c.path, c.expiresAt.toString()).joinToString("\t")
        }
        runCatching { file.writeText(lines.joinToString("\n")) }
    }
}
