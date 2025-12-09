package com.runanywhere.startup_hackathon20

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

object GroqApiService {

    // TODO: put your real key here
    private const val API_KEY = "YOUR_GROQ_API_KEY_HERE"

    private const val BASE_URL = "https://api.groq.com/openai/v1/chat/completions"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val client by lazy {
        OkHttpClient.Builder().build()
    }

    fun generateTasksJson(prompt: String): String {
        if (API_KEY.startsWith("gsk_").not()) {
            throw IllegalStateException("Set your Groq API key in GroqApiService.API_KEY")
        }

        // Build request JSON exactly as Groq expects
        val root = JSONObject().apply {
            put("model", "llama-3.1-8b-instant") // valid Groq model id[web:22]

            val messages = JSONArray().apply {
                put(
                    JSONObject().apply {
                        put("role", "system")
                        put(
                            "content",
                            "You are a task extraction engine that MUST output ONLY valid JSON matching the requested schema."
                        )
                    }
                )
                put(
                    JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    }
                )
            }
            put("messages", messages)
            put("temperature", 0.2)
        }

        val body = root.toString().toRequestBody(JSON_MEDIA_TYPE)

        val request = Request.Builder()
            .url(BASE_URL)
            .addHeader("Authorization", "Bearer $API_KEY")
            .addHeader("Content-Type", "application/json")
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            val code = response.code
            val responseBody = response.body?.string()

            if (!response.isSuccessful) {
                android.util.Log.e("GroqApiService", "HTTP $code body: $responseBody")
                throw IllegalStateException("Groq API error: HTTP $code")
            }

            if (responseBody.isNullOrEmpty()) {
                throw IllegalStateException("Groq API returned empty body")
            }

            val json = JSONObject(responseBody)
            val choices = json.getJSONArray("choices")
            if (choices.length() == 0) {
                throw IllegalStateException("Groq API returned no choices")
            }
            val first = choices.getJSONObject(0)
            val message = first.getJSONObject("message")
            val content = message.getString("content")
            return content
        }
    }
}
