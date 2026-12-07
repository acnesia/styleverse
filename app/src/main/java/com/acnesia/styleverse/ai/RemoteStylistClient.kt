package com.acnesia.styleverse.ai

import com.acnesia.styleverse.data.ClothingEntity
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.net.URL
import java.net.URLEncoder

data class RemoteLook(val ids: List<Long>, val explanation: String)

/** Small direct HTTP adapter; calls happen only after the user confirms in the UI. */
class RemoteStylistClient {
    fun userFacingError(error: Throwable): String {
        val message = error.message.orEmpty()
        val statusCode = Regex("code (\\d{3})").find(message)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (statusCode != null) return when (statusCode) {
            401, 403 -> "Accès refusé par le fournisseur. Vérifie la clé API et les permissions du modèle."
            404 -> "Adresse ou modèle introuvable. Vérifie l'endpoint et le nom du modèle."
            429 -> "Limite ou quota du fournisseur atteint. Vérifie ton offre et réessaie plus tard."
            else -> "Le fournisseur a renvoyé une erreur HTTP $statusCode. Vérifie sa configuration."
        }
        return when (error) {
            is SocketTimeoutException -> "Le fournisseur n'a pas répondu avant le délai choisi."
            is UnknownHostException -> "Serveur introuvable. Vérifie l'adresse et ta connexion."
            is java.io.IOException -> "Erreur réseau. Vérifie ta connexion et l'adresse du serveur."
            else -> "Réponse IA invalide ou configuration incorrecte. Vérifie le fournisseur et le modèle."
        }
    }

    fun listModels(config: ProviderConfig, apiKey: String): List<String> {
        val (url, headers) = when (config.provider.family) {
            ApiFamily.GEMINI -> endpoint(config, "/models") to mapOf("x-goog-api-key" to apiKey)
            ApiFamily.ANTHROPIC -> endpoint(config, "/models") to mapOf(
                "x-api-key" to apiKey,
                "anthropic-version" to "2023-06-01"
            )
            ApiFamily.OPENAI_COMPATIBLE -> endpoint(config, "/models") to mapOf("Authorization" to "Bearer $apiKey")
        }
        val result = request(url, "GET", headers, null, config.timeoutSeconds)
        val json = JSONObject(result)
        val rows = when (config.provider.family) {
            ApiFamily.GEMINI -> json.optJSONArray("models")
            else -> json.optJSONArray("data")
        } ?: return emptyList()
        return (0 until rows.length()).mapNotNull { i ->
            val row = rows.optJSONObject(i) ?: return@mapNotNull null
            (row.optString("id").takeIf { it.isNotBlank() } ?: row.optString("name"))
                .removePrefix("models/").takeIf { it.isNotBlank() }
        }.distinct().sorted()
    }

    fun createLook(
        config: ProviderConfig,
        apiKey: String,
        clothes: List<ClothingEntity>,
        style: String,
        occasion: String,
        avoidIds: Set<Long>,
        userRequest: String = ""
    ): RemoteLook {
        require(config.model.isNotBlank()) { "Choisis un modèle dans les paramètres IA." }
        val available = clothes.filterNot { it.isLaundry }
        val system = "Tu es un styliste personnel. Choisis uniquement des identifiants de vêtements dans la liste fournie. " +
            "Crée une tenue complète avec exactement une paire de chaussures, et soit une robe, soit un haut et un bas. " +
            "Ne choisis pas de pièces en double. Réponds uniquement en JSON : {\"item_ids\":[1,2],\"explanation\":\"...\"}. " +
            "N'invente aucun identifiant."
        val wardrobe = JSONArray().apply {
            available.forEach { item ->
                put(JSONObject()
                    .put("id", item.id)
                    .put("name", item.name)
                    .put("category", item.category)
                    .put("color", item.primaryColor)
                    .put("pattern", item.pattern)
                    .put("material", item.material)
                    .put("fit", item.fit)
                    .put("style", item.style)
                    .put("formality", item.formality)
                    .put("favorite", item.isFavorite)
                    .put("avoid_for_variety", item.id in avoidIds))
            }
        }
        val prompt = "Compose une tenue de style $style pour : $occasion. " +
            (if (userRequest.isBlank()) "" else "Prends aussi en compte cette demande : ${userRequest.take(300)}. ") +
            "Voici les vêtements réellement disponibles : $wardrobe. " +
            "Varie les pièces indiquées avoid_for_variety si une alternative cohérente existe."
        val responseText = when (config.provider.family) {
            ApiFamily.OPENAI_COMPATIBLE -> openAiChat(config, apiKey, system, prompt)
            ApiFamily.ANTHROPIC -> anthropicChat(config, apiKey, system, prompt)
            ApiFamily.GEMINI -> geminiChat(config, apiKey, system, prompt)
        }
        val start = responseText.indexOf('{')
        val end = responseText.lastIndexOf('}')
        require(start >= 0 && end > start) { "Le modèle n'a pas renvoyé le JSON attendu." }
        val payload = JSONObject(responseText.substring(start, end + 1))
        val rawIds = payload.optJSONArray("item_ids") ?: throw IllegalArgumentException("Réponse sans liste item_ids.")
        val ids = (0 until rawIds.length()).mapNotNull { i ->
            when (val value = rawIds.opt(i)) {
                is Number -> value.toDouble().takeIf { it.isFinite() && it == value.toLong().toDouble() }?.toLong()
                is String -> value.toLongOrNull()
                else -> null
            }
        }
        require(ids.size == rawIds.length()) { "Le modèle a renvoyé un identifiant incorrect." }
        require(ids.all { it > 0 }) { "Le modèle a renvoyé un identifiant incorrect." }
        return RemoteLook(ids, payload.optString("explanation"))
    }

    private fun openAiChat(config: ProviderConfig, apiKey: String, system: String, prompt: String): String {
        val body = JSONObject()
            .put("model", config.model)
            .put("temperature", config.temperature.toDouble())
            .put("max_tokens", config.maxTokens)
            .put("messages", JSONArray()
                .put(JSONObject().put("role", "system").put("content", system))
                .put(JSONObject().put("role", "user").put("content", prompt)))
        val response = request(endpoint(config, "/chat/completions"), "POST", mapOf("Authorization" to "Bearer $apiKey"), body.toString(), config.timeoutSeconds)
        return JSONObject(response).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
            ?: throw IllegalArgumentException("Réponse de chat incomplète.")
    }

    private fun anthropicChat(config: ProviderConfig, apiKey: String, system: String, prompt: String): String {
        val body = JSONObject()
            .put("model", config.model)
            .put("max_tokens", config.maxTokens)
            .put("temperature", config.temperature.toDouble())
            .put("system", system)
            .put("messages", JSONArray().put(JSONObject()
                .put("role", "user")
                .put("content", JSONArray().put(JSONObject().put("type", "text").put("text", prompt)))))
        val headers = mapOf("x-api-key" to apiKey, "anthropic-version" to "2023-06-01")
        val response = request(endpoint(config, "/messages"), "POST", headers, body.toString(), config.timeoutSeconds)
        return JSONObject(response).optJSONArray("content")?.optJSONObject(0)?.optString("text")
            ?: throw IllegalArgumentException("Réponse Claude incomplète.")
    }

    private fun geminiChat(config: ProviderConfig, apiKey: String, system: String, prompt: String): String {
        val body = JSONObject()
            .put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
            .put("contents", JSONArray().put(JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            .put("generationConfig", JSONObject()
                .put("temperature", config.temperature.toDouble())
                .put("maxOutputTokens", config.maxTokens)
                .put("responseMimeType", "application/json"))
        val modelPath = "/models/${URLEncoder.encode(config.model, "UTF-8")}:generateContent"
        val response = request(endpoint(config, modelPath), "POST", mapOf("x-goog-api-key" to apiKey), body.toString(), config.timeoutSeconds)
        return JSONObject(response).optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")
            ?.optJSONArray("parts")?.optJSONObject(0)?.optString("text")
            ?: throw IllegalArgumentException("Réponse Gemini incomplète.")
    }

    private fun endpoint(config: ProviderConfig, suffix: String): String {
        require(!endpointContainsCredential(config.endpoint)) { "Retire la clé ou le jeton de l'adresse API et saisis-le dans le champ dédié." }
        return config.endpoint.trim().trimEnd('/') + suffix
    }

    private fun request(url: String, method: String, headers: Map<String, String>, body: String?, timeoutSeconds: Int): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = timeoutSeconds.coerceIn(5, 120) * 1000
            readTimeout = timeoutSeconds.coerceIn(5, 120) * 1000
            setRequestProperty("Accept", "application/json")
            headers.forEach { (name, value) -> if (value.isNotBlank()) setRequestProperty(name, value) }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        return try {
            if (body != null) connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val size = input.read(buffer)
                    if (size < 0) break
                    total += size
                    require(total <= 4 * 1024 * 1024) { "Réponse fournisseur trop volumineuse." }
                    output.write(buffer, 0, size)
                }
                String(output.toByteArray(), Charsets.UTF_8)
            }.orEmpty()
            if (status !in 200..299) {
                throw IllegalStateException("Le fournisseur a répondu avec le code $status.")
            }
            response
        } finally {
            connection.disconnect()
        }
    }
}
