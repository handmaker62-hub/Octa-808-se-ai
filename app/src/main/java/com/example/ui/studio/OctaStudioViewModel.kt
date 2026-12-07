package com.example.ui.studio

import android.app.Application
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.DecisionMatrixResult
import com.example.ai.OctaStudioAiRepository
import com.example.ai.SmartMatchResponse
import com.example.ai.StudioAspectRatio
import com.example.ai.formatAiExceptionMessage
import com.example.data.AppLanguage
import com.example.data.cloud.CloudSavedNote
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveAudioConversationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "OctaStudioVM"
private const val MAX_INLINE_BYTES = 18 * 1024 * 1024 // < 20MB limit
private const val MAX_EDIT_IMAGE_DIM = 1280

sealed interface StudioUiState<out T> {
    data object Idle : StudioUiState<Nothing>
    data object Loading : StudioUiState<Nothing>
    data class Streaming(val text: String) : StudioUiState<Nothing>
    data class Success<T>(val data: T) : StudioUiState<T>
    data class Error(val message: String) : StudioUiState<Nothing>
}

data class ImageStudioUiModel(
    val prompt: String = "",
    val aspectRatio: StudioAspectRatio = StudioAspectRatio.SQUARE,
    val referenceImageUri: Uri? = null,
    val result: StudioUiState<Bitmap> = StudioUiState.Idle
)

data class LiveTranscriptLine(
    val isUser: Boolean,
    val text: String
)

data class VoiceStudioUiModel(
    val isLiveActive: Boolean = false,
    val isLiveConnecting: Boolean = false,
    val liveLines: List<LiveTranscriptLine> = emptyList(),
    val liveError: String? = null,
    val isRecordingAudio: Boolean = false,
    val recordedAudioName: String? = null,
    val recordedAudioSizeKb: Int = 0,
    val translateAudioTranscript: Boolean = true,
    val audioTranscriptResult: StudioUiState<String> = StudioUiState.Idle,
    val liveTranslateSourceText: String = "",
    val liveTranslateSourceLang: String = "Deteksi Otomatis",
    val liveTranslateTargetLang: AppLanguage = AppLanguage.ENGLISH,
    val liveTranslateResult: StudioUiState<String> = StudioUiState.Idle
)

data class SmartToolsUiModel(
    val selectedDocName: String? = null,
    val selectedDocMime: String = "",
    val selectedDocSizeKb: Int = 0,
    val docInstruction: String = "Buat ringkasan terstruktur, poin utama, dan tindakan lanjutan dari dokumen ini.",
    val docResult: StudioUiState<String> = StudioUiState.Idle,
    val decisionGoal: String = "",
    val decisionCriteria: String = "Kualitas, Biaya, Kecepatan, Skalabilitas",
    val decisionOptions: String = "",
    val decisionResult: StudioUiState<DecisionMatrixResult> = StudioUiState.Idle,
    val smartMatchQuery: String = "",
    val smartMatchResult: StudioUiState<SmartMatchResponse> = StudioUiState.Idle
)

@OptIn(PublicPreviewAPI::class)
class OctaStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val studioRepo = OctaStudioAiRepository()

    private val _imageState = MutableStateFlow(ImageStudioUiModel())
    val imageState: StateFlow<ImageStudioUiModel> = _imageState.asStateFlow()

    private val _voiceState = MutableStateFlow(VoiceStudioUiModel())
    val voiceState: StateFlow<VoiceStudioUiModel> = _voiceState.asStateFlow()

    private val _smartToolsState = MutableStateFlow(SmartToolsUiModel())
    val smartToolsState: StateFlow<SmartToolsUiModel> = _smartToolsState.asStateFlow()

    private var selectedDocBytes: ByteArray? = null
    private var selectedAudioBytes: ByteArray? = null
    private var selectedAudioMime: String = "audio/mp4"
    private var mediaRecorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var liveSession: LiveSession? = null

    // --- Image Studio ---
    fun updateImagePrompt(value: String) {
        _imageState.update { it.copy(prompt = value) }
    }

    fun updateImageAspectRatio(ratio: StudioAspectRatio) {
        _imageState.update { it.copy(aspectRatio = ratio) }
    }

    fun setReferenceImageUri(uri: Uri?) {
        _imageState.update { it.copy(referenceImageUri = uri) }
    }

    fun generateOrEditImage() {
        val current = _imageState.value
        val prompt = current.prompt.trim()
        if (prompt.isEmpty() || current.result is StudioUiState.Loading) return

        viewModelScope.launch {
            _imageState.update { it.copy(result = StudioUiState.Loading) }
            try {
                val refBitmap = current.referenceImageUri?.let { loadScaledBitmap(it) }
                val generated = studioRepo.generateOrEditImage(
                    prompt = prompt,
                    aspectRatio = current.aspectRatio,
                    sourceBitmap = refBitmap
                )
                _imageState.update { it.copy(result = StudioUiState.Success(generated)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _imageState.update {
                    it.copy(result = StudioUiState.Error("Pembuatan gambar melebihi batas waktu 60 detik. Silakan coba lagi."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageState.update {
                    it.copy(result = StudioUiState.Error(formatImageErrorMessage(e)))
                }
            }
        }
    }

    private fun formatImageErrorMessage(e: Exception): String {
        val chain = generateSequence<Throwable>(e) { it.cause }.take(6).toList()
        val combined = chain.joinToString(" ") { it.message.orEmpty() }.lowercase()
        if (chain.any { it is QuotaExceededException } && ("limit: 0" in combined || "free_tier" in combined)) {
            return "Pembuatan gambar Gemini Nano Banana 2.1 memerlukan paket penagihan Firebase Blaze (kuota Free Tier saat ini bernilai 0). Silakan aktifkan Firebase Blaze atau coba lagi setelah penagihan aktif."
        }
        return formatAiExceptionMessage(
            e = e,
            fallbackMessage = "Gagal menghasilkan gambar dari Gemini Image Studio."
        )
    }

    // --- Two-Way Voice Conversation via Gemini Live API (gemini-3.1-flash-live-preview) ---
    fun startLiveVoiceConversation(targetLanguage: AppLanguage) {
        val current = _voiceState.value
        if (current.isLiveActive || current.isLiveConnecting) return

        viewModelScope.launch {
            _voiceState.update {
                it.copy(isLiveConnecting = true, liveError = null)
            }
            try {
                val liveModel = Firebase.ai.liveModel(
                    modelName = "gemini-3.1-flash-live-preview",
                    generationConfig = liveGenerationConfig {
                        responseModality = ResponseModality.AUDIO
                        inputAudioTranscription = AudioTranscriptionConfig()
                        outputAudioTranscription = AudioTranscriptionConfig()
                    },
                    systemInstruction = content {
                        text(
                            "Kamu adalah Octa Live AI (ditenagai Google Gemini). " +
                                "Jawab secara lisan dengan singkat, jelas, dan alami dalam ${targetLanguage.aiInstructionLanguage}."
                        )
                    }
                )
                val session = liveModel.connect()
                liveSession = session

                val config = liveAudioConversationConfig {
                    transcriptHandler = { inputTranscription, outputTranscription ->
                        val userText = inputTranscription?.text?.trim().orEmpty()
                        val modelText = outputTranscription?.text?.trim().orEmpty()
                        if (userText.isNotEmpty() || modelText.isNotEmpty()) {
                            _voiceState.update { st ->
                                val updated = st.liveLines.toMutableList()
                                if (userText.isNotEmpty()) {
                                    appendOrMergeTranscript(updated, isUser = true, text = userText)
                                }
                                if (modelText.isNotEmpty()) {
                                    appendOrMergeTranscript(updated, isUser = false, text = modelText)
                                }
                                st.copy(liveLines = updated.takeLast(40))
                            }
                        }
                    }
                }

                _voiceState.update {
                    it.copy(
                        isLiveActive = true,
                        isLiveConnecting = false,
                        liveError = null
                    )
                }
                session.startAudioConversation(config)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini Live session failed", e)
                try {
                    liveSession?.close()
                } catch (_: Exception) {
                }
                liveSession = null
                _voiceState.update {
                    it.copy(
                        isLiveActive = false,
                        isLiveConnecting = false,
                        liveError = formatAiExceptionMessage(e, "Gagal memulai sesi Gemini Live.")
                    )
                }
            }
        }
    }

    private fun appendOrMergeTranscript(
        lines: MutableList<LiveTranscriptLine>,
        isUser: Boolean,
        text: String
    ) {
        val last = lines.lastOrNull()
        if (last != null && last.isUser == isUser) {
            lines[lines.lastIndex] = last.copy(text = (last.text + " " + text).trim())
        } else {
            lines.add(LiveTranscriptLine(isUser = isUser, text = text))
        }
    }

    fun stopLiveVoiceConversation() {
        val sessionToClose = liveSession
        liveSession = null
        viewModelScope.launch {
            try {
                sessionToClose?.stopAudioConversation()
            } catch (_: Exception) {
            }
            try {
                sessionToClose?.close()
            } catch (_: Exception) {
            }
            _voiceState.update {
                it.copy(isLiveActive = false, isLiveConnecting = false)
            }
        }
    }

    // --- Audio Recording & Transcription ---
    fun startAudioRecording() {
        if (_voiceState.value.isRecordingAudio) return
        val app = getApplication<Application>()
        val outFile = File(app.cacheDir, "octa_voice_${System.currentTimeMillis()}.m4a")
        try {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(app)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(96_000)
            recorder.setAudioSamplingRate(44_100)
            recorder.setOutputFile(outFile.absolutePath)
            recorder.prepare()
            recorder.start()
            mediaRecorder = recorder
            recordingFile = outFile
            _voiceState.update {
                it.copy(
                    isRecordingAudio = true,
                    liveError = null
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Audio recording start failed", e)
            _voiceState.update {
                it.copy(
                    isRecordingAudio = false,
                    audioTranscriptResult = StudioUiState.Error(
                        e.localizedMessage ?: "Gagal memulai perekam mikrofon."
                    )
                )
            }
        }
    }

    fun stopAudioRecordingAndLoad() {
        val recorder = mediaRecorder
        val file = recordingFile
        mediaRecorder = null
        if (recorder == null || file == null) {
            _voiceState.update { it.copy(isRecordingAudio = false) }
            return
        }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    try {
                        recorder.stop()
                    } finally {
                        recorder.release()
                    }
                }
                val bytes = withContext(Dispatchers.IO) { file.readBytes() }
                if (bytes.size > MAX_INLINE_BYTES) {
                    _voiceState.update {
                        it.copy(
                            isRecordingAudio = false,
                            audioTranscriptResult = StudioUiState.Error("Rekaman melebihi batas 18 MB.")
                        )
                    }
                    return@launch
                }
                selectedAudioBytes = bytes
                selectedAudioMime = "audio/mp4"
                _voiceState.update {
                    it.copy(
                        isRecordingAudio = false,
                        recordedAudioName = file.name,
                        recordedAudioSizeKb = (bytes.size / 1024).coerceAtLeast(1)
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Audio recording stop failed", e)
                _voiceState.update {
                    it.copy(
                        isRecordingAudio = false,
                        audioTranscriptResult = StudioUiState.Error(
                            e.localizedMessage ?: "Gagal menyelesaikan rekaman audio."
                        )
                    )
                }
            }
        }
    }

    fun selectAudioFile(uri: Uri) {
        viewModelScope.launch {
            val loaded = readUriBytesWithMeta(uri, "audio/mp4")
            if (loaded == null) {
                _voiceState.update {
                    it.copy(audioTranscriptResult = StudioUiState.Error("Berkas audio melebihi 18 MB atau gagal dibaca."))
                }
                return@launch
            }
            selectedAudioBytes = loaded.bytes
            selectedAudioMime = loaded.mimeType
            _voiceState.update {
                it.copy(
                    recordedAudioName = loaded.fileName,
                    recordedAudioSizeKb = (loaded.bytes.size / 1024).coerceAtLeast(1),
                    audioTranscriptResult = StudioUiState.Idle
                )
            }
        }
    }

    fun setTranslateAudioTranscript(enabled: Boolean) {
        _voiceState.update { it.copy(translateAudioTranscript = enabled) }
    }

    fun runAudioTranscription(targetLanguage: AppLanguage) {
        val bytes = selectedAudioBytes
        if (bytes == null || bytes.isEmpty()) {
            _voiceState.update {
                it.copy(audioTranscriptResult = StudioUiState.Error("Rekam suara atau pilih file audio terlebih dahulu."))
            }
            return
        }
        if (_voiceState.value.audioTranscriptResult is StudioUiState.Loading ||
            _voiceState.value.audioTranscriptResult is StudioUiState.Streaming
        ) return

        viewModelScope.launch {
            _voiceState.update { it.copy(audioTranscriptResult = StudioUiState.Loading) }
            try {
                val result = studioRepo.transcribeAndTranslateAudioStream(
                    audioBytes = bytes,
                    mimeType = selectedAudioMime,
                    targetLanguage = targetLanguage,
                    translateOutput = _voiceState.value.translateAudioTranscript,
                    onChunk = { accumulated ->
                        _voiceState.update { it.copy(audioTranscriptResult = StudioUiState.Streaming(accumulated)) }
                    }
                )
                if (result.isNotBlank()) {
                    _voiceState.update { it.copy(audioTranscriptResult = StudioUiState.Success(result)) }
                } else {
                    _voiceState.update { it.copy(audioTranscriptResult = StudioUiState.Error("Transkripsi kosong.")) }
                }
            } catch (e: TimeoutCancellationException) {
                _voiceState.update {
                    it.copy(audioTranscriptResult = StudioUiState.Error("Transkripsi audio melebihi batas waktu."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio transcription failed", e)
                _voiceState.update {
                    it.copy(
                        audioTranscriptResult = StudioUiState.Error(
                            formatAiExceptionMessage(e, "Transkripsi audio gagal.")
                        )
                    )
                }
            }
        }
    }

    // --- Live Text & Speech Translation ---
    fun updateLiveTranslateSourceText(text: String) {
        _voiceState.update { it.copy(liveTranslateSourceText = text) }
    }

    fun updateLiveTranslateSourceLang(langLabel: String) {
        _voiceState.update { it.copy(liveTranslateSourceLang = langLabel) }
    }

    fun updateLiveTranslateTargetLang(lang: AppLanguage) {
        _voiceState.update { it.copy(liveTranslateTargetLang = lang) }
    }

    fun runLiveTranslation() {
        val st = _voiceState.value
        val source = st.liveTranslateSourceText.trim()
        if (source.isEmpty()) return
        viewModelScope.launch {
            _voiceState.update { it.copy(liveTranslateResult = StudioUiState.Loading) }
            try {
                val translated = studioRepo.liveTranslateTextStream(
                    sourceText = source,
                    sourceLanguageLabel = st.liveTranslateSourceLang,
                    targetLanguageLabel = st.liveTranslateTargetLang.aiInstructionLanguage,
                    onChunk = { acc ->
                        _voiceState.update { it.copy(liveTranslateResult = StudioUiState.Streaming(acc)) }
                    }
                )
                _voiceState.update {
                    it.copy(
                        liveTranslateResult = if (translated.isNotBlank()) {
                            StudioUiState.Success(translated)
                        } else {
                            StudioUiState.Error("Terjemahan kosong.")
                        }
                    )
                }
            } catch (e: TimeoutCancellationException) {
                _voiceState.update {
                    it.copy(liveTranslateResult = StudioUiState.Error("Terjemahan melebihi batas waktu."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live translation failed", e)
                _voiceState.update {
                    it.copy(
                        liveTranslateResult = StudioUiState.Error(
                            formatAiExceptionMessage(e, "Gagal menerjemahkan.")
                        )
                    )
                }
            }
        }
    }

    // --- Smart Tools: Document Analyzer ---
    fun selectDocument(uri: Uri) {
        viewModelScope.launch {
            val loaded = readUriBytesWithMeta(uri, "application/pdf")
            if (loaded == null) {
                _smartToolsState.update {
                    it.copy(docResult = StudioUiState.Error("Dokumen melebihi 18 MB atau gagal dibuka."))
                }
                return@launch
            }
            selectedDocBytes = loaded.bytes
            _smartToolsState.update {
                it.copy(
                    selectedDocName = loaded.fileName,
                    selectedDocMime = loaded.mimeType,
                    selectedDocSizeKb = (loaded.bytes.size / 1024).coerceAtLeast(1),
                    docResult = StudioUiState.Idle
                )
            }
        }
    }

    fun updateDocInstruction(value: String) {
        _smartToolsState.update { it.copy(docInstruction = value) }
    }

    fun analyzeSelectedDocument(language: AppLanguage) {
        val bytes = selectedDocBytes
        val st = _smartToolsState.value
        if (bytes == null || st.selectedDocName == null) {
            _smartToolsState.update {
                it.copy(docResult = StudioUiState.Error("Pilih berkas PDF, TXT, CSV, atau JSON terlebih dahulu."))
            }
            return
        }
        viewModelScope.launch {
            _smartToolsState.update { it.copy(docResult = StudioUiState.Loading) }
            try {
                val result = studioRepo.analyzeDocumentStream(
                    fileBytes = bytes,
                    mimeType = st.selectedDocMime,
                    fileName = st.selectedDocName,
                    instruction = st.docInstruction,
                    language = language,
                    onChunk = { acc ->
                        _smartToolsState.update { it.copy(docResult = StudioUiState.Streaming(acc)) }
                    }
                )
                _smartToolsState.update {
                    it.copy(
                        docResult = if (result.isNotBlank()) StudioUiState.Success(result)
                        else StudioUiState.Error("Model tidak mengembalikan ringkasan dokumen.")
                    )
                }
            } catch (e: TimeoutCancellationException) {
                _smartToolsState.update {
                    it.copy(docResult = StudioUiState.Error("Analisis dokumen melebihi batas waktu."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Document analysis failed", e)
                _smartToolsState.update {
                    it.copy(
                        docResult = StudioUiState.Error(
                            formatAiExceptionMessage(e, "Gagal menganalisis dokumen.")
                        )
                    )
                }
            }
        }
    }

    // --- Smart Tools: Sort, Score & Decide ---
    fun updateDecisionGoal(value: String) {
        _smartToolsState.update { it.copy(decisionGoal = value) }
    }

    fun updateDecisionCriteria(value: String) {
        _smartToolsState.update { it.copy(decisionCriteria = value) }
    }

    fun updateDecisionOptions(value: String) {
        _smartToolsState.update { it.copy(decisionOptions = value) }
    }

    fun runDecisionScorer(language: AppLanguage) {
        val st = _smartToolsState.value
        if (st.decisionGoal.isBlank() || st.decisionOptions.isBlank()) {
            _smartToolsState.update {
                it.copy(decisionResult = StudioUiState.Error("Isi tujuan keputusan dan daftar opsi terlebih dahulu."))
            }
            return
        }
        viewModelScope.launch {
            _smartToolsState.update { it.copy(decisionResult = StudioUiState.Loading) }
            try {
                val matrix = studioRepo.scoreAndSortOptions(
                    goal = st.decisionGoal.trim(),
                    criteria = st.decisionCriteria.trim(),
                    optionsText = st.decisionOptions.trim(),
                    language = language
                )
                _smartToolsState.update { it.copy(decisionResult = StudioUiState.Success(matrix)) }
            } catch (e: TimeoutCancellationException) {
                _smartToolsState.update {
                    it.copy(decisionResult = StudioUiState.Error("Penilaian keputusan melebihi batas waktu."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Decision scoring failed", e)
                _smartToolsState.update {
                    it.copy(
                        decisionResult = StudioUiState.Error(
                            formatAiExceptionMessage(e, "Gagal mengevaluasi pilihan.")
                        )
                    )
                }
            }
        }
    }

    // --- Smart Tools: Smart Search & Match ---
    fun updateSmartMatchQuery(value: String) {
        _smartToolsState.update { it.copy(smartMatchQuery = value) }
    }

    fun runSmartSearchAndMatch(notes: List<CloudSavedNote>, language: AppLanguage) {
        val query = _smartToolsState.value.smartMatchQuery.trim()
        if (query.isEmpty()) return
        if (notes.isEmpty()) {
            _smartToolsState.update {
                it.copy(
                    smartMatchResult = StudioUiState.Error(
                        "Belum ada catatan tersimpan di Cloud Firestore. Tambahkan catatan terlebih dahulu."
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            _smartToolsState.update { it.copy(smartMatchResult = StudioUiState.Loading) }
            try {
                val res = studioRepo.smartSearchAndMatch(query, notes, language)
                _smartToolsState.update { it.copy(smartMatchResult = StudioUiState.Success(res)) }
            } catch (e: TimeoutCancellationException) {
                _smartToolsState.update {
                    it.copy(smartMatchResult = StudioUiState.Error("Pencarian semantik melebihi batas waktu."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart search match failed", e)
                _smartToolsState.update {
                    it.copy(
                        smartMatchResult = StudioUiState.Error(
                            formatAiExceptionMessage(e, "Gagal mencocokkan catatan.")
                        )
                    )
                }
            }
        }
    }

    private data class LoadedFile(val fileName: String, val mimeType: String, val bytes: ByteArray)

    private suspend fun readUriBytesWithMeta(uri: Uri, fallbackMime: String): LoadedFile? =
        withContext(Dispatchers.IO) {
            try {
                val resolver = getApplication<Application>().contentResolver
                val mime = resolver.getType(uri) ?: fallbackMime
                var displayName = "berkas"
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            displayName = cursor.getString(idx) ?: displayName
                        }
                    }
                }
                val bytes = resolver.openInputStream(uri)?.use { input ->
                    input.readBytes()
                } ?: return@withContext null
                if (bytes.isEmpty() || bytes.size > MAX_INLINE_BYTES) {
                    return@withContext null
                }
                LoadedFile(displayName, mime, bytes)
            } catch (e: Exception) {
                Log.e(TAG, "Failed reading selected file URI", e)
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
            val maxDim = maxOf(rawBitmap.width, rawBitmap.height)
            if (maxDim <= MAX_EDIT_IMAGE_DIM) {
                rawBitmap
            } else {
                val scale = MAX_EDIT_IMAGE_DIM.toFloat() / maxDim.toFloat()
                Bitmap.createScaledBitmap(
                    rawBitmap,
                    (rawBitmap.width * scale).toInt().coerceAtLeast(1),
                    (rawBitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode reference image", e)
            null
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            mediaRecorder?.release()
        } catch (_: Exception) {
        }
        mediaRecorder = null
        val sessionToClose = liveSession
        liveSession = null
        if (sessionToClose != null) {
            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                try {
                    sessionToClose.stopAudioConversation()
                } catch (_: Exception) {
                }
                try {
                    sessionToClose.close()
                } catch (_: Exception) {
                }
            }
        }
    }
}
