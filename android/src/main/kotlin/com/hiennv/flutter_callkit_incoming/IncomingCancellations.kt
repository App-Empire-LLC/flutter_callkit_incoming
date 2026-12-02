package com.hiennv.flutter_callkit_incoming

/**
 * Rings that were ended, by id, with when (App Empire fork).
 *
 * `showCallkitIncoming` only queues a broadcast, and the ring is saved to
 * ACTIVE_CALLS later, when the receiver handles it. More than one show for the
 * same id can be queued at once. So every `endCall` records its id here, whether
 * or not the ring is showing yet, and the receiver drops every incoming ring
 * whose id is recorded, for as long as the record lasts. A ring id belongs to one
 * call, so a call that has ended never needs to ring again.
 *
 * Pure: the caller loads and stores [ids]. Entries older than [ttlMs] are
 * ignored and pruned.
 */
class IncomingCancellations(
    val ids: MutableMap<String, Long>,
    private val ttlMs: Long = TTL_MS,
) {
    /** Record that the ring [id] ended. */
    fun cancel(id: String, now: Long) {
        prune(now)
        if (id.isNotEmpty()) ids[id] = now
    }

    /** True while the ring [id] is recorded as ended. Doesn't consume it. */
    fun isCancelled(id: String, now: Long): Boolean {
        prune(now)
        return id.isNotEmpty() && ids.containsKey(id)
    }

    private fun prune(now: Long) {
        ids.entries.removeAll { now - it.value >= ttlMs }
    }

    companion object {
        const val TTL_MS = 10 * 60 * 1000L
    }
}
