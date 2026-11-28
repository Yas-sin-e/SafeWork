package com.safework

import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class Analyse(val type: TypeDanger, val gravite: Gravite, val description: String, val raw: String)

/**
 * Appels à l'API Gemini (Google AI Studio) en HTTP simple, sans librairie.
 * La clé vient de local.properties (GEMINI_API_KEY) via BuildConfig.
 */
object AiService {
    // Si le modèle est retiré, remplacez-le par un modèle "flash" actuel (voir ai.google.dev/gemini-api/docs/models)
    private const val MODEL = "gemini-2.5-flash"
    private const val ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"

    private const val PROMPT_ANALYSE = """Tu es un expert en sécurité au travail. Analyse cette photo d'un lieu de travail.
Réponds uniquement en JSON avec ces clés :
{"type": une valeur parmi CHUTE, ELECTRIQUE, INCENDIE, FUITE, EPI_MANQUANT, ENCOMBREMENT, AUTRE,
 "gravite": une valeur parmi FAIBLE, MOYENNE, ELEVEE, CRITIQUE,
 "description": une phrase en français décrivant le danger}
Si aucun danger n'est visible, utilise AUTRE et FAIBLE."""

    private fun <T> async(work: () -> T, done: (Result<T>) -> Unit) {
        val h = Handler(Looper.getMainLooper())
        Thread { val r = runCatching(work); h.post { done(r) } }.start()
    }

    private fun call(parts: JSONArray, json: Boolean): String {
        if (BuildConfig.GEMINI_API_KEY.isBlank()) throw IllegalStateException("Clé API manquante")
        val body = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", parts)))
        if (json) body.put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
        val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true; connectTimeout = 15000; readTimeout = 45000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-goog-api-key", BuildConfig.GEMINI_API_KEY)
        }
        conn.outputStream.use { it.write(body.toString().toByteArray()) }
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream).bufferedReader().readText()
        if (code !in 200..299) throw IOException("HTTP $code")
        return JSONObject(text).getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
    }

    /** Fonction IA principale : photo -> type, gravité, description. */
    fun analyzePhoto(photoPath: String, done: (Result<Analyse>) -> Unit) = async({
        val bmp = ImageUtils.load(photoPath, 1024) ?: throw IOException("Photo illisible")
        val parts = JSONArray()
            .put(JSONObject().put("text", PROMPT_ANALYSE))
            .put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", ImageUtils.toBase64(bmp))))
        val raw = call(parts, json = true)
        val j = JSONObject(raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1))
        Analyse(TypeDanger.of(j.optString("type")), Gravite.of(j.optString("gravite")), j.optString("description"), raw)
    }, done)

    /** Texte libre (suggestion d'action, résumé du dashboard). */
    fun ask(prompt: String, done: (Result<String>) -> Unit) = async({
        call(JSONArray().put(JSONObject().put("text", prompt)), json = false).trim()
    }, done)
}
