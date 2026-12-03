package com.w2t.app

import android.content.Context
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue

/**
 * W2T: WhatsApp group na TEXT message Telegram groups ma mokle che.
 *  - Photo / video / document / voice / sticker: SKIP
 *  - Media sathe caption (lakhan) hoy to fakt te lakhan text tarike jaay
 */
object Engine {
    private var started = false
    private var startTime = 0L

    private val worker = Executors.newSingleThreadExecutor()
    private val seen = LinkedHashMap<String, Long>()
    private val queue = LinkedBlockingQueue<Pair<Long, Pair<String, String>>>()  // chatId -> (html, plain)

    @Synchronized
    fun start(ctx: Context) {
        Store.init(ctx)
        if (started) return
        started = true
        startTime = System.currentTimeMillis()
        Thread({ senderLoop() }, "tg-sender").start()
        Store.log("▶️ W2T chalu thayu")
    }

    fun onMessage(group: String?, sender: String?, text: CharSequence?, timestamp: Long) {
        if (group == null) return                       // personal chat: kai nahi
        val styled = WaFormat.spannedToMarkers(text)
        worker.execute {
            try { handle(group, sender, styled, timestamp) } catch (e: Throwable) { Store.log("⚠️ Error: ${e.message}") }
        }
    }

    private fun handle(group: String, sender: String?, raw: String, timestamp: Long) {
        val key = "$group|$sender|$timestamp|${raw.hashCode()}"
        if (seen.containsKey(key)) return
        seen[key] = System.currentTimeMillis()
        if (seen.size > 3000) { val iter = seen.keys.iterator(); repeat(1000) { iter.next(); iter.remove() } }

        // App chalu thai te pehla na juna message nahi
        if (timestamp in 1L until startTime - 30_000L) return

        Store.touchWaGroup(group)
        val targets = Store.activeTargets(group)
        if (targets.isEmpty()) return

        val text = textOnly(raw)
        if (text == null) {
            Store.log("⏭️ [$group] media skip")
            return
        }
        val head = if (Store.showSender && !sender.isNullOrBlank()) "<b>${WaFormat.escape(sender)}</b>\n" else ""
        val plainHead = if (Store.showSender && !sender.isNullOrBlank()) "$sender\n" else ""
        val html = head + WaFormat.toTelegramHtml(text)
        for (t in targets) queue.put(t to (html to plainHead + text))
        Store.log("💬 [$group] → ${targets.size} TG group")
    }

    private val MEDIA_EMOJI = listOf("📷", "🎥", "📹", "🎤", "🎙", "🎵", "🎧", "📄", "👾", "🏷", "📍", "👤", "📊", "🚫")
    private val GENERIC = setOf(
        "photo", "video", "voice message", "audio", "gif", "sticker", "document", "video message", "video note",
        "ફોટો", "વિડિયો", "વીડિયો", "વૉઇસ સંદેશ", "વોઇસ મેસેજ", "ઓડિયો", "સ્ટીકર", "દસ્તાવેજ",
        "फ़ोटो", "फोटो", "वीडियो", "वॉइस मैसेज", "वॉइस मेसेज", "ऑडियो", "स्टिकर", "दस्तावेज़"
    )

    /** Sado text hoy to te j. Media hoy to caption (jo hoy) nahi to null (skip). */
    private fun textOnly(raw: String): String? {
        val t = raw.trim()
        if (t.isEmpty()) return null
        if (t.lowercase() in GENERIC) return null
        val e = MEDIA_EMOJI.firstOrNull { t.startsWith(it) } ?: return t
        // Voice, audio, document, location, contact, poll, deleted: kai nahi moklvu
        if (e != "📷" && e != "🎥" && e != "📹" && e != "👾") return null
        val cap = t.removePrefix(e).removePrefix("️").trim()
            .replace(Regex("\\s*\\(\\d+:\\d+\\)\\s*$"), "")
        return if (cap.isBlank() || cap.lowercase() in GENERIC) null else cap
    }

    // ---------------- Telegram ma moklvu ----------------
    fun sendTest(chatId: Long) { queue.put(chatId to ("✅ <b>W2T</b> test message" to "W2T test")) }

    private fun senderLoop() {
        while (true) {
            val (chatId, msg) = queue.take()
            try { send(chatId, msg.first, msg.second) } catch (e: Throwable) { Store.log("⚠️ Send error: ${e.message}") }
            Thread.sleep(1200)
        }
    }

    private fun send(chatIdStart: Long, html: String, plain: String) {
        val token = Store.botToken
        var chatId = chatIdStart
        val parts: List<Pair<String, Boolean>> =
            if (html.length <= Telegram.MAX_TEXT) listOf(html to true)
            else plain.chunked(Telegram.MAX_TEXT).map { it to false }

        for ((part, asHtml) in parts) {
            var useHtml = asHtml
            var body = part
            var last = Telegram.Result(false, null, "?")
            for (attempt in 1..6) {
                last = Telegram.sendText(token, chatId, body, useHtml)
                if (last.ok) break
                when {
                    last.migrateTo != 0L -> { Store.migrateTgGroup(chatId, last.migrateTo); chatId = last.migrateTo }
                    last.retryAfterSec > 0 -> Thread.sleep(last.retryAfterSec * 1000L + 500)
                    last.httpCode == 400 && useHtml -> { useHtml = false; body = plain.take(Telegram.MAX_TEXT) }
                    last.httpCode in 400..499 -> break
                    else -> Thread.sleep(5000L * attempt)
                }
            }
            if (!last.ok) Store.log("❌ Moklayu nahi: ${last.error}")
            if (parts.size > 1) Thread.sleep(1000)
        }
    }
}
