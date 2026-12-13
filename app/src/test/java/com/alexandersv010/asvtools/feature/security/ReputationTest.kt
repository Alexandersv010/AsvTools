package com.alexandersv010.asvtools.feature.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reputación: identificador, respuestas y control de límites. */
class ReputationTest {

    @Test
    fun `url id is base64 url without padding`() {
        val url = "https://www.example.com/"
        val id = virusTotalUrlId(url)
        assertFalse(id.contains("="))
        assertFalse(id.contains("+"))
        assertFalse(id.contains("/"))
        assertEquals(url, String(java.util.Base64.getUrlDecoder().decode(id)))
    }

    @Test
    fun `url id keeps the query`() {
        val url = "https://ejemplo.com/a?b=c&d=e"
        assertEquals(url, String(java.util.Base64.getUrlDecoder().decode(virusTotalUrlId(url))))
    }

    @Test
    fun `verdict reads the stats and the date`() {
        val json = """
            {
              "data": {
                "attributes": {
                  "last_analysis_stats": {
                    "malicious": 3,
                    "suspicious": 1,
                    "harmless": 60,
                    "undetected": 6,
                    "timeout": 0
                  },
                  "last_analysis_date": 1700000000
                }
              }
            }
        """.trimIndent()
        val verdict = parseVirusTotalVerdict(json)
        assertEquals(3, verdict?.malicious)
        assertEquals(1, verdict?.suspicious)
        assertEquals(70, verdict?.total)
        assertEquals(4, verdict?.flagged)
        assertEquals(1_700_000_000L, verdict?.analysedAt)
    }

    @Test
    fun `verdict without stats is ignored`() {
        assertNull(parseVirusTotalVerdict("{}"))
        assertNull(parseVirusTotalVerdict("no es json"))
        assertNull(parseVirusTotalVerdict("""{"data":{"attributes":{}}}"""))
    }

    @Test
    fun `urlhaus reply marks the url when it is listed`() {
        val found = parseUrlhausUrlReply("""{"query_status":"ok","date_added":"2024-01-02 10:00:00"}""")
        assertTrue(found.malicious)
        assertEquals("2024-01-02 10:00:00", found.dateAdded)

        val clean = parseUrlhausUrlReply("""{"query_status":"no_results"}""")
        assertFalse(clean.malicious)
        assertNull(clean.dateAdded)
    }

    @Test
    fun `four queries per minute are allowed then blocked`() {
        var budget = ReputationBudget()
        val now = 1_000_000L
        assertTrue(budget.allows(now))
        repeat(REPUTATION_PER_MINUTE) { budget = budget.record(now) }
        assertFalse(budget.allows(now))
        assertEquals(0, budget.remaining(now).first)
        assertEquals(
            REPUTATION_PER_DAY - REPUTATION_PER_MINUTE,
            budget.remaining(now).second,
        )
    }

    @Test
    fun `the minute window opens again after a minute`() {
        var budget = ReputationBudget()
        val now = 1_000_000L
        repeat(REPUTATION_PER_MINUTE) { budget = budget.record(now) }
        assertTrue(budget.allows(now + MINUTE_MILLIS))
        assertEquals(REPUTATION_PER_MINUTE, budget.remaining(now + MINUTE_MILLIS).first)
    }

    @Test
    fun `the day limit stops before overriding the free plan`() {
        var budget = ReputationBudget()
        val start = 1_000_000L
        var now = start
        var done = 0
        while (done < REPUTATION_PER_DAY) {
            budget = budget.record(now)
            done += 1
            if (done % REPUTATION_PER_MINUTE == 0) now += MINUTE_MILLIS
        }
        assertFalse(budget.allows(now))
        assertEquals(0, budget.remaining(now).second)
        assertTrue(budget.allows(start + DAY_MILLIS + MINUTE_MILLIS))
    }

    @Test
    fun `remaining never goes below zero`() {
        val budget = ReputationBudget(
            minuteStart = 0L,
            minuteCount = 99,
            dayStart = 0L,
            dayCount = 9_999,
        )
        val (minute, day) = budget.remaining(1_000L)
        assertEquals(0, minute)
        assertEquals(0, day)
    }
}
