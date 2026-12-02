package com.hiennv.flutter_callkit_incoming

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A ring that was ended never shows again, however many shows for it are still
 * queued (App Empire fork).
 */
class IncomingCancellationsTest {
    private val id = "6b2d4a8e-1f3c-8a5b-9c7d-0e1f2a3b4c5d"

    @Test
    fun endedBeforeAnyShow_dropsEveryQueuedShowForThatId() {
        val c = IncomingCancellations(HashMap())
        c.cancel(id, now = 1_000)
        // Two shows were queued before endCall, from the foreground and the
        // background handler. Both arrive after it.
        assertTrue(c.isCancelled(id, now = 1_100))
        assertTrue(c.isCancelled(id, now = 1_200))
    }

    @Test
    fun endedWhileOneShowIsActive_dropsTheShowStillQueued() {
        val c = IncomingCancellations(HashMap())
        // The first show arrived and is ringing: not cancelled then.
        assertFalse(c.isCancelled(id, now = 1_000))
        // endCall runs while it rings, and records the id all the same.
        c.cancel(id, now = 1_100)
        // The second show for the same ring arrives late.
        assertTrue(c.isCancelled(id, now = 1_200))
    }

    @Test
    fun otherRingsAreUnaffected() {
        val c = IncomingCancellations(HashMap())
        c.cancel(id, now = 1_000)
        assertFalse(c.isCancelled("another-ring", now = 1_100))
    }

    @Test
    fun aRecordExpires_andIsPruned() {
        val c = IncomingCancellations(HashMap(), ttlMs = 500)
        c.cancel(id, now = 1_000)
        assertTrue(c.isCancelled(id, now = 1_499))
        assertFalse(c.isCancelled(id, now = 1_500))
        assertEquals(emptyMap<String, Long>(), c.ids)
    }

    @Test
    fun anEmptyIdIsNeverRecorded() {
        val c = IncomingCancellations(HashMap())
        c.cancel("", now = 1_000)
        assertFalse(c.isCancelled("", now = 1_100))
        assertEquals(emptyMap<String, Long>(), c.ids)
    }
}
