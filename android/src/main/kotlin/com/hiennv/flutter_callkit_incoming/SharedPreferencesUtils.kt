package com.hiennv.flutter_callkit_incoming

import android.content.Context
import android.content.SharedPreferences
import com.fasterxml.jackson.core.type.TypeReference


private const val CALLKIT_PREFERENCES_FILE_NAME = "flutter_callkit_incoming"
private var prefs: SharedPreferences? = null
private var editor: SharedPreferences.Editor? = null

private fun initInstance(context: Context) {
    prefs = context.getSharedPreferences(CALLKIT_PREFERENCES_FILE_NAME, Context.MODE_PRIVATE)
    editor = prefs?.edit()
}

fun addBackgroundCallback(context: Context?, pluginHandler: Long, userHandle: Long) {
    putLong(context, "CALLBACK_HANDLE", pluginHandler)
    putLong(context, "CALLBACK_USER_HANDLE", userHandle)
}

fun addCall(context: Context?, data: Data, isAccepted: Boolean = false) {
    val json = getString(context, "ACTIVE_CALLS", "[]")
    val arrayData: ArrayList<Data> = Utils.getGsonInstance()
        .readValue(json, object : TypeReference<ArrayList<Data>>() {})
    val currentData = arrayData.find { it == data }
    if(currentData != null) {
        currentData.isAccepted = isAccepted
    }else {
        data.isAccepted = isAccepted
        arrayData.add(data)
    }
    putString(context, "ACTIVE_CALLS", Utils.getGsonInstance().writeValueAsString(arrayData))
}

fun removeCall(context: Context?, data: Data) {
    val json = getString(context, "ACTIVE_CALLS", "[]")
    val arrayData: ArrayList<Data> = Utils.getGsonInstance()
        .readValue(json, object : TypeReference<ArrayList<Data>>() {})
    arrayData.remove(data)
    putString(context, "ACTIVE_CALLS", Utils.getGsonInstance().writeValueAsString(arrayData))
}

fun removeAllCalls(context: Context?) {
    putString(context, "ACTIVE_CALLS", "[]")
    remove(context, "ACTIVE_CALLS")
}

fun getPluginCallbackHandle(context: Context?): Long? {
    return getLong(context, "CALLBACK_HANDLE", 0L)
}

fun getUserCallback(context: Context?): Long? {
    return getLong(context, "CALLBACK_USER_HANDLE", 0L)
}

fun getDataActiveCalls(context: Context?): ArrayList<Data> {
    val json = getString(context, "ACTIVE_CALLS", "[]")
    return Utils.getGsonInstance()
        .readValue(json, object : TypeReference<ArrayList<Data>>() {})
}

fun getDataActiveCallsForFlutter(context: Context?): ArrayList<Map<String, Any?>> {
    val json = getString(context, "ACTIVE_CALLS", "[]")
    return Utils.getGsonInstance().readValue(json, object : TypeReference<ArrayList<Map<String, Any?>>>() {})
}

fun putLong(context: Context?, key: String, value: Long) {
    if (context == null) return
    initInstance(context)
    editor?.putLong(key, value)
    editor?.commit()
}

fun putString(context: Context?, key: String, value: String?) {
    if (context == null) return
    initInstance(context)
    editor?.putString(key, value)
    editor?.commit()
}

fun getString(context: Context?, key: String, defaultValue: String = ""): String? {
    if (context == null) return null
    initInstance(context)
    return prefs?.getString(key, defaultValue)
}

fun getLong(context: Context?, key: String, defaultValue: Long = 0L): Long? {
    if (context == null) return defaultValue
    initInstance(context)
    return prefs?.getLong(key, defaultValue)
}

fun remove(context: Context?, key: String) {
    if (context == null) return
    initInstance(context)
    editor?.remove(key)
    editor?.commit()
}

fun saveHandle(context: Context?, key: String, handle: Int) {
    if (context == null) return
    initInstance(context)
    editor?.putInt(key, handle)
    editor?.commit()
}

fun getRawHandle(context: Context?, key: String): Int? {
    if (context == null) return null
    initInstance(context)
    return prefs?.getInt(key, 0)
}

// Rings ended before they were shown (App Empire fork).
//
// showCallkitIncoming only queues a broadcast: the ring is saved to ACTIVE_CALLS
// later, when the receiver handles it. An endCall that lands in between used to
// find no active ring and do nothing, and the queued broadcast then showed a ring
// for a call that was already over. endCall now records such an id here, and the
// receiver drops an incoming ring whose id is recorded. Both run on the main
// thread, so one always sees the other.
//
// Entries expire, so an id ended for a ring that never comes is not kept forever.
private const val CANCELLED_INCOMING_KEY = "CANCELLED_INCOMING"
private const val CANCELLED_INCOMING_TTL_MS = 10 * 60 * 1000L

private fun readCancelledIncoming(context: Context?): HashMap<String, Long> {
    val json = getString(context, CANCELLED_INCOMING_KEY, "{}") ?: "{}"
    return try {
        Utils.getGsonInstance().readValue(json, object : TypeReference<HashMap<String, Long>>() {})
    } catch (e: Exception) {
        HashMap()
    }
}

private fun writeCancelledIncoming(context: Context?, ids: Map<String, Long>, now: Long) {
    val fresh = ids.filterValues { now - it < CANCELLED_INCOMING_TTL_MS }
    putString(context, CANCELLED_INCOMING_KEY, Utils.getGsonInstance().writeValueAsString(fresh))
}

/** Remember that the ring [id] ended before it was shown. */
fun addCancelledIncoming(context: Context?, id: String, now: Long = System.currentTimeMillis()) {
    if (id.isEmpty()) return
    val ids = readCancelledIncoming(context)
    ids[id] = now
    writeCancelledIncoming(context, ids, now)
}

/** True, once, when the ring [id] ended before it was shown. */
fun takeCancelledIncoming(context: Context?, id: String, now: Long = System.currentTimeMillis()): Boolean {
    if (id.isEmpty()) return false
    val ids = readCancelledIncoming(context)
    val at = ids.remove(id)
    writeCancelledIncoming(context, ids, now)
    return at != null && now - at < CANCELLED_INCOMING_TTL_MS
}
