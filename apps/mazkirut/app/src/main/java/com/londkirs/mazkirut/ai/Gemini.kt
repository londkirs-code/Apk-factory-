package com.londkirs.mazkirut.ai

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** A Gemini error the user can understand. [retry] = worth trying again later (network, busy). */
class AiException(message: String, val retry: Boolean = false) : Exception(message)

/**
 * Google Gemini with the user's own API key. The key stays on the phone, in its own file,
 * outside the backup.
 */
object Gemini {
    private const val BASE = "https://generativelanguage.googleapis.com/v1beta/models/"
    /** Newest first; a model that is missing or overloaded falls through to the next. */
    val MODELS = listOf("gemini-3.7-flash", "gemini-3.6-flash", "gemini-3.5-flash", "gemini-2.5-flash")
    val CHAT_MODELS = listOf("gemini-3.7-flash-lite", "gemini-3.5-flash-lite", "gemini-2.5-flash-lite", "gemini-2.5-flash")

    private fun prefs(context: Context) = context.getSharedPreferences("secrets", Context.MODE_PRIVATE)
    fun key(context: Context): String? = prefs(context).getString("gemini_key", null)?.takeIf { it.isNotBlank() }
    fun setKey(context: Context, key: String?) = prefs(context).edit().putString("gemini_key", key?.trim()).apply()
    fun hasKey(context: Context) = key(context) != null

    /** Sends one request body to the first model that answers. Returns the model's text. */
    suspend fun generate(context: Context, body: JSONObject, models: List<String> = MODELS): String = withContext(Dispatchers.IO) {
        val key = key(context) ?: throw AiException("צריך להגדיר מפתח Gemini בהגדרות ← Gemini ודיבור")
        var last: AiException? = null
        for (model in models) {
            val conn = (URL("$BASE$model:generateContent").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; doOutput = true
                connectTimeout = 15_000; readTimeout = 90_000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("x-goog-api-key", key)
            }
            try {
                conn.outputStream.use { it.write(body.toString().toByteArray()) }
                val code = conn.responseCode
                val text = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
                when {
                    code in 200..299 -> return@withContext candidateText(text) ?: throw AiException("Gemini לא החזיר תשובה")
                    code == 400 && text.contains("API_KEY", ignoreCase = true) -> throw AiException("המפתח של Gemini לא תקין")
                    code == 401 || code == 403 -> throw AiException("המפתח של Gemini לא מורשה")
                    code == 404 -> last = AiException("הדגם $model לא זמין")
                    code == 429 || code >= 500 -> last = AiException("Gemini עמוס כרגע. ננסה שוב בעוד רגע", retry = true)
                    else -> throw AiException("Gemini החזיר שגיאה $code")
                }
            } catch (e: IOException) {
                throw AiException("אין חיבור לאינטרנט כרגע", retry = true)
            } finally {
                conn.disconnect()
            }
        }
        throw last ?: AiException("Gemini לא זמין")
    }

    fun candidateText(response: String): String? = runCatching {
        val parts = JSONObject(response).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts")
        (0 until parts.length()).joinToString("") { parts.getJSONObject(it).optString("text") }.trim().ifEmpty { null }
    }.getOrNull()

    fun textPart(text: String) = JSONObject().put("text", text)
    fun userTurn(vararg parts: JSONObject) = JSONObject().put("role", "user").put("parts", JSONArray(parts.toList()))
    fun request(system: String?, contents: List<JSONObject>, jsonSchema: JSONObject? = null) = JSONObject().apply {
        if (system != null) put("systemInstruction", JSONObject().put("parts", JSONArray().put(textPart(system))))
        put("contents", JSONArray(contents))
        if (jsonSchema != null) put("generationConfig", JSONObject().put("responseMimeType", "application/json").put("responseSchema", jsonSchema))
    }

    /** Hebrew speech to text over the network. [words] = names that often come up, to help with spelling. */
    suspend fun transcribe(context: Context, wav: ByteArray, words: List<String> = emptyList()): String {
        val audio = JSONObject().put("inlineData", JSONObject().put("mimeType", "audio/wav").put("data", Base64.encodeToString(wav, Base64.NO_WRAP)))
        val hint = if (words.isEmpty()) "" else "\nשמות ומילים שחוזרים אצלי; מילה שנשמעת דומה היא כנראה אחת מהן: " + words.joinToString(", ")
        val prompt = "תמלל את ההקלטה בעברית, מילה במילה, בלי הסברים ובלי מרכאות. אם אין דיבור, החזר ריק.$hint"
        return generate(context, request(null, listOf(userTurn(audio, textPart(prompt)))))
    }

    /** A tiny request to check the key works. */
    suspend fun test(context: Context): String =
        generate(context, request(null, listOf(userTurn(textPart("ענה במילה אחת: שלום")))), CHAT_MODELS)
}
