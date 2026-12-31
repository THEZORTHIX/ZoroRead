package com.zororead.app.data.notify

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks per-room last-read timestamps (for unread badges) and deduplication
 * state for background notifications.
 */
class ChatReadStateStore(context: Context) {
    private val prefs = context.getSharedPreferences("zororead_read_state", Context.MODE_PRIVATE)

    private val _lastReadByRoom = MutableStateFlow(loadLastReadMap())
    val lastReadByRoom: StateFlow<Map<String, Long>> = _lastReadByRoom.asStateFlow()

    private fun loadLastReadMap(): Map<String, Long> {
        val out = mutableMapOf<String, Long>()
        prefs.all.forEach { (k, v) ->
            if (k.startsWith(PREFIX_ROOM) && v is Long) {
                out[k.removePrefix(PREFIX_ROOM)] = v
            }
        }
        return out
    }

    fun getLastRead(roomId: String): Long = _lastReadByRoom.value[roomId] ?: 0L

    fun markRoomRead(roomId: String, timestampMs: Long = System.currentTimeMillis()) {
        val current = _lastReadByRoom.value[roomId] ?: 0L
        val nextTs = maxOf(current, timestampMs)
        if (nextTs == current) return
        prefs.edit().putLong(PREFIX_ROOM + roomId, nextTs).apply()
        _lastReadByRoom.value = _lastReadByRoom.value + (roomId to nextTs)
    }

    fun getLastNotifiedMsgAt(): Long {
        val saved = prefs.getLong(KEY_LAST_MSG_AT, 0L)
        if (saved == 0L) {
            val now = System.currentTimeMillis()
            prefs.edit().putLong(KEY_LAST_MSG_AT, now).apply()
            return now
        }
        return saved
    }

    fun setLastNotifiedMsgAt(ts: Long) {
        if (ts > prefs.getLong(KEY_LAST_MSG_AT, 0L)) {
            prefs.edit().putLong(KEY_LAST_MSG_AT, ts).apply()
        }
    }

    fun wasFollowNotified(followId: String): Boolean {
        val set = prefs.getStringSet(KEY_NOTIFIED_FOLLOWS, emptySet()).orEmpty()
        return set.contains(followId)
    }

    fun markFollowNotified(followId: String) {
        val cur = prefs.getStringSet(KEY_NOTIFIED_FOLLOWS, emptySet()).orEmpty().toMutableSet()
        cur.add(followId)
        val trimmed = cur.toList().takeLast(80).toSet()
        prefs.edit().putStringSet(KEY_NOTIFIED_FOLLOWS, trimmed).apply()
    }

    fun wasDropNotified(dropId: String): Boolean {
        val set = prefs.getStringSet(KEY_NOTIFIED_DROPS, emptySet()).orEmpty()
        return set.contains(dropId)
    }

    fun markDropNotified(dropId: String) {
        val cur = prefs.getStringSet(KEY_NOTIFIED_DROPS, emptySet()).orEmpty().toMutableSet()
        cur.add(dropId)
        val trimmed = cur.toList().takeLast(80).toSet()
        prefs.edit().putStringSet(KEY_NOTIFIED_DROPS, trimmed).apply()
    }

    companion object {
        private const val PREFIX_ROOM = "room_"
        private const val KEY_LAST_MSG_AT = "last_notified_msg_at"
        private const val KEY_NOTIFIED_FOLLOWS = "notified_follows"
        private const val KEY_NOTIFIED_DROPS = "notified_drops"
    }
}
