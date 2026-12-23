package com.emptysol.kira.ai

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "KiraAiViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

enum class AiMode(val label: String) {
    BALANCED("Balanced"),
    DEEP_THINK("Deep Think"),
    FAST("Fast")
}

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val hasImage: Boolean = false
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val partialText: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

class KiraAiViewModel : ViewModel() {

    private val systemPrompt = content {
        text(
            "You are Kira, an intelligent wireless protocol, NFC/RFID, Bluetooth Low Energy, Wi-Fi, " +
                "and hardware diagnostics assistant created by @Shubhjn4357. Provide clear, concise, " +
                "accurate English guidance for legitimate debugging, signal analysis, card standard identification, " +
                "and safe lab engineering. Refuse instructions for jamming, unauthorized access, or disruption."
        )
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val balancedModel by lazy {
        buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val deepThinkModel by lazy {
        buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.HIGH)
    }

    private val fastModel by lazy {
        buildModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val conversationHistory = mutableListOf<Content>()

    private val _messages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome",
                isUser = false,
                text = "Hi, I'm Kira. Ask me to decode NFC ATQA/SAK bytes, analyze BLE advertisements, diagnose Wi-Fi channel interference, or attach a photo of hardware or a tag."
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _aiMode = MutableStateFlow(AiMode.BALANCED)
    val aiMode: StateFlow<AiMode> = _aiMode.asStateFlow()

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    fun setMode(mode: AiMode) {
        _aiMode.value = mode
    }

    fun clearConversation() {
        conversationHistory.clear()
        _uiState.value = AiUiState.Idle
        _messages.value = listOf(
            ChatMessage(
                id = "welcome_reset",
                isUser = false,
                text = "Conversation cleared. Ready for your next wireless or hardware question."
            )
        )
    }

    fun dismissError() {
        if (_uiState.value is AiUiState.Error) {
            _uiState.value = AiUiState.Idle
        }
    }

    fun sendMessage(userText: String, image: Bitmap? = null) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() && image == null) return
        if (_uiState.value is AiUiState.Loading || _uiState.value is AiUiState.Streaming) return

        val promptDisplay = trimmed.ifEmpty { "Analyze this image and identify any hardware or wireless details." }
        val userMsgId = "u_${System.currentTimeMillis()}"
        _messages.value = _messages.value + ChatMessage(
            id = userMsgId,
            isUser = true,
            text = promptDisplay,
            hasImage = image != null
        )

        val requestContent = content("user") {
            if (image != null) {
                image(image)
            }
            text(promptDisplay)
        }

        val activeMode = _aiMode.value
        val primary = when (activeMode) {
            AiMode.BALANCED -> balancedModel
            AiMode.DEEP_THINK -> deepThinkModel
            AiMode.FAST -> fastModel
        }

        viewModelScope.launch {
            _uiState.value = AiUiState.Loading
            try {
                val replyText = runWithFallback(
                    primary = primary,
                    fallback = fastModel
                ) { model ->
                    val chat = model.startChat(history = conversationHistory.toList())
                    val buffer = StringBuilder()
                    chat.sendMessageStream(requestContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _uiState.value = AiUiState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString()
                }

                if (replyText.isNotBlank()) {
                    conversationHistory.add(content("user") { text(promptDisplay) })
                    conversationHistory.add(content("model") { text(replyText) })
                    _messages.value = _messages.value + ChatMessage(
                        id = "m_${System.currentTimeMillis()}",
                        isUser = false,
                        text = replyText
                    )
                    _uiState.value = AiUiState.Idle
                } else {
                    _uiState.value = AiUiState.Error("Kira returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out after fallback", e)
                _uiState.value = AiUiState.Error("Request timed out. Check your connection and retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI request failed", e)
                _uiState.value = AiUiState.Error(e.localizedMessage ?: "AI request failed.")
            }
        }
    }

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
    ): T {
        if (primary === fallback) {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        }
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }
}
