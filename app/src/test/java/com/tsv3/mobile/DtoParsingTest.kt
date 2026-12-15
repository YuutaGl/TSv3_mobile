package com.tsv3.mobile

import com.tsv3.mobile.data.network.dto.AuthLogin
import com.tsv3.mobile.data.network.dto.AuthSession
import com.tsv3.mobile.data.network.dto.MapPoint
import com.tsv3.mobile.data.network.dto.TicketItem
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DtoParsingTest {
    @Test
    fun `parses live auth session shape`() {
        val s = AuthSession.fromJson(JSONObject("""{"authenticated":false,"username":null,"csrf":"t"}"""))
        assertFalse(s.authenticated)
        assertEquals("t", s.csrf)
    }

    @Test
    fun `parses rotated login response`() {
        val l = AuthLogin.fromJson(JSONObject("""{"ok":true,"username":"tester","csrf":"new"}"""))
        assertTrue(l.ok)
        assertEquals("new", l.csrf)
    }

    @Test
    fun `parses quick search item`() {
        val t = TicketItem.fromJson(JSONObject("""{"number":"T-1","address":"ул. Тестовая","category":"благоустройство","status":"Новая","created_at":"2026-12-15"}"""))
        assertEquals("T-1", t.number)
        assertEquals("Новая", t.status)
    }

    @Test
    fun `parses map point`() {
        val p = MapPoint.fromJson(JSONObject("""{"number":"T-1","lat":50.2839,"lon":57.167,"status":"В работе","address":"ул. Тестовая","accuracy_label":"точно","created_at":"2026-12-15","description":"описание","category":"категория"}"""))
        assertEquals("T-1", p.number)
        assertEquals(50.2839, p.lat, 0.00001)
        assertEquals("В работе", p.status)
    }
}
