package com.example.ui.chat

import android.app.Application
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiReasoningTier
import com.example.ai.GroundingUiInfo
import com.example.ai.OctaAiRepository
import com.example.ai.SearchGroundingOption
import com.example.ai.formatAiExceptionMessage
import com.example.data.AiCapabilityMode
import com.example.data.AiResponseStyle
import com.example.data.AppLanguage
import com.example.data.OctaSettings
import com.example.data.SettingsRepository
import com.example.data.cloud.CloudChatSession
import com.example.ui.theme.AppThemeMode
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "OctaViewModel"
private const val MAX_IMAGE_DIM = 1280
private const val MAX_DOC_BYTES = 18 * 1024 * 1024

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val imageUri: Uri? = null,
    val attachedDocName: String? = null,
    val capabilityMode: AiCapabilityMode = AiCapabilityMode.SEARCH,
    val groundingInfo: GroundingUiInfo? = null,
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

sealed interface AiTurnState {
    data object Idle : AiTurnState
    data object Loading : AiTurnState
    data class Streaming(val text: String) : AiTurnState
    data class Error(val message: String) : AiTurnState
}

data class ChatScreenUiState(
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val selectedImageUri: Uri? = null,
    val selectedDocName: String? = null,
    val activeCapabilityMode: AiCapabilityMode = AiCapabilityMode.SEARCH,
    val groundingOption: SearchGroundingOption = SearchGroundingOption.OFF,
    val reasoningTier: AiReasoningTier = AiReasoningTier.STANDARD,
    val turnState: AiTurnState = AiTurnState.Idle
)

data class EmulatorPreviewState(
    val mode: AiCapabilityMode = AiCapabilityMode.WEB,
    val sourceText: String = "",
    val sourceTitle: String = ""
)

class OctaViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application.applicationContext)
    private val aiRepository = OctaAiRepository()

    val settings: StateFlow<OctaSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OctaSettings()
    )

    private val _chatState = MutableStateFlow(ChatScreenUiState())
    val chatState: StateFlow<ChatScreenUiState> = _chatState.asStateFlow()

    private val _emulatorState = MutableStateFlow(EmulatorPreviewState())
    val emulatorState: StateFlow<EmulatorPreviewState> = _emulatorState.asStateFlow()

    private val conversationHistory = mutableListOf<Content>()
    private var attachedDocBytes: ByteArray? = null
    private var attachedDocMime: String = "application/pdf"

    init {
        viewModelScope.launch {
            val savedSettings = settingsRepository.settingsFlow.first()
            _chatState.update { state ->
                if (state.messages.isEmpty()) {
                    state.copy(activeCapabilityMode = savedSettings.defaultCapabilityMode)
                } else {
                    state
                }
            }
        }
    }

    fun onInputChanged(value: String) {
        _chatState.update { it.copy(inputText = value) }
    }

    fun onCapabilityModeSelected(mode: AiCapabilityMode) {
        _chatState.update { it.copy(activeCapabilityMode = mode) }
    }

    fun onGroundingOptionSelected(option: SearchGroundingOption) {
        _chatState.update { it.copy(groundingOption = option) }
    }

    fun onReasoningTierSelected(tier: AiReasoningTier) {
        _chatState.update { it.copy(reasoningTier = tier) }
    }

    fun onImageSelected(uri: Uri?) {
        _chatState.update { it.copy(selectedImageUri = uri) }
    }

    fun clearSelectedImage() {
        _chatState.update { it.copy(selectedImageUri = null) }
    }

    fun onDocumentSelected(uri: Uri) {
        viewModelScope.launch {
            val loaded = readDocBytes(uri)
            if (loaded != null) {
                attachedDocBytes = loaded.third
                attachedDocMime = loaded.second
                _chatState.update { it.copy(selectedDocName = loaded.first) }
            }
        }
    }

    fun clearSelectedDocument() {
        attachedDocBytes = null
        _chatState.update { it.copy(selectedDocName = null) }
    }

    fun startNewChat() {
        conversationHistory.clear()
        attachedDocBytes = null
        val defaultMode = settings.value.defaultCapabilityMode
        _chatState.value = ChatScreenUiState(activeCapabilityMode = defaultMode)
    }

    fun buildSessionSnapshotForCloud(): Triple<String, String, Int>? {
        val msgs = _chatState.value.messages.filter { !it.isStreaming && !it.isError && it.text.isNotBlank() }
        if (msgs.isEmpty()) return null
        val title = msgs.firstOrNull { it.isUser }?.text?.take(80) ?: "Percakapan Octa 808"
        val transcript = msgs.joinToString("\n\n") { m ->
            val speaker = if (m.isUser) "Anda" else "Octa AI"
            "$speaker: ${m.text}"
        }.take(15_900)
        return Triple(title, transcript, msgs.size)
    }

    fun loadCloudSession(session: CloudChatSession) {
        conversationHistory.clear()
        val mode = AiCapabilityMode.entries.firstOrNull { it.name == session.capabilityMode }
            ?: AiCapabilityMode.SEARCH
        val loadedMessage = ChatMessage(
            isUser = false,
            text = session.previewText,
            capabilityMode = mode
        )
        _chatState.value = ChatScreenUiState(
            messages = listOf(loadedMessage),
            activeCapabilityMode = mode
        )
    }

    fun sendPromptSuggestion(prompt: String) {
        _chatState.update { it.copy(inputText = prompt) }
        sendMessage()
    }

    fun sendMessage() {
        val current = _chatState.value
        val promptText = current.inputText.trim()
        val imageUri = current.selectedImageUri
        val docName = current.selectedDocName
        val docBytes = attachedDocBytes
        val docMime = attachedDocMime
        val activeMode = current.activeCapabilityMode

        if (promptText.isEmpty() && imageUri == null && docBytes == null) return
        if (current.turnState is AiTurnState.Loading || current.turnState is AiTurnState.Streaming) return

        val effectivePrompt = promptText.ifEmpty {
            when {
                docName != null -> "Analisis dan ringkas berkas '$docName' secara jelas."
                else -> "Analisis gambar ini secara jelas."
            }
        }
        val userMessage = ChatMessage(
            isUser = true,
            text = effectivePrompt,
            imageUri = imageUri,
            attachedDocName = docName,
            capabilityMode = activeMode
        )
        val assistantPlaceholderId = UUID.randomUUID().toString()
        val assistantPlaceholder = ChatMessage(
            id = assistantPlaceholderId,
            isUser = false,
            text = "",
            capabilityMode = activeMode,
            isStreaming = true
        )

        attachedDocBytes = null
        _chatState.update {
            it.copy(
                messages = it.messages + userMessage + assistantPlaceholder,
                inputText = "",
                selectedImageUri = null,
                selectedDocName = null,
                turnState = AiTurnState.Loading
            )
        }

        viewModelScope.launch {
            try {
                val bitmap = imageUri?.let { loadScaledBitmap(it) }
                val isPdfDoc = docBytes != null && (
                    docMime.equals("application/pdf", ignoreCase = true) ||
                        docName.orEmpty().endsWith(".pdf", ignoreCase = true)
                    )
                val textDocSnippet = if (docBytes != null && !isPdfDoc) {
                    docBytes.toString(Charsets.UTF_8).take(48_000).takeIf { it.isNotBlank() }
                } else {
                    null
                }
                val combinedPrompt = buildString {
                    append(effectivePrompt)
                    if (textDocSnippet != null) {
                        append("\n\n[Isi berkas ${docName ?: "dokumen"}]:\n")
                        append(textDocSnippet)
                    }
                }

                val userContent = content("user") {
                    if (bitmap != null) {
                        image(bitmap)
                    }
                    if (docBytes != null && isPdfDoc) {
                        inlineData(bytes = docBytes, mimeType = "application/pdf")
                    }
                    text(combinedPrompt)
                }

                val activeStyle = settings.value.responseStyle
                val activeLanguage = settings.value.language
                val streamResult = aiRepository.streamReply(
                    history = conversationHistory.toList(),
                    userContent = userContent,
                    mode = activeMode,
                    style = activeStyle,
                    language = activeLanguage,
                    grounding = current.groundingOption,
                    tier = current.reasoningTier,
                    onChunk = { accumulated ->
                        _chatState.update { state ->
                            state.copy(
                                turnState = AiTurnState.Streaming(accumulated),
                                messages = state.messages.map { msg ->
                                    if (msg.id == assistantPlaceholderId) {
                                        msg.copy(text = accumulated, isStreaming = true)
                                    } else {
                                        msg
                                    }
                                }
                            )
                        }
                    }
                )

                val fullReply = streamResult.text
                if (fullReply.isNotBlank()) {
                    conversationHistory.add(content("user") { text(effectivePrompt) })
                    conversationHistory.add(content("model") { text(fullReply) })
                    _chatState.update { state ->
                        state.copy(
                            turnState = AiTurnState.Idle,
                            messages = state.messages.map { msg ->
                                if (msg.id == assistantPlaceholderId) {
                                    msg.copy(
                                        text = fullReply,
                                        groundingInfo = streamResult.grounding,
                                        isStreaming = false
                                    )
                                } else {
                                    msg
                                }
                            }
                        )
                    }
                } else {
                    val emptyMsg = "Octa 808 SE AI tidak menerima teks balasan dari model. Silakan coba lagi."
                    markAssistantError(assistantPlaceholderId, emptyMsg)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out after fallback attempt", e)
                markAssistantError(
                    assistantPlaceholderId,
                    "Permintaan melebihi batas waktu. Periksa koneksi internet Anda lalu coba lagi."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed (cause=${e.cause?.javaClass?.simpleName}: ${e.cause?.message})", e)
                val errorText = formatAiExceptionMessage(
                    e = e,
                    fallbackMessage = "Terjadi kesalahan saat menghubungi layanan Gemini Firebase AI Logic. Silakan coba lagi."
                )
                markAssistantError(assistantPlaceholderId, errorText)
            }
        }
    }

    private fun markAssistantError(placeholderId: String, message: String) {
        _chatState.update { state ->
            state.copy(
                turnState = AiTurnState.Error(message),
                messages = state.messages.map { msg ->
                    if (msg.id == placeholderId) {
                        msg.copy(
                            text = message,
                            isStreaming = false,
                            isError = true
                        )
                    } else {
                        msg
                    }
                }
            )
        }
    }

    private suspend fun readDocBytes(uri: Uri): Triple<String, String, ByteArray>? =
        withContext(Dispatchers.IO) {
            try {
                val resolver = getApplication<Application>().contentResolver
                val mime = resolver.getType(uri) ?: "application/pdf"
                var name = "dokumen"
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) name = cursor.getString(idx) ?: name
                    }
                }
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
                if (bytes.isEmpty() || bytes.size > MAX_DOC_BYTES) return@withContext null
                Triple(name, mime, bytes)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read attached document", e)
                null
            }
        }

    private suspend fun loadScaledBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val resolver = getApplication<Application>().contentResolver
            val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(resolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                    decoder.isMutableRequired = false
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(resolver, uri)
            }
            val width = rawBitmap.width
            val height = rawBitmap.height
            val maxDim = maxOf(width, height)
            if (maxDim <= MAX_IMAGE_DIM) {
                rawBitmap
            } else {
                val scale = MAX_IMAGE_DIM.toFloat() / maxDim.toFloat()
                Bitmap.createScaledBitmap(
                    rawBitmap,
                    (width * scale).toInt().coerceAtLeast(1),
                    (height * scale).toInt().coerceAtLeast(1),
                    true
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode attached image", e)
            null
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setResponseStyle(style: AiResponseStyle) {
        viewModelScope.launch { settingsRepository.setResponseStyle(style) }
    }

    fun setDefaultCapabilityMode(mode: AiCapabilityMode) {
        viewModelScope.launch { settingsRepository.setDefaultCapabilityMode(mode) }
        _chatState.update { state ->
            if (state.messages.isEmpty()) state.copy(activeCapabilityMode = mode) else state
        }
    }

    fun setShowPromptSuggestions(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowPromptSuggestions(enabled) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsRepository.setLanguage(language) }
    }

    fun openEmulator(message: ChatMessage? = null) {
        val currentMessages = _chatState.value.messages
        val activeMode = _chatState.value.activeCapabilityMode

        val targetMessage = message ?: run {
            val preferredMode = if (activeMode == AiCapabilityMode.SEARCH) null else activeMode
            currentMessages.lastOrNull {
                !it.isUser && !it.isError && it.text.isNotBlank() &&
                    (preferredMode == null || it.capabilityMode == preferredMode)
            } ?: currentMessages.lastOrNull {
                !it.isUser && !it.isError && it.text.isNotBlank() &&
                    it.capabilityMode != AiCapabilityMode.SEARCH
            }
        }

        val resolvedMode = when {
            targetMessage != null && targetMessage.capabilityMode != AiCapabilityMode.SEARCH -> targetMessage.capabilityMode
            activeMode != AiCapabilityMode.SEARCH -> activeMode
            else -> AiCapabilityMode.WEB
        }

        _emulatorState.value = EmulatorPreviewState(
            mode = resolvedMode,
            sourceText = targetMessage?.text.orEmpty(),
            sourceTitle = targetMessage?.let { "Hasil ${it.capabilityMode.label}" } ?: "Ruang Uji ${resolvedMode.label}"
        )
    }

    fun setEmulatorMode(mode: AiCapabilityMode) {
        if (mode == AiCapabilityMode.SEARCH) return
        val current = _emulatorState.value
        val matchingMessage = _chatState.value.messages.lastOrNull {
            !it.isUser && !it.isError && it.text.isNotBlank() && it.capabilityMode == mode
        }
        val nextText = if (matchingMessage != null) {
            matchingMessage.text
        } else if (current.mode == mode) {
            current.sourceText
        } else {
            ""
        }
        _emulatorState.value = EmulatorPreviewState(
            mode = mode,
            sourceText = nextText,
            sourceTitle = matchingMessage?.let { "Hasil ${mode.label}" } ?: "Ruang Uji ${mode.label}"
        )
    }

    fun updateEmulatorSourceText(newText: String) {
        _emulatorState.update { it.copy(sourceText = newText) }
    }
}
