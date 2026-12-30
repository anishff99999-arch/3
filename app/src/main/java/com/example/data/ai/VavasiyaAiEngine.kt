package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.security.KeystoreVault
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MemoryEntity
import com.example.data.model.AiProvider
import com.example.data.model.AppSettings
import com.example.data.model.LanguageMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

private const val TAG = "VavasiyaAiEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiReplyResult(
    val text: String,
    val modelLabel: String,
    val isOfflineHybrid: Boolean = false
)

class VavasiyaAiEngine(
    private val keyVault: KeystoreVault
) {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private fun createGeminiModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstructionText: String? = null
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemInstructionText?.takeIf { it.isNotBlank() }?.let { text ->
            content { text(text) }
        }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): Pair<T, Boolean> {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) } to false
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) } to true
    }

    fun buildSystemInstruction(
        settings: AppSettings,
        memories: List<MemoryEntity>,
        isCompanionMode: Boolean,
        extraRolePrompt: String = ""
    ): String {
        val sb = StringBuilder()
        if (isCompanionMode && settings.companionEnabled) {
            sb.appendLine(
                "You are ${settings.companionName}, a cute, friendly, supportive virtual AI companion inside the Vavasiya AI Android app. " +
                    "Be transparent when relevant that you are a virtual AI companion, never pretend to be a real human. " +
                    "Personality style: ${settings.companionPersonality.promptHint}"
            )
        } else {
            sb.appendLine(
                "You are Vavasiya AI, a smart, helpful, concise personal AI assistant on Android. " +
                    "Provide accurate, practical, well-structured answers."
            )
        }

        val langRule = when (settings.languageMode) {
            LanguageMode.HINDI -> "Respond primarily in natural, clear Hindi (Devanagari script)."
            LanguageMode.ENGLISH -> "Respond in natural, clear English."
            LanguageMode.HINGLISH -> "Respond in natural, friendly Hinglish (Hindi mixed with English in Roman script) unless the user asks for pure Hindi or English."
            LanguageMode.AUTO -> "Mirror the user's language naturally (Hindi, English, or Hinglish)."
        }
        sb.appendLine(langRule)

        if (settings.customInstructions.isNotBlank()) {
            sb.appendLine("User custom instructions: ${settings.customInstructions.trim()}")
        }

        if (settings.memoryEnabled && memories.isNotEmpty()) {
            sb.appendLine("User-approved memories to keep in mind:")
            memories.take(15).forEach { m ->
                sb.appendLine("- [${m.category}] ${m.fact}")
            }
        }

        if (extraRolePrompt.isNotBlank()) {
            sb.appendLine(extraRolePrompt)
        }
        return sb.toString().trim()
    }

    suspend fun streamChat(
        userPrompt: String,
        history: List<ChatMessageEntity>,
        settings: AppSettings,
        memories: List<MemoryEntity>,
        isCompanionMode: Boolean,
        attachedBitmap: Bitmap? = null,
        extraRolePrompt: String = "",
        onDelta: (String) -> Unit
    ): AiReplyResult {
        val systemPrompt = buildSystemInstruction(settings, memories, isCompanionMode, extraRolePrompt)

        // Optional BYOK providers (user must supply their own key in Settings)
        when (settings.selectedProvider) {
            AiProvider.OPENAI_BYOK -> {
                val apiKey = keyVault.readSecret(KeystoreVault.KEY_OPENAI)
                if (apiKey.isBlank()) {
                    throw IllegalStateException("OpenAI API key is not set. Add your key in Settings → API Keys or switch to Gemini.")
                }
                val reply = callOpenAi(apiKey, systemPrompt, history, userPrompt, attachedBitmap)
                onDelta(reply)
                return AiReplyResult(reply, "OpenAI • gpt-4o-mini")
            }

            AiProvider.CLAUDE_BYOK -> {
                val apiKey = keyVault.readSecret(KeystoreVault.KEY_CLAUDE)
                if (apiKey.isBlank()) {
                    throw IllegalStateException("Claude API key is not set. Add your key in Settings → API Keys or switch to Gemini.")
                }
                val reply = callClaude(apiKey, systemPrompt, history, userPrompt)
                onDelta(reply)
                return AiReplyResult(reply, "Claude • Sonnet")
            }

            else -> Unit
        }

        val (primaryName, primaryLevel) = when (settings.selectedProvider) {
            AiProvider.GEMINI_FLASH_LITE -> "gemini-3.5-flash-lite" to ThinkingLevel.MINIMAL
            AiProvider.GEMINI_FLASH -> "gemini-3.8-flash" to ThinkingLevel.LOW
            else -> "gemini-4-hydrogen" to ThinkingLevel.LOW
        }

        val primaryModel = createGeminiModel(primaryName, primaryLevel, systemPrompt)
        val fallbackModel = createGeminiModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)

        val chatHistory: List<Content> = history.takeLast(14).map { msg ->
            content(role = if (msg.role == "user") "user" else "model") {
                text(msg.content)
            }
        }

        val userContent = content("user") {
            if (attachedBitmap != null) {
                image(attachedBitmap)
            }
            text(userPrompt)
        }

        val (fullText, usedFallback) = runWithFallback(primaryModel, fallbackModel) { model ->
            val accumulated = StringBuilder()
            val stream = if (chatHistory.isNotEmpty() && attachedBitmap == null) {
                val chat = model.startChat(history = chatHistory)
                chat.sendMessageStream(userPrompt)
            } else if (chatHistory.isNotEmpty() && attachedBitmap != null) {
                val chat = model.startChat(history = chatHistory)
                chat.sendMessageStream(userContent)
            } else {
                model.generateContentStream(userContent)
            }

            stream.collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onDelta(accumulated.toString())
                }
            }
            accumulated.toString()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("AI model returned an empty response. Please try again.")
        }

        val usedModelLabel = if (usedFallback) {
            "Gemini 3.5 Flash Lite (Fallback)"
        } else {
            settings.selectedProvider.displayName
        }
        return AiReplyResult(fullText, usedModelLabel)
    }

    suspend fun streamSinglePrompt(
        prompt: String,
        systemInstruction: String,
        settings: AppSettings,
        bitmaps: List<Bitmap> = emptyList(),
        onDelta: (String) -> Unit
    ): AiReplyResult {
        val (primaryName, primaryLevel) = when (settings.selectedProvider) {
            AiProvider.GEMINI_FLASH_LITE -> "gemini-3.5-flash-lite" to ThinkingLevel.MINIMAL
            AiProvider.GEMINI_FLASH -> "gemini-3.8-flash" to ThinkingLevel.LOW
            else -> "gemini-4-hydrogen" to ThinkingLevel.LOW
        }
        val primaryModel = createGeminiModel(primaryName, primaryLevel, systemInstruction)
        val fallbackModel = createGeminiModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemInstruction)

        val requestContent = content("user") {
            bitmaps.take(4).forEach { image(it) }
            text(prompt)
        }

        val (fullText, usedFallback) = runWithFallback(primaryModel, fallbackModel) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(requestContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onDelta(accumulated.toString())
                }
            }
            accumulated.toString()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("AI model returned an empty response.")
        }

        return AiReplyResult(
            text = fullText,
            modelLabel = if (usedFallback) "Gemini 3.5 Flash Lite" else primaryName
        )
    }

    suspend fun testConnection(settings: AppSettings): String {
        val reply = streamSinglePrompt(
            prompt = "Reply with exactly: Connected OK",
            systemInstruction = "Return only the requested status text.",
            settings = settings,
            onDelta = {}
        )
        return "${reply.modelLabel}: ${reply.text.trim().take(60)}"
    }

    private suspend fun callOpenAi(
        apiKey: String,
        systemPrompt: String,
        history: List<ChatMessageEntity>,
        prompt: String,
        bitmap: Bitmap?
    ): String = withContext(Dispatchers.IO) {
        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        history.takeLast(10).forEach { msg ->
            messages.put(
                JSONObject()
                    .put("role", if (msg.role == "user") "user" else "assistant")
                    .put("content", msg.content)
            )
        }
        if (bitmap != null) {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
            val b64 = android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
            val parts = JSONArray()
                .put(JSONObject().put("type", "text").put("text", prompt))
                .put(
                    JSONObject()
                        .put("type", "image_url")
                        .put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$b64"))
                )
            messages.put(JSONObject().put("role", "user").put("content", parts))
        } else {
            messages.put(JSONObject().put("role", "user").put("content", prompt))
        }

        val bodyJson = JSONObject()
            .put("model", "gpt-4o-mini")
            .put("messages", messages)
            .put("max_tokens", 1200)

        val request = Request.Builder()
            .url("https://api.openai.com/v1/chat/completions")
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("OpenAI error (${response.code}): ${raw.take(180)}")
            }
            val root = JSONObject(raw)
            val contentText = root
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
            contentText.trim()
        }
    }

    private suspend fun callClaude(
        apiKey: String,
        systemPrompt: String,
        history: List<ChatMessageEntity>,
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        val messages = JSONArray()
        history.takeLast(10).forEach { msg ->
            messages.put(
                JSONObject()
                    .put("role", if (msg.role == "user") "user" else "assistant")
                    .put("content", msg.content)
            )
        }
        messages.put(JSONObject().put("role", "user").put("content", prompt))

        val bodyJson = JSONObject()
            .put("model", "claude-3-5-sonnet-20241022")
            .put("max_tokens", 1200)
            .put("system", systemPrompt)
            .put("messages", messages)

        val request = Request.Builder()
            .url("https://api.anthropic.com/v1/messages")
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Claude error (${response.code}): ${raw.take(180)}")
            }
            val root = JSONObject(raw)
            root.getJSONArray("content")
                .getJSONObject(0)
                .getString("text")
                .trim()
        }
    }
}
