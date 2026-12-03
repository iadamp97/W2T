package com.w2t.app

import android.graphics.Typeface
import android.text.Spanned
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan

/**
 * WhatsApp nu formatting (*bold*, _italic_, ~strike~, ```mono```, `code`)
 * Telegram HTML ma badle che, jethi message jem WhatsApp ma dekhay tem j Telegram ma dekhay.
 */
object WaFormat {

    /** Notification no text kyarek styled (Spanned) hoy che: tene pachho WhatsApp markers ma badlo. */
    fun spannedToMarkers(cs: CharSequence?): String {
        if (cs == null) return ""
        if (cs !is Spanned) return cs.toString()
        val spans = cs.getSpans(0, cs.length, Any::class.java)
        if (spans.isEmpty()) return cs.toString()
        val opens = HashMap<Int, StringBuilder>()
        val closes = HashMap<Int, StringBuilder>()
        for (sp in spans) {
            val mark = when {
                sp is StyleSpan && sp.style == Typeface.BOLD -> "*"
                sp is StyleSpan && sp.style == Typeface.ITALIC -> "_"
                sp is StyleSpan && sp.style == Typeface.BOLD_ITALIC -> "*_"
                sp is StrikethroughSpan -> "~"
                sp is TypefaceSpan && sp.family == "monospace" -> "```"
                else -> null
            } ?: continue
            val s = cs.getSpanStart(sp); val e = cs.getSpanEnd(sp)
            if (s < 0 || e <= s) continue
            opens.getOrPut(s) { StringBuilder() }.append(mark)
            closes.getOrPut(e) { StringBuilder() }.insert(0, mark.reversed())
        }
        val out = StringBuilder()
        for (i in 0..cs.length) {
            closes[i]?.let { out.append(it) }
            opens[i]?.let { out.append(it) }
            if (i < cs.length) out.append(cs[i])
        }
        return out.toString()
    }

    fun escape(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private val PRE = Regex("```([\\s\\S]+?)```")
    private val CODE = Regex("`([^`\\n]+)`")
    private val BOLD = Regex("(?<![\\w*])\\*(?![\\s*])([^*\\n]+?)(?<!\\s)\\*(?![\\w*])")
    private val ITAL = Regex("(?<![\\w_])_(?![\\s_])([^_\\n]+?)(?<!\\s)_(?![\\w_])")
    private val STRK = Regex("(?<![\\w~])~(?![\\s~])([^~\\n]+?)(?<!\\s)~(?![\\w~])")

    /** WhatsApp text -> Telegram HTML */
    fun toTelegramHtml(waText: String): String {
        var t = escape(waText)
        // Code blocks ne pehla bajue muko jethi te ni andar formatting na badlay
        val keep = ArrayList<String>()
        t = PRE.replace(t) { keep.add("<pre>${it.groupValues[1]}</pre>"); "\u0000${keep.size - 1}\u0000" }
        t = CODE.replace(t) { keep.add("<code>${it.groupValues[1]}</code>"); "\u0000${keep.size - 1}\u0000" }
        t = BOLD.replace(t) { "<b>${it.groupValues[1]}</b>" }
        t = ITAL.replace(t) { "<i>${it.groupValues[1]}</i>" }
        t = STRK.replace(t) { "<s>${it.groupValues[1]}</s>" }
        t = Regex("\u0000(\\d+)\u0000").replace(t) { keep[it.groupValues[1].toInt()] }
        return t
    }
}
