package com.tsv3.mobile

import com.tsv3.mobile.data.network.dto.AuthLogin
import com.tsv3.mobile.data.network.dto.AuthSession
import com.tsv3.mobile.data.network.dto.MapPointsResponse
import com.tsv3.mobile.data.network.dto.TicketItem
import com.tsv3.mobile.data.network.dto.TicketStatus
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
        assertEquals("new", t.statusTone)
    }

    @Test
    fun `status tones map to portal palette`() {
        assertEquals("work", TicketStatus.tone("В работе"))
        assertEquals("done", TicketStatus.tone("Выполнено"))
        assertEquals("overdue", TicketStatus.tone("Просрочено"))
        assertEquals("other", TicketStatus.tone("неизвестно"))
    }

    @Test
    fun `parses map points response and drops broken coordinates`() {
        val json = JSONObject("""
            {"bbox":{"west":50,"south":55,"east":51,"north":56},
             "total_in_view":7,"returned":2,"truncated":true,"unmapped":3,
             "points":[
               {"number":"T-1","lat":50.2839,"lon":57.167,"status":"В работе","address":"ул. Тестовая",
                "accuracy_label":"точно","accuracy":"exact","created_at":"2026-12-15","description":"описание","category":"категория"},
               {"number":"T-2","lat":999,"lon":57.167,"status":"Новая"}
             ]}
        """.trimIndent())
        val response = MapPointsResponse.fromJson(json)
        assertEquals(1, response.points.size)
        assertEquals("T-1", response.points.first().number)
        assertEquals(7, response.totalInView)
        assertTrue(response.truncated)
        assertEquals(3, response.unmapped)
        assertEquals(50.0, response.west, 0.00001)
        assertEquals("описание", response.points.first().description)
    }
}
