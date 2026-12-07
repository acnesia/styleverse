package com.acnesia.styleverse.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class ProviderKind(val label: String, val defaultEndpoint: String, val family: ApiFamily) {
    OPENAI("OpenAI", "https://api.openai.com/v1", ApiFamily.OPENAI_COMPATIBLE),
    GEMINI("Google Gemini", "https://generativelanguage.googleapis.com/v1beta", ApiFamily.GEMINI),
    ANTHROPIC("Anthropic Claude", "https://api.anthropic.com/v1", ApiFamily.ANTHROPIC),
    MISTRAL("Mistral AI", "https://api.mistral.ai/v1", ApiFamily.OPENAI_COMPATIBLE),
    OPENROUTER("OpenRouter", "https://openrouter.ai/api/v1", ApiFamily.OPENAI_COMPATIBLE),
    DEEPSEEK("DeepSeek", "https://api.deepseek.com/v1", ApiFamily.OPENAI_COMPATIBLE),
    OLLAMA("Ollama distant", "https://your-ollama-host:11434/v1", ApiFamily.OPENAI_COMPATIBLE),
    CUSTOM("Serveur compatible", "", ApiFamily.OPENAI_COMPATIBLE)
}

enum class ApiFamily { OPENAI_COMPATIBLE, ANTHROPIC, GEMINI }

data class ProviderConfig(
    val provider: ProviderKind = ProviderKind.OPENAI,
    val endpoint: String = ProviderKind.OPENAI.defaultEndpoint,
    val model: String = "",
    val temperature: Float = 0.65f,
    val maxTokens: Int = 700,
    val timeoutSeconds: Int = 35
)

fun endpointContainsCredential(endpoint: String): Boolean {
    val sensitiveNames = setOf(
        "api_key", "api-key", "apikey", "key", "token", "access_token", "access-token",
        "authorization", "password", "secret", "signature", "sig"
    )
    val uri = runCatching { java.net.URI(endpoint) }.getOrNull()
    val inlineParameter = Regex(
        "(?i)(?:[?&;])(?:api[-_]?key|key|token|access[_-]?token|authorization|password|secret|signature|sig)="
    ).containsMatchIn(endpoint)
    val encodedParameter = listOfNotNull(uri?.rawQuery, uri?.rawFragment)
        .flatMap { it.split(Regex("[&;]")) }
        .map { it.substringBefore('=') }
        .map { name -> runCatching { java.net.URLDecoder.decode(name, Charsets.UTF_8.name()) }.getOrDefault(name) }
        .any { it.lowercase() in sensitiveNames }
    val hasUserInfo = uri?.rawUserInfo?.isNotBlank() == true
    return inlineParameter || encodedParameter || hasUserInfo
}

class ProviderSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("styleverse_settings", Context.MODE_PRIVATE)
    private val secrets = context.getSharedPreferences("styleverse_secrets", Context.MODE_PRIVATE)
    private val alias = "styleverse.provider.api-key.v1"

    fun load(): ProviderConfig {
        val provider = runCatching { ProviderKind.valueOf(prefs.getString("provider", "OPENAI") ?: "OPENAI") }
            .getOrDefault(ProviderKind.OPENAI)
        return ProviderConfig(
            provider = provider,
            endpoint = prefs.getString("endpoint", provider.defaultEndpoint) ?: provider.defaultEndpoint,
            model = prefs.getString("model", "") ?: "",
            temperature = prefs.getFloat("temperature", 0.65f),
            maxTokens = prefs.getInt("max_tokens", 700),
            timeoutSeconds = prefs.getInt("timeout_seconds", 35)
        )
    }

    fun save(config: ProviderConfig) {
        require(!endpointContainsCredential(config.endpoint)) { "Ne place pas une clé ou un jeton dans l'adresse API. Utilise le champ Clé API." }
        prefs.edit()
            .putString("provider", config.provider.name)
            .putString("endpoint", config.endpoint.trim().trimEnd('/'))
            .putString("model", config.model.trim())
            .putFloat("temperature", config.temperature.coerceIn(0f, 1.5f))
            .putInt("max_tokens", config.maxTokens.coerceIn(64, 4096))
            .putInt("timeout_seconds", config.timeoutSeconds.coerceIn(5, 120))
            .apply()
    }

    fun saveApiKey(provider: ProviderKind, value: String) {
        if (value.isBlank()) return
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val envelope = cipher.iv + encrypted
        secrets.edit().putString(secretKey(provider), Base64.encodeToString(envelope, Base64.NO_WRAP)).apply()
    }

    fun apiKey(provider: ProviderKind): String? = runCatching {
        val encoded = secrets.getString(secretKey(provider), null) ?: return null
        val envelope = Base64.decode(encoded, Base64.NO_WRAP)
        require(envelope.size > 12)
        val iv = envelope.copyOfRange(0, 12)
        val encrypted = envelope.copyOfRange(12, envelope.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }.getOrNull()

    fun hasApiKey(provider: ProviderKind): Boolean = !apiKey(provider).isNullOrBlank()

    fun clearApiKey(provider: ProviderKind) { secrets.edit().remove(secretKey(provider)).apply() }

    fun clearAllApiKeys() { secrets.edit().clear().apply() }

    fun configuredProviders(): Set<ProviderKind> = ProviderKind.entries.filter { hasApiKey(it) }.toSet()

    private fun secretKey(provider: ProviderKind) = "encrypted_api_key_${provider.name.lowercase()}"

    private fun getOrCreateKey(): SecretKey {
        val store = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = store.getKey(alias, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
