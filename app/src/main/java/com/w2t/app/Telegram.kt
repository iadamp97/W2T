package com.w2t.app

import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Telegram Bot API (official). Tamaru Telegram account nahi, fakt Bot vaprai che. */
object Telegram {
    const val MAX_TEXT = 4096

    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.MINUTES)
        .writeTimeout(10, TimeUnit.MINUTES)
        .build()

    class Result(
        val ok: Boolean,
        val json: JSONObject?,
        val error: String,
        val retryAfterSec: Int = 0,
        val migrateTo: Long = 0,
        val httpCode: Int = 0
    )

    private fun url(token: String, method: String) = "https://api.telegram.org/bot$token/$method"

    private fun call(token: String, method: String, body: RequestBody): Result {
        if (token.isBlank()) return Result(false, null, "Bot token nathi nakhyo")
        return try {
            http.newCall(Request.Builder().url(url(token, method)).post(body).build()).execute().use { r ->
                val txt = r.body?.string() ?: ""
                val j = try { JSONObject(txt) } catch (e: Exception) { null }
                if (j != null && j.optBoolean("ok")) {
                    Result(true, j, "", httpCode = r.code)
                } else {
                    val p = j?.optJSONObject("parameters")
                    Result(
                        false, j,
                        j?.optString("description") ?: "HTTP ${r.code}",
                        retryAfterSec = p?.optInt("retry_after") ?: 0,
                        migrateTo = p?.optLong("migrate_to_chat_id") ?: 0L,
                        httpCode = r.code
                    )
                }
            }
        } catch (e: Exception) {
            Result(false, null, "Network: ${e.message}")
        }
    }

    fun getMe(token: String): Result = call(token, "getMe", FormBody.Builder().build())

    /** Bot je groups ma add thayo che te shodhe (chhella 24 kalak na updates mathi). */
    fun findGroups(token: String): Pair<Map<Long, String>, String> {
        val body = FormBody.Builder()
            .add("allowed_updates", "[\"message\",\"my_chat_member\",\"channel_post\"]")
            .add("timeout", "0")
            .build()
        val r = call(token, "getUpdates", body)
        if (!r.ok) return emptyMap<Long, String>() to r.error
        val out = LinkedHashMap<Long, String>()
        val arr = r.json!!.optJSONArray("result") ?: return out to ""
        for (i in 0 until arr.length()) {
            val u = arr.getJSONObject(i)
            for (k in listOf("message", "my_chat_member", "channel_post", "edited_message")) {
                val chat = u.optJSONObject(k)?.optJSONObject("chat") ?: continue
                val type = chat.optString("type")
                if (type == "group" || type == "supergroup" || type == "channel") {
                    out[chat.getLong("id")] = chat.optString("title", chat.getLong("id").toString())
                }
                // Group -> supergroup thay tyare navu ID
                val mig = u.optJSONObject(k)?.optLong("migrate_to_chat_id") ?: 0L
                if (mig != 0L) { out.remove(chat.getLong("id")); out[mig] = chat.optString("title", "Group") }
            }
        }
        return out to ""
    }

    fun sendText(token: String, chatId: Long, html: String, asHtml: Boolean = true): Result {
        val b = FormBody.Builder()
            .add("chat_id", chatId.toString())
            .add("text", html)
        if (asHtml) b.add("parse_mode", "HTML")
        return call(token, "sendMessage", b.build())
    }
}
