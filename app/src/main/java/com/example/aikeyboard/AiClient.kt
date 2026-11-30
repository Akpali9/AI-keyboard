package com.example.aikeyboard

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object AiClient {
    private val http = OkHttpClient.Builder()
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun complete(ctx: Context, system: String, user: String): String =
        withContext(Dispatchers.IO) {
            val p = Prefs(ctx)
            val body = JSONObject()
                .put("model", p.model)
                .put("max_tokens", 700)
                .put("system", system)
                .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", user)))

            val req = Request.Builder()
                .url(p.baseUrl.trimEnd('/') + "/v1/messages")
                .header("x-api-key", p.apiKey)
                .header("anthropic-version", "2023-06-01")
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .build()

            http.newCall(req).execute().use { r ->
                val txt = r.body?.string().orEmpty()
                if (!r.isSuccessful) error("API ${r.code}")
                val arr = JSONObject(txt).getJSONArray("content")
                buildString {
                    for (i in 0 until arr.length()) {
                        val b = arr.getJSONObject(i)
                        if (b.optString("type") == "text") append(b.getString("text"))
                    }
                }.trim()
            }
        }
}
