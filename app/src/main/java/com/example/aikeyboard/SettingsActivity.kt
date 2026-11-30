package com.example.aikeyboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.inputmethod.InputMethodManager
import android.widget.*

class SettingsActivity : Activity() {

    private val apps = linkedMapOf(
        "com.whatsapp" to "WhatsApp",
        "com.whatsapp.w4b" to "WhatsApp Business",
        "org.telegram.messenger" to "Telegram",
        "com.facebook.orca" to "Messenger",
        "com.google.android.apps.messaging" to "Google Messages",
        "com.instagram.android" to "Instagram"
    )

    private fun px(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun label(t: String) = TextView(this).apply {
        text = t; textSize = 13f; setTextColor(Color.DKGRAY); setPadding(0, px(16), 0, px(4))
    }

    private fun field(hint: String, value: String, pw: Boolean = false) = EditText(this).apply {
        this.hint = hint; setText(value); setSingleLine(!hint.startsWith("About"))
        if (pw) inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
    }

    private fun btn(t: String, f: () -> Unit) = Button(this).apply { text = t; setOnClickListener { f() } }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val p = Prefs(this)

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(px(20), px(24), px(20), px(40)) }
        setContentView(ScrollView(this).apply { addView(col) })

        col.addView(TextView(this).apply { text = "AI Keyboard"; textSize = 26f; setTextColor(Color.BLACK) })

        col.addView(label("Step 1 — Turn the keyboard on"))
        col.addView(btn("Enable keyboard") { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) })
        col.addView(btn("Switch to AI Keyboard") {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        })

        col.addView(label("Step 2 — AI connection"))
        val server = field("Server URL (use your own backend in production)", p.baseUrl)
        val key = field("API key (only for testing)", p.apiKey, pw = true)
        val model = field("Model", p.model)
        col.addView(server); col.addView(key); col.addView(model)

        col.addView(label("Auto-reply"))
        col.addView(btn("Grant notification access") { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) })
        val persona = field("About me / how to reply (e.g. 'I'm Francis, a developer. Say I'll call back.')", p.persona)
        col.addView(persona)

        val toneRg = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        Tone.values().forEach { t -> toneRg.addView(RadioButton(this).apply { text = t.label; id = 100 + t.ordinal; isChecked = t == p.autoTone }) }
        col.addView(label("Auto-reply tone")); col.addView(toneRg)

        val lenRg = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        Length.values().forEach { l -> lenRg.addView(RadioButton(this).apply { text = l.label; id = 200 + l.ordinal; isChecked = l == p.autoLength }) }
        col.addView(label("Auto-reply length")); col.addView(lenRg)

        col.addView(label("Reply automatically in these apps (1-on-1 chats only)"))
        val checks = apps.map { (pkg, name) ->
            CheckBox(this).apply { text = name; isChecked = pkg in p.autoPackages; tag = pkg }.also { col.addView(it) }
        }

        col.addView(btn("Save") {
            p.baseUrl = server.text.toString().trim()
            p.apiKey = key.text.toString().trim()
            p.model = model.text.toString().trim()
            p.persona = persona.text.toString().trim()
            p.autoTone = Tone.values()[(toneRg.checkedRadioButtonId - 100).coerceAtLeast(0)]
            p.autoLength = Length.values()[(lenRg.checkedRadioButtonId - 200).coerceAtLeast(0)]
            p.autoPackages = checks.filter { it.isChecked }.map { it.tag as String }.toSet()
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
        })
    }
}
