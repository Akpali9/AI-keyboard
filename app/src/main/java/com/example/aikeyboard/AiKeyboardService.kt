package com.example.aikeyboard

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AiKeyboardService : InputMethodService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var prefs: Prefs

    private var tone = Tone.PROFESSIONAL
    private var length = Length.MEDIUM
    private var shift = false
    private var lastOriginal: String? = null

    private lateinit var status: TextView
    private lateinit var autoChip: TextView
    private val letterKeys = mutableListOf<Button>()
    private val toneChips = mutableMapOf<Tone, TextView>()
    private val lengthChips = mutableMapOf<Length, TextView>()

    private val BG = Color.parseColor("#14161B")
    private val KEY = Color.parseColor("#262A33")
    private val ACCENT = Color.parseColor("#6C8CFF")

    private fun px(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun shape(color: Int, radius: Int = 8) = GradientDrawable().apply {
        setColor(color); cornerRadius = px(radius).toFloat()
    }

    private fun chip(label: String, onClick: () -> Unit) = TextView(this).apply {
        text = label
        setTextColor(Color.WHITE)
        textSize = 12f
        setPadding(px(12), px(6), px(12), px(6))
        background = shape(KEY, 16)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(px(3), px(3), px(3), px(3)) }
        setOnClickListener { onClick() }
    }

    private fun select(v: TextView, on: Boolean) { v.background = shape(if (on) ACCENT else KEY, 16) }

    private fun key(label: String, weight: Float = 1f, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setTextColor(Color.WHITE)
        textSize = 16f
        background = shape(KEY)
        minWidth = 0; minimumWidth = 0
        setPadding(0, 0, 0, 0)
        layoutParams = LinearLayout.LayoutParams(0, px(44), weight).apply {
            setMargins(px(2), px(3), px(2), px(3))
        }
        setOnClickListener { onClick() }
    }

    private fun row(vararg views: View) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        views.forEach { addView(it) }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
    }

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BG)
            setPadding(px(4), px(4), px(4), px(6))
        }

        // --- AI bar: tone + length + actions ---
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        Tone.values().forEach { t ->
            val c = chip(t.label) { tone = t; refreshChips() }
            toneChips[t] = c; bar.addView(c)
        }
        bar.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(px(10), 1) })
        Length.values().forEach { l ->
            val c = chip(l.label) { length = l; refreshChips() }
            lengthChips[l] = c; bar.addView(c)
        }
        bar.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(px(10), 1) })
        bar.addView(chip("✨ Rewrite") { rewrite() }.also { it.background = shape(ACCENT, 16) })
        bar.addView(chip("↩ Undo") { undo() })
        autoChip = chip("") { toggleAuto() }
        bar.addView(autoChip)
        root.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(bar) })

        status = TextView(this).apply {
            setTextColor(Color.parseColor("#9AA3B2")); textSize = 11f
            setPadding(px(8), px(2), px(8), px(2)); text = "Type, then tap Rewrite"
        }
        root.addView(status)

        // --- Keys ---
        root.addView(row(*"1234567890".map { c -> key(c.toString()) { type(c.toString()) } }.toTypedArray()))
        letterKeys.clear()
        fun letters(s: String) = s.map { c ->
            key(c.toString()) { type(c.toString()) }.also { letterKeys.add(it) }
        }.toTypedArray()

        root.addView(row(*letters("qwertyuiop")))
        root.addView(row(*letters("asdfghjkl")))
        root.addView(row(
            key("⇧", 1.5f) { shift = !shift; refreshCase() },
            *letters("zxcvbnm"),
            key("⌫", 1.5f) { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) }
        ))
        root.addView(row(
            key(",") { type(",") },
            key("space", 5f) { currentInputConnection?.commitText(" ", 1) },
            key(".") { type(".") },
            key("⏎", 1.5f) { enter() }
        ))

        refreshChips()
        return root
    }

    private fun refreshChips() {
        toneChips.forEach { (t, v) -> select(v, t == tone) }
        lengthChips.forEach { (l, v) -> select(v, l == length) }
        autoChip.text = if (prefs.autoReply) "🤖 Auto-reply: ON" else "🤖 Auto-reply: OFF"
        select(autoChip, prefs.autoReply)
    }

    private fun refreshCase() {
        letterKeys.forEach { it.text = if (shift) it.text.toString().uppercase() else it.text.toString().lowercase() }
    }

    private fun type(c: String) {
        currentInputConnection?.commitText(if (shift) c.uppercase() else c, 1)
        if (shift) { shift = false; refreshCase() }
    }

    private fun enter() {
        val ei = currentInputEditorInfo
        val action = ei?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        val noEnterAction = ((ei?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        if (!noEnterAction && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            currentInputConnection?.performEditorAction(action)
        } else sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
    }

    private fun say(s: String) { status.text = s }

    private fun rewrite() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(4000, 0)?.toString().orEmpty()
        val after = ic.getTextAfterCursor(4000, 0)?.toString().orEmpty()
        val draft = before + after
        if (draft.isBlank()) { say("Type something first"); return }
        if (prefs.apiKey.isBlank() && prefs.baseUrl.contains("anthropic.com")) {
            say("Open the AI Keyboard app and add your API key / server URL"); return
        }
        say("Rewriting…")
        scope.launch {
            try {
                val out = AiClient.complete(this@AiKeyboardService, Prompts.rewrite(tone, length), draft)
                val c = currentInputConnection ?: return@launch
                lastOriginal = draft
                c.deleteSurroundingText(before.length, after.length)
                c.commitText(out, 1)
                say("Done — tap Undo to restore your original")
            } catch (e: Exception) {
                say("Couldn't rewrite: ${e.message?.take(60)}")
            }
        }
    }

    private fun undo() {
        val orig = lastOriginal ?: run { say("Nothing to undo"); return }
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(4000, 0)?.length ?: 0
        val after = ic.getTextAfterCursor(4000, 0)?.length ?: 0
        ic.deleteSurroundingText(before, after)
        ic.commitText(orig, 1)
        lastOriginal = null
        say("Restored")
    }

    private fun toggleAuto() {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
            ?.contains(packageName) == true
        if (!enabled) { say("Open the AI Keyboard app → grant Notification access first"); return }
        prefs.autoReply = !prefs.autoReply
        refreshChips()
        say(if (prefs.autoReply) "Auto-reply on for the apps you selected" else "Auto-reply off")
    }

    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}
