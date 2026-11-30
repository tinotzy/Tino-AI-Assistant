package com.tinoaixd.assistant

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object AiProviderClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    fun ask(provider: String, model: String, apiKey: String, prompt: String): String {
        require(apiKey.isNotBlank()) { "Masukkan API Key terlebih dahulu." }
        require(prompt.isNotBlank()) { "Tulis pertanyaan terlebih dahulu." }
        return when (provider) {
            "Gemini" -> askGemini(model, apiKey, prompt)
            "OpenRouter" -> askOpenAiCompatible(
                "https://openrouter.ai/api/v1/chat/completions", model, apiKey, prompt, true
            )
            else -> askOpenAiCompatible(
                "https://api.openai.com/v1/chat/completions", model, apiKey, prompt, false
            )
        }
    }

    private fun askOpenAiCompatible(
        url: String, model: String, key: String, prompt: String, openRouter: Boolean
    ): String {
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content",
                "Kamu adalah Tino AI Assistant. Jawab dalam bahasa yang digunakan pengguna. " +
                    "Untuk soal latihan, berikan jawaban dan penjelasan yang mudah dipahami."))
            .put(JSONObject().put("role", "user").put("content", prompt))
        val payload = JSONObject().put("model", model).put("messages", messages)
            .put("temperature", 0.3)
        val builder = Request.Builder().url(url)
            .post(payload.toString().toRequestBody(jsonType))
            .header("Authorization", "Bearer $key")
            .header("Content-Type", "application/json")
        if (openRouter) {
            builder.header("HTTP-Referer", "https://github.com/tinotzy/Tino-AI-Assistant")
                .header("X-Title", "Tino AI Assistant")
        }
        val response = http.newCall(builder.build()).execute()
        val body = response.body?.string().orEmpty()
        if (!response.isSuccessful) throw IllegalStateException(readError(body, response.code))
        val root = JSONObject(body)
        val content = root.optJSONArray("choices")?.optJSONObject(0)
            ?.optJSONObject("message")?.opt("content")
        val answer = when (content) {
            is String -> content
            is JSONArray -> buildString {
                for (i in 0 until content.length()) {
                    val part = content.optJSONObject(i)
                    append(part?.optString("text").orEmpty())
                }
            }
            else -> ""
        }.trim()
        if (answer.isBlank()) throw IllegalStateException("Provider tidak mengembalikan jawaban.")
        return answer
    }

    private fun askGemini(model: String, key: String, prompt: String): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/" +
            model.trim() + ":generateContent?key=" + java.net.URLEncoder.encode(key, "UTF-8")
        val parts = JSONArray().put(JSONObject().put("text",
            "Kamu adalah Tino AI Assistant. Jawab dalam bahasa pengguna. " +
                "Untuk soal latihan, berikan jawaban dan penjelasan yang mudah dipahami.\n\n" + prompt))
        val payload = JSONObject().put("contents",
            JSONArray().put(JSONObject().put("parts", parts)))
        val request = Request.Builder().url(url)
            .post(payload.toString().toRequestBody(jsonType))
            .header("Content-Type", "application/json").build()
        val response = http.newCall(request).execute()
        val body = response.body?.string().orEmpty()
        if (!response.isSuccessful) throw IllegalStateException(readError(body, response.code))
        val answer = JSONObject(body).optJSONArray("candidates")?.optJSONObject(0)
            ?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)
            ?.optString("text").orEmpty().trim()
        if (answer.isBlank()) throw IllegalStateException("Gemini tidak mengembalikan jawaban.")
        return answer
    }

    private fun readError(body: String, code: Int): String {
        val detail = runCatching {
            val root = JSONObject(body)
            root.optJSONObject("error")?.optString("message")
                ?: root.optString("message")
        }.getOrNull().orEmpty()
        return if (detail.isNotBlank()) "HTTP $code: $detail"
        else "Permintaan gagal (HTTP $code). Periksa API Key, model, dan kuota."
    }
}
