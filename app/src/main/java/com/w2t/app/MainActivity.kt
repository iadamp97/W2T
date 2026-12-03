package com.w2t.app

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import androidx.core.app.NotificationManagerCompat

class MainActivity : Activity() {

    private lateinit var root: LinearLayout
    private lateinit var permBox: LinearLayout
    private lateinit var botStatus: TextView
    private lateinit var tgBox: LinearLayout
    private lateinit var mapBox: LinearLayout
    private lateinit var logView: TextView

    private val dp get() = resources.displayMetrics.density
    private fun px(v: Int) = (v * dp).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Engine.start(this)

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16), px(12), px(16), px(40))
        }
        setContentView(ScrollView(this).apply { addView(root) })

        // ---------- 1. Permissions ----------
        header("1. Permission")
        permBox = vbox(); root.addView(permBox)

        // ---------- 2. Bot ----------
        header("2. Telegram Bot")
        note("Telegram ma @BotFather kholo → /newbot → je token male te ahiya paste karo.")
        val tokenEdit = EditText(this).apply {
            hint = "123456:ABC-DEF..."
            setText(Store.botToken)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            isSingleLine = true
        }
        root.addView(tokenEdit)
        botStatus = note("")
        root.addView(button("Save ane Check") {
            Store.botToken = tokenEdit.text.toString()
            botStatus.text = "Check thay che…"
            bg {
                val r = Telegram.getMe(Store.botToken)
                ui {
                    botStatus.text = if (r.ok) "✅ Bot jodayo: @" + r.json!!.getJSONObject("result").optString("username")
                    else "❌ " + r.error
                }
            }
        })

        // ---------- 3. Telegram groups ----------
        header("3. Telegram groups")
        note("Bot ne darek Telegram group ma add karo ane ADMIN banavo. Pachhi 24 kalak ni andar niche nu button dabavo. Group na dekhay to te group ma /start@TamaroBot lakhi ne pharithi dabavo.")
        root.addView(button("🔍 Groups shodho") {
            bg {
                val (found, err) = Telegram.findGroups(Store.botToken)
                found.forEach { (id, title) -> Store.putTgGroup(id, title) }
                ui {
                    toastLine(if (err.isNotEmpty()) "❌ $err" else "${found.size} group malya")
                    refresh()
                }
            }
        })
        tgBox = vbox(); root.addView(tgBox)

        // ---------- 4. Mapping ----------
        header("4. WhatsApp group → Telegram group")
        note("WhatsApp group ma message aave etle te aape-aap ahiya dekhashe. Darek WA group mate kya Telegram group ma moklvu te tick karo.\n⚠️ WhatsApp ma aa groups MUTE na karta.")
        root.addView(button("🔄 List refresh karo") { refresh() })
        mapBox = vbox(); root.addView(mapBox)

        // ---------- 5. Options ----------
        header("5. Options")
        note("Photo, video, document, voice skip thay che. Media sathe lakhan (caption) hoy to fakt te lakhan jaay che.")
        root.addView(CheckBox(this).apply {
            text = "Message upar mokalnar nu naam lakhvu"
            isChecked = Store.showSender
            setOnCheckedChangeListener { _, c -> Store.showSender = c }
        })
        root.addView(button("✉️ Badha Telegram groups ma Test message moklo") {
            Store.tgGroups().keys.forEach { Engine.sendTest(it) }
            toastLine("Test message line ma che…")
        })

        // ---------- 6. Log ----------
        header("6. Log")
        root.addView(button("🔄 Log refresh") { logView.text = Store.logText() })
        logView = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            textSize = 11f
            setTextIsSelectable(true)
        }
        root.addView(logView)
    }

    override fun onResume() {
        super.onResume()
        if (notifAccess()) {
            NotificationListenerService.requestRebind(ComponentName(this, WaListenerService::class.java))
        }
        refresh()
    }

    // ------------------------------------------------------------------
    private fun notifAccess() = NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)

    private fun batteryOk() =
        (getSystemService(POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(packageName)

    private fun refresh() {
        // Permissions
        permBox.removeAllViews()
        permRow("Notification vaanchvani permission", notifAccess()) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        permRow("Battery optimization OFF (24x7 chalva mate)", batteryOk()) {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        }

        // Telegram groups
        val tg = Store.tgGroups()
        tgBox.removeAllViews()
        if (tg.isEmpty()) tgBox.addView(note("Haju koi group nathi.", add = false))
        tg.forEach { (id, title) ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(TextView(this).apply {
                text = "📢 $title"
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(small("Kadho") { Store.removeTgGroup(id); refresh() })
            tgBox.addView(row)
        }

        // Mapping
        mapBox.removeAllViews()
        val wa = Store.waGroups()
        if (wa.isEmpty()) mapBox.addView(note("Haju koi WhatsApp group nathi malyo. Notification permission aapo ane group ma message aavva do.", add = false))
        for (name in wa) {
            val card = vbox().apply {
                setPadding(px(12), px(10), px(12), px(10))
                background = GradientDrawable().apply { setColor(Color.parseColor("#F1F5F4")); setCornerRadius(px(10).toFloat()) }
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(8) }
            }
            val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            top.addView(TextView(this).apply {
                text = "📱 $name"
                setTypeface(typeface, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            top.addView(Switch(this).apply {
                isChecked = Store.isEnabled(name)
                setOnCheckedChangeListener { _, c -> Store.setEnabled(name, c) }
            })
            card.addView(top)
            val targets = Store.targets(name)
            if (tg.isEmpty()) card.addView(note("Pehla Telegram groups shodho (upar).", add = false))
            tg.forEach { (id, title) ->
                card.addView(CheckBox(this).apply {
                    text = "→ $title"
                    isChecked = id in targets
                    setOnCheckedChangeListener { _, c -> Store.setTarget(name, id, c) }
                })
            }
            card.addView(small("List mathi kadho") { Store.removeWaGroup(name); refresh() })
            mapBox.addView(card)
        }

        logView.text = Store.logText()
    }

    // ---------- UI helpers ----------
    private fun header(t: String) = root.addView(TextView(this).apply {
        text = t; textSize = 18f; setTypeface(typeface, Typeface.BOLD)
        setPadding(0, px(22), 0, px(6))
    })

    private fun note(t: String, add: Boolean = true): TextView {
        val v = TextView(this).apply { text = t; textSize = 13f; setTextColor(Color.DKGRAY); setPadding(0, px(2), 0, px(4)) }
        if (add) root.addView(v)
        return v
    }

    private fun toastLine(t: String) = android.widget.Toast.makeText(this, t, android.widget.Toast.LENGTH_SHORT).show()

    private fun vbox() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun button(t: String, onClick: () -> Unit) = Button(this).apply {
        text = t; isAllCaps = false; setOnClickListener { onClick() }
    }

    private fun small(t: String, onClick: () -> Unit) = Button(this, null, android.R.attr.borderlessButtonStyle).apply {
        text = t; isAllCaps = false; textSize = 12f; setOnClickListener { onClick() }
    }

    private fun permRow(label: String, ok: Boolean, fix: () -> Unit) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(TextView(this).apply {
            text = (if (ok) "✅ " else "❌ ") + label
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        if (!ok) row.addView(small("Aapo") { fix() })
        permBox.addView(row)
    }

    private fun bg(block: () -> Unit) = Thread { block() }.start()
    private fun ui(block: () -> Unit) = runOnUiThread { block() }
}
