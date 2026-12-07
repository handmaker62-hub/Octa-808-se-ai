package com.example.ai

import android.util.Log
import com.example.data.AiCapabilityMode
import com.example.data.AiResponseStyle
import com.example.data.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import java.net.URI
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "OctaAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

enum class SearchGroundingOption(val label: String) {
    OFF("Standar"),
    GOOGLE_SEARCH("Google Search"),
    GOOGLE_MAPS("Google Maps")
}

enum class AiReasoningTier(val label: String) {
    FAST("Cepat (3.5 Lite)"),
    STANDARD("Standar (Hydrogen)"),
    DEEP("Mendalam (Argon)")
}

data class GroundingWebSource(
    val title: String,
    val uri: String,
    val domain: String
)

data class GroundingMapSource(
    val title: String,
    val uri: String,
    val placeId: String
)

data class GroundingUiInfo(
    val webSources: List<GroundingWebSource> = emptyList(),
    val mapSources: List<GroundingMapSource> = emptyList(),
    val searchQueries: List<String> = emptyList(),
    val searchEntryPointHtml: String? = null
) {
    val hasAny: Boolean
        get() = webSources.isNotEmpty() || mapSources.isNotEmpty() || searchQueries.isNotEmpty()
}

data class AiStreamResult(
    val text: String,
    val grounding: GroundingUiInfo? = null
)

class OctaAiRepository {

    private data class ModelCacheKey(
        val modelName: String,
        val thinkingLevel: ThinkingLevel,
        val mode: AiCapabilityMode,
        val style: AiResponseStyle,
        val language: AppLanguage,
        val grounding: SearchGroundingOption
    )

    private val modelCache = ConcurrentHashMap<ModelCacheKey, GenerativeModel>()

    private fun buildSystemInstruction(
        mode: AiCapabilityMode,
        style: AiResponseStyle,
        language: AppLanguage,
        grounding: SearchGroundingOption
    ): String {
        val groundingSuffix = when (grounding) {
            SearchGroundingOption.OFF -> ""
            SearchGroundingOption.GOOGLE_SEARCH ->
                " Gunakan alat Google Search bila diperlukan untuk fakta terkini, berita, dan verifikasi sumber tautan."
            SearchGroundingOption.GOOGLE_MAPS ->
                " Gunakan alat Google Maps untuk menemukan lokasi nyata, alamat lengkap, tempat sekitar, dan rekomendasi rute."
        }
        return "Kamu adalah Octa 808 SE AI, mesin pencari dan asisten AI cerdas sekaligus ahli pemrograman lintas platform yang ditenagai oleh Google Gemini melalui Firebase AI Logic. " +
            "Bahasa antarmuka yang dipilih pengguna adalah ${language.aiInstructionLanguage}. Utamakan menjawab dalam ${language.aiInstructionLanguage} kecuali pengguna menulis pesan dalam bahasa lain. " +
            "${mode.systemRolePrompt} " +
            "${style.instructionSuffix}$groundingSuffix " +
            "Jika pengguna menulis kode atau meminta pembuatan website maupun aplikasi Android, pastikan kode lengkap, rapi, menggunakan blok kode markdown berlabel bahasa (contoh: ```html, ```css, ```javascript, ```kotlin, ```python), dan tanpa placeholder yang terpotong. " +
            "Jika ditanya tentang pembuat atau lisensi aplikasi Octa 808 SE AI, sampaikan bahwa informasi lengkap tersedia di Pengaturan -> Tentang."
    }

    private fun getOrCreateModel(
        modelName: String,
        thinkingLevel: ThinkingLevel,
        mode: AiCapabilityMode,
        style: AiResponseStyle,
        language: AppLanguage,
        grounding: SearchGroundingOption
    ): GenerativeModel {
        val key = ModelCacheKey(
            modelName = modelName,
            thinkingLevel = thinkingLevel,
            mode = mode,
            style = style,
            language = language,
            grounding = grounding
        )
        return modelCache.getOrPut(key) {
            val toolsList: List<Tool>? = when (grounding) {
                SearchGroundingOption.OFF -> null
                SearchGroundingOption.GOOGLE_SEARCH -> listOf(Tool.googleSearch())
                SearchGroundingOption.GOOGLE_MAPS -> listOf(Tool.googleMaps())
            }
            Firebase.ai.generativeModel(
                modelName = modelName,
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig {
                        this.thinkingLevel = thinkingLevel
                    }
                },
                tools = toolsList,
                systemInstruction = content {
                    text(buildSystemInstruction(mode, style, language, grounding))
                }
            )
        }
    }

    private fun resolveModelPair(tier: AiReasoningTier): Pair<Pair<String, ThinkingLevel>, Pair<String, ThinkingLevel>> =
        when (tier) {
            AiReasoningTier.FAST ->
                ("gemini-3.5-flash-lite" to ThinkingLevel.MINIMAL) to ("gemini-4-hydrogen" to ThinkingLevel.LOW)
            AiReasoningTier.STANDARD ->
                ("gemini-4-hydrogen" to ThinkingLevel.LOW) to ("gemini-3.5-flash-lite" to ThinkingLevel.MINIMAL)
            AiReasoningTier.DEEP ->
                // gemini-4-argon rejects MINIMAL with HTTP 400; MEDIUM balances deep reasoning.
                ("gemini-4-argon" to ThinkingLevel.MEDIUM) to ("gemini-3.5-flash-lite" to ThinkingLevel.MINIMAL)
        }

    suspend fun streamReply(
        history: List<Content>,
        userContent: Content,
        mode: AiCapabilityMode,
        style: AiResponseStyle,
        language: AppLanguage = AppLanguage.INDONESIAN,
        grounding: SearchGroundingOption = SearchGroundingOption.OFF,
        tier: AiReasoningTier = AiReasoningTier.STANDARD,
        onChunk: (accumulatedText: String) -> Unit
    ): AiStreamResult {
        val (primarySpec, fallbackSpec) = resolveModelPair(tier)
        val primaryModel = getOrCreateModel(
            modelName = primarySpec.first,
            thinkingLevel = primarySpec.second,
            mode = mode,
            style = style,
            language = language,
            grounding = grounding
        )
        val fallbackModel = getOrCreateModel(
            modelName = fallbackSpec.first,
            thinkingLevel = fallbackSpec.second,
            mode = mode,
            style = style,
            language = language,
            grounding = grounding
        )

        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                executeChatTurn(primaryModel, history, userContent, onChunk)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model (${primarySpec.first}) timed out; falling back to ${fallbackSpec.first}", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                executeChatTurn(fallbackModel, history, userContent, onChunk)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiException(e) && e !is UnknownException) {
                throw e
            }
            if (isNonTransientAuthOrClientError(e)) {
                throw e
            }
            Log.w(TAG, "Primary Gemini call (${primarySpec.first}) failed; falling back to ${fallbackSpec.first}", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                executeChatTurn(fallbackModel, history, userContent, onChunk)
            }
        }
    }

    private suspend fun executeChatTurn(
        model: GenerativeModel,
        history: List<Content>,
        userContent: Content,
        onChunk: (String) -> Unit
    ): AiStreamResult {
        val chat = model.startChat(history = history)
        val accumulated = StringBuilder()
        val webSources = linkedMapOf<String, GroundingWebSource>()
        val mapSources = linkedMapOf<String, GroundingMapSource>()
        val searchQueries = linkedSetOf<String>()
        var searchEntryPointHtml: String? = null

        fun collectGrounding(metadata: com.google.firebase.ai.type.GroundingMetadata?) {
            if (metadata == null) return
            metadata.webSearchQueries.forEach { q ->
                val trimmed = q.trim()
                if (trimmed.isNotEmpty()) searchQueries.add(trimmed)
            }
            metadata.searchEntryPoint?.renderedContent?.takeIf { it.isNotBlank() }?.let {
                searchEntryPointHtml = it
            }
            metadata.groundingChunks.forEach { chunk ->
                chunk.web?.let { web ->
                    val uri = web.uri?.trim().orEmpty()
                    if (uri.isNotEmpty()) {
                        val title = web.title?.trim().orEmpty().ifEmpty { extractHost(uri) }
                        webSources[uri] = GroundingWebSource(
                            title = title,
                            uri = uri,
                            domain = extractHost(uri)
                        )
                    }
                }
                chunk.maps?.let { maps ->
                    val title = maps.title?.trim().orEmpty()
                    val uri = maps.uri?.trim().orEmpty()
                    val placeId = maps.placeId?.trim().orEmpty()
                    val key = placeId.ifEmpty { uri.ifEmpty { title } }
                    if (key.isNotEmpty()) {
                        mapSources[key] = GroundingMapSource(
                            title = title.ifEmpty { "Lokasi Google Maps" },
                            uri = uri,
                            placeId = placeId
                        )
                    }
                }
            }
        }

        try {
            chat.sendMessageStream(userContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
                collectGrounding(chunk.candidates.firstOrNull()?.groundingMetadata)
            }
        } catch (streamEx: UnknownException) {
            if (accumulated.isEmpty() && !isNonTransientAuthOrClientError(streamEx)) {
                Log.w(TAG, "Streaming threw UnknownException with empty output; retrying unary sendMessage", streamEx)
                val unaryResponse = chat.sendMessage(userContent)
                val unaryText = unaryResponse.text.orEmpty()
                if (unaryText.isNotEmpty()) {
                    accumulated.append(unaryText)
                    onChunk(unaryText)
                }
                collectGrounding(unaryResponse.candidates.firstOrNull()?.groundingMetadata)
            } else {
                throw streamEx
            }
        }

        val groundingInfo = GroundingUiInfo(
            webSources = webSources.values.toList(),
            mapSources = mapSources.values.toList(),
            searchQueries = searchQueries.toList(),
            searchEntryPointHtml = searchEntryPointHtml
        ).takeIf { it.hasAny }

        return AiStreamResult(text = accumulated.toString(), grounding = groundingInfo)
    }

    private fun extractHost(url: String): String = try {
        URI(url).host.orEmpty().removePrefix("www.").ifBlank { url }
    } catch (_: Exception) {
        url
    }
}
