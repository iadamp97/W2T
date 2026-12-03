package com.w2t.app

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Badhi setting fakt aa phone ma (SharedPreferences) save thay che. Koi server nathi.
 */
object Store {
    private lateinit var prefs: SharedPreferences
    private val lock = Any()

    fun init(ctx: Context) {
        synchronized(lock) {
            if (!::prefs.isInitialized) {
                prefs = ctx.applicationContext.getSharedPreferences("w2t", Context.MODE_PRIVATE)
            }
        }
    }

    // ---------- Bot token ----------
    var botToken: String
        get() = prefs.getString("botToken", "") ?: ""
        set(v) { prefs.edit().putString("botToken", v.trim()).apply() }

    // ---------- Options ----------
    /** Message upar mokalnar nu naam lakhvu ke nahi. Default: nahi (jem WhatsApp ma aavyo tem j). */
    var showSender: Boolean
        get() = prefs.getBoolean("showSender", false)
        set(v) { prefs.edit().putBoolean("showSender", v).apply() }

    // ---------- Telegram groups (id -> title) ----------
    fun tgGroups(): Map<Long, String> = synchronized(lock) {
        val o = obj("tgGroups")
        o.keys().asSequence().associate { it.toLong() to o.getString(it) }
    }

    fun putTgGroup(id: Long, title: String) = synchronized(lock) {
        val o = obj("tgGroups"); o.put(id.toString(), title); save("tgGroups", o)
    }

    fun removeTgGroup(id: Long) = synchronized(lock) {
        val o = obj("tgGroups"); o.remove(id.toString()); save("tgGroups", o)
        val m = obj("maps")
        for (k in m.keys().asSequence().toList()) {
            val arr = m.getJSONArray(k)
            val keep = JSONArray()
            for (i in 0 until arr.length()) if (arr.getLong(i) != id) keep.put(arr.getLong(i))
            m.put(k, keep)
        }
        save("maps", m)
    }

    /** Telegram group supergroup bane tyare tenu ID badlay che; mapping ma navu ID muki daiye. */
    fun migrateTgGroup(oldId: Long, newId: Long) = synchronized(lock) {
        val o = obj("tgGroups")
        val title = o.optString(oldId.toString(), "Group")
        o.remove(oldId.toString()); o.put(newId.toString(), title); save("tgGroups", o)
        val m = obj("maps")
        for (k in m.keys().asSequence().toList()) {
            val arr = m.getJSONArray(k)
            val out = JSONArray()
            for (i in 0 until arr.length()) out.put(if (arr.getLong(i) == oldId) newId else arr.getLong(i))
            m.put(k, out)
        }
        save("maps", m)
    }

    // ---------- WhatsApp groups jene notification aavya (name -> lastSeen) ----------
    fun waGroups(): List<String> = synchronized(lock) {
        val o = obj("waGroups")
        o.keys().asSequence().toList().sortedByDescending { o.optLong(it) }
    }

    fun touchWaGroup(name: String) = synchronized(lock) {
        val o = obj("waGroups"); o.put(name, System.currentTimeMillis()); save("waGroups", o)
    }

    fun removeWaGroup(name: String) = synchronized(lock) {
        val o = obj("waGroups"); o.remove(name); save("waGroups", o)
        val m = obj("maps"); m.remove(name); save("maps", m)
        val e = obj("enabled"); e.remove(name); save("enabled", e)
    }

    // ---------- Mapping: WA group -> Telegram group IDs ----------
    fun targets(waName: String): List<Long> = synchronized(lock) {
        val arr = obj("maps").optJSONArray(waName) ?: return emptyList()
        (0 until arr.length()).map { arr.getLong(it) }
    }

    fun setTarget(waName: String, tgId: Long, on: Boolean) = synchronized(lock) {
        val m = obj("maps")
        val cur = targets(waName).toMutableSet()
        if (on) cur.add(tgId) else cur.remove(tgId)
        m.put(waName, JSONArray(cur.toList())); save("maps", m)
    }

    fun isEnabled(waName: String): Boolean = obj("enabled").optBoolean(waName, true)

    fun setEnabled(waName: String, on: Boolean) = synchronized(lock) {
        val e = obj("enabled"); e.put(waName, on); save("enabled", e)
    }

    /** Aa WA group na message kya kya moklva (OFF hoy to khali list). */
    fun activeTargets(waName: String): List<Long> =
        if (isEnabled(waName)) targets(waName) else emptyList()

    // ---------- Log ----------
    private val logLines = ArrayDeque<String>()
    private val fmt = SimpleDateFormat("dd/MM HH:mm:ss", Locale.US)

    private fun loadLog() {
        if (logLines.isEmpty()) {
            prefs.getString("log", "")?.split('\n')?.filter { it.isNotBlank() }?.forEach { logLines.addLast(it) }
        }
    }

    fun log(msg: String) {
        synchronized(logLines) {
            loadLog()
            logLines.addLast("${fmt.format(Date())}  $msg")
            while (logLines.size > 150) logLines.removeFirst()
            prefs.edit().putString("log", logLines.joinToString("\n")).apply()
        }
        android.util.Log.i("W2T", msg)
    }

    /** Navu sauthi upar */
    fun logText(): String = synchronized(logLines) {
        loadLog()
        logLines.reversed().joinToString("\n")
    }

    // ---------- helpers ----------
    private fun obj(key: String): JSONObject =
        try { JSONObject(prefs.getString(key, "{}") ?: "{}") } catch (e: Exception) { JSONObject() }

    private fun save(key: String, o: JSONObject) { prefs.edit().putString(key, o.toString()).apply() }
}
