package com.tsv3.mobile

import com.tsv3.mobile.data.network.ApiClient
import com.tsv3.mobile.data.repository.AuthRepository
import kotlinx.coroutines.runBlocking
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthFlowTest {
    private class MemoryJar : CookieJar {
        val store = mutableListOf<Cookie>()
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            cookies.forEach { c -> store.removeAll { it.name == c.name }; store.add(c) }
        }
        override fun loadForRequest(url: HttpUrl) = store.filter { it.matches(url) }
    }

    @Test
    fun `login rotates csrf and sends rotated token`() = runBlocking {
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(200)
            .addHeader("Set-Cookie", "session=abc; Path=/; HttpOnly")
            .setBody("""{"authenticated":false,"username":null,"csrf":"old-token"}"""))
        server.enqueue(MockResponse().setResponseCode(200)
            .addHeader("Set-Cookie", "session=rotated; Path=/; HttpOnly")
            .setBody("""{"ok":true,"username":"tester","csrf":"new-token"}"""))
        server.start()

        val jar = MemoryJar()
        var pushed: String? = null
        val api = ApiClient({ server.url("/").toString().trimEnd('/') }, jar) { pushed }
        val auth = AuthRepository(api, jar) { pushed = it }

        val session = auth.session()
        assertFalse(session.authenticated)
        assertEquals("old-token", auth.csrf)

        val result = auth.login("tester", "password")
        assertTrue(result.getOrNull()?.ok == true)
        assertEquals("new-token", auth.csrf)
        assertEquals("new-token", pushed)
        assertEquals("session", jar.store.first().name)

        // Первый запрос — GET /api/auth/session (заголовка нет), второй — POST /login.
        server.takeRequest(1, java.util.concurrent.TimeUnit.SECONDS)
        val loginRequest = server.takeRequest(1, java.util.concurrent.TimeUnit.SECONDS)
        assertEquals(
            "csrf в POST должен быть токеном из session, полученным до логина",
            "old-token", loginRequest?.getHeader("X-CSRF-Token")
        )
        server.shutdown()
    }
}
