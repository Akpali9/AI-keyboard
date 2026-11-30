package com.example.aikeyboard

import android.content.Context

class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("ai_kb", Context.MODE_PRIVATE)

    // For production, point baseUrl at YOUR backend (which holds the real API key).
    var baseUrl: String
        get() = sp.getString("baseUrl", "https://api.anthropic.com") ?: "https://api.anthropic.com"
        set(v) = sp.edit().putString("baseUrl", v).apply()

    var apiKey: String
        get() = sp.getString("apiKey", "") ?: ""
        set(v) = sp.edit().putString("apiKey", v).apply()

    var model: String
        get() = sp.getString("model", "claude-haiku-5-5") ?: "claude-haiku-5-5"
        set(v) = sp.edit().putString("model", v).apply()

    var persona: String
        get() = sp.getString("persona", "") ?: ""
        set(v) = sp.edit().putString("persona", v).apply()

    var autoReply: Boolean
        get() = sp.getBoolean("autoReply", false)
        set(v) = sp.edit().putBoolean("autoReply", v).apply()

    var autoTone: Tone
        get() = runCatching { Tone.valueOf(sp.getString("autoTone", "FRIENDLY")!!) }.getOrDefault(Tone.FRIENDLY)
        set(v) = sp.edit().putString("autoTone", v.name).apply()

    var autoLength: Length
        get() = runCatching { Length.valueOf(sp.getString("autoLength", "SHORT")!!) }.getOrDefault(Length.SHORT)
        set(v) = sp.edit().putString("autoLength", v.name).apply()

    var cooldownSec: Int
        get() = sp.getInt("cooldownSec", 20)
        set(v) = sp.edit().putInt("cooldownSec", v).apply()

    var autoPackages: Set<String>
        get() = sp.getStringSet("autoPackages", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("autoPackages", v).apply()
}
