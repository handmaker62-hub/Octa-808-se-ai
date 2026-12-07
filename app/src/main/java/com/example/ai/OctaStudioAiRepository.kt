package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.AppLanguage
import com.example.data.cloud.CloudSavedNote
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "OctaStudioAi"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_ATTEMPT_TIMEOUT_MS = 30_000L

enum class StudioAspectRatio(
    val label: String,
    val sdkAspectRatio: AspectRatio
) {
    SQUARE("1:1", AspectRatio.SQUARE_1x1),
    LANDSCAPE("16:9", AspectRatio.LANDSCAPE_16x9),
    PORTRAIT("9:16", AspectRatio.PORTRAIT_9x16),
    WIDE_4_3("4:3", AspectRatio.LANDSCAPE_4x3)
}

data class ScoredOptionItem(
    val rank: Int,
    val optionName: String,
    val score: Int,
    val pros: String,
    val cons: String,
    val verdict: String
)

data class DecisionMatrixResult(
    val topChoice: String,
    val executiveSummary: String,
    val items: List<ScoredOptionItem>
)

data class SmartMatchItem(
    val noteId: String,
    val title: String,
    val relevanceScore: Int,
    val matchReason: String,
    val snippet: String
)

data class SmartMatchResponse(
    val answerSummary: String,
    val matches: List<SmartMatchItem>
)

class OctaStudioAiRepository {

    private val decisionSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "topChoice" to Schema.string(description = "Nama pilihan terbaik peringkat #1"),
                "executiveSummary" to Schema.string(description = "Ringkasan eksekutif alasan pemilihan terbaik"),
                "items" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "rank" to Schema.integer(description = "Peringkat mulai dari 1"),
                            "optionName" to Schema.string(description = "Nama opsi"),
                            "score" to Schema.integer(description = "Skor 0 sampai 100"),
                            "pros" to Schema.string(description = "Kelebihan utama opsi"),
                            "cons" to Schema.string(description = "Kekurangan atau risiko opsi"),
                            "verdict" to Schema.string(description = "Kesimpulan singkat opsi")
                        )
                    ),
                    description = "Daftar seluruh opsi yang sudah dinilai dan diurutkan"
                )
            )
        )
    }

    private val smartMatchSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "answerSummary" to Schema.string(description = "Ringkasan jawaban berdasarkan catatan yang cocok"),
                "matches" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "noteId" to Schema.string(description = "ID catatan asli dari input"),
                            "title" to Schema.string(description = "Judul catatan"),
                            "relevanceScore" to Schema.integer(description = "Tingkat relevansi 0-100"),
                            "matchReason" to Schema.string(description = "Alasan kecocokan semantik"),
                            "snippet" to Schema.string(description = "Kutipan relevan dari catatan")
                        )
                    ),
                    description = "Catatan yang paling relevan dengan kueri"
                )
            )
        )
    }

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = 8192
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val primaryDecisionModel by lazy {
        createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW, decisionSchema)
    }
    private val fallbackDecisionModel by lazy {
        createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, decisionSchema)
    }

    private val primarySmartMatchModel by lazy {
        createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW, smartMatchSchema)
    }
    private val fallbackSmartMatchModel by lazy {
        createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, smartMatchSchema)
    }

    private val primaryMultimodalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackMultimodalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary studio Gemini call timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiException(e)) throw e
            Log.w(TAG, "Primary studio Gemini call hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    // --- Image Generation & Editing (Gemini Nano Banana 2.1 -> 3.1 Flash-Lite Image fallback) ---
    private fun createImageModel(modelName: String, aspectRatio: StudioAspectRatio): GenerativeModel {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(aspectRatio.sdkAspectRatio)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = config
        )
    }

    suspend fun generateOrEditImage(
        prompt: String,
        aspectRatio: StudioAspectRatio,
        sourceBitmap: Bitmap?
    ): Bitmap {
        suspend fun runAttempt(modelName: String): Bitmap {
            val model = createImageModel(modelName, aspectRatio)
            val response = if (sourceBitmap == null) {
                model.generateContent(prompt)
            } else {
                model.generateContent(
                    content {
                        image(sourceBitmap)
                        text(prompt)
                    }
                )
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            return imagePart?.image
                ?: throw IllegalStateException("Model $modelName tidak mengembalikan gambar.")
        }

        return try {
            withTimeout(IMAGE_ATTEMPT_TIMEOUT_MS) { runAttempt("gemini-nano-banana-2.1") }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "gemini-nano-banana-2.1 timed out; falling back to gemini-3.1-flash-lite-image", e)
            withTimeout(IMAGE_ATTEMPT_TIMEOUT_MS) { runAttempt("gemini-3.1-flash-lite-image") }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val isFreeTierZeroQuota = e is QuotaExceededException &&
                e.message.orEmpty().contains("limit: 0", ignoreCase = true)
            if (!isTransientAiException(e) && !isFreeTierZeroQuota) {
                throw e
            }
            Log.w(TAG, "gemini-nano-banana-2.1 failed (${e.message}); falling back to gemini-3.1-flash-lite-image", e)
            withTimeout(IMAGE_ATTEMPT_TIMEOUT_MS) { runAttempt("gemini-3.1-flash-lite-image") }
        }
    }

    // --- Structured Decision Matrix (JSON Schema) ---
    suspend fun scoreAndSortOptions(
        goal: String,
        criteria: String,
        optionsText: String,
        language: AppLanguage
    ): DecisionMatrixResult {
        val prompt = buildString {
            append("Bahasa output: ${language.aiInstructionLanguage}.\n")
            append("Tujuan keputusan: $goal\n")
            append("Kriteria penilaian: ${criteria.ifBlank { "Kualitas, biaya, kecepatan implementasi, dan risiko" }}\n")
            append("Daftar opsi yang perlu diurutkan & diberi skor 0-100:\n$optionsText\n")
            append("Evaluasi setiap opsi secara objektif, urutkan dari rank 1 (skor tertinggi).")
        }

        val jsonText = runWithFallback(primaryDecisionModel, fallbackDecisionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini tidak mengembalikan output JSON.")
        }

        val root = JSONObject(jsonText)
        val topChoice = root.optString("topChoice", "-")
        val summary = root.optString("executiveSummary", "")
        val itemsJson = root.optJSONArray("items")
        val parsed = mutableListOf<ScoredOptionItem>()
        if (itemsJson != null) {
            for (i in 0 until itemsJson.length()) {
                val obj = itemsJson.getJSONObject(i)
                parsed += ScoredOptionItem(
                    rank = obj.optInt("rank", i + 1),
                    optionName = obj.optString("optionName", "Opsi ${i + 1}"),
                    score = obj.optInt("score", 0).coerceIn(0, 100),
                    pros = obj.optString("pros", "-"),
                    cons = obj.optString("cons", "-"),
                    verdict = obj.optString("verdict", "")
                )
            }
        }
        return DecisionMatrixResult(
            topChoice = topChoice,
            executiveSummary = summary,
            items = parsed.sortedByDescending { it.score }
        )
    }

    // --- Structured Semantic Search & Match ---
    suspend fun smartSearchAndMatch(
        query: String,
        notes: List<CloudSavedNote>,
        language: AppLanguage
    ): SmartMatchResponse {
        val corpus = notes.take(30).joinToString("\n---\n") { note ->
            "ID: ${note.id}\nJudul: ${note.title}\nKategori: ${note.category}\nIsi: ${note.content.take(800)}"
        }
        val prompt = buildString {
            append("Bahasa jawaban: ${language.aiInstructionLanguage}.\n")
            append("Kueri pencarian semantik pengguna: $query\n\n")
            append("Basis catatan cloud pengguna:\n$corpus\n\n")
            append("Temukan dan urutkan catatan paling relevan dengan skor 0-100, serta ringkas jawabannya.")
        }

        val jsonText = runWithFallback(primarySmartMatchModel, fallbackSmartMatchModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini tidak mengembalikan output JSON.")
        }

        val root = JSONObject(jsonText)
        val summary = root.optString("answerSummary", "")
        val arr = root.optJSONArray("matches")
        val list = mutableListOf<SmartMatchItem>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list += SmartMatchItem(
                    noteId = obj.optString("noteId", ""),
                    title = obj.optString("title", "Catatan"),
                    relevanceScore = obj.optInt("relevanceScore", 0).coerceIn(0, 100),
                    matchReason = obj.optString("matchReason", ""),
                    snippet = obj.optString("snippet", "")
                )
            }
        }
        return SmartMatchResponse(
            answerSummary = summary,
            matches = list.sortedByDescending { it.relevanceScore }
        )
    }

    // --- Document Analyzer (Gemini Multimodal PDF / Text) ---
    suspend fun analyzeDocumentStream(
        fileBytes: ByteArray,
        mimeType: String,
        fileName: String,
        instruction: String,
        language: AppLanguage,
        onChunk: (String) -> Unit
    ): String {
        val effectiveInstruction = instruction.ifBlank {
            "Buat ringkasan terstruktur, poin utama, dan temuan penting dari dokumen ini."
        }
        val isPdf = mimeType.equals("application/pdf", ignoreCase = true) ||
            fileName.endsWith(".pdf", ignoreCase = true)

        val requestContent = if (isPdf) {
            content {
                inlineData(bytes = fileBytes, mimeType = "application/pdf")
                text(
                    "Nama berkas: $fileName. Jawab dalam ${language.aiInstructionLanguage}.\n" +
                        "Instruksi analisis dokumen: $effectiveInstruction"
                )
            }
        } else {
            val docText = fileBytes.toString(Charsets.UTF_8).take(60_000)
            content {
                text(
                    "Nama berkas: $fileName. Jawab dalam ${language.aiInstructionLanguage}.\n" +
                        "Instruksi analisis dokumen: $effectiveInstruction\n\n" +
                        "Isi berkas:\n$docText"
                )
            }
        }

        return runWithFallback(primaryMultimodalModel, fallbackMultimodalModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(requestContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    // --- Audio Transcription (+ Optional Translation) via Gemini Multimodal ---
    suspend fun transcribeAndTranslateAudioStream(
        audioBytes: ByteArray,
        mimeType: String,
        targetLanguage: AppLanguage,
        translateOutput: Boolean,
        onChunk: (String) -> Unit
    ): String {
        val safeMime = mimeType.ifBlank { "audio/mp4" }
        val instruction = if (translateOutput) {
            "Transkripsikan seluruh isi audio ini secara akurat kata demi kata. " +
                "Setelah bagian Transkrip, tambahkan bagian Terjemahan (${targetLanguage.nativeLabel}) dalam ${targetLanguage.aiInstructionLanguage}."
        } else {
            "Transkripsikan seluruh isi audio ini secara akurat kata demi kata sesuai bahasa aslinya."
        }

        val requestContent = content {
            inlineData(bytes = audioBytes, mimeType = safeMime)
            text(instruction)
        }

        return runWithFallback(primaryMultimodalModel, fallbackMultimodalModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(requestContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    // --- Live Text Translation (Fast 3.5 Flash-Lite -> Hydrogen fallback) ---
    suspend fun liveTranslateTextStream(
        sourceText: String,
        sourceLanguageLabel: String,
        targetLanguageLabel: String,
        onChunk: (String) -> Unit
    ): String {
        val prompt = "Terjemahkan teks berikut dari $sourceLanguageLabel ke $targetLanguageLabel secara alami, akurat, dan siap diucapkan. " +
            "Berikan langsung hasil terjemahan terbaik tanpa basa-basi pembuka:\n\n$sourceText"
        return runWithFallback(fallbackMultimodalModel, primaryMultimodalModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }
}
