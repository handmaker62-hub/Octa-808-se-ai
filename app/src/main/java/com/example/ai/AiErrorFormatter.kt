package com.example.ai

import com.google.firebase.ai.type.FirebaseAIException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.UnknownException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeoutException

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
    "timed out",
    "timeout",
    "connection reset",
    "broken pipe"
)

fun isNonTransientAuthOrClientError(e: Throwable): Boolean {
    val chain = generateSequence(e) { it.cause }.take(6).toList()
    val combined = chain.joinToString(" ") { it.message.orEmpty() }.lowercase()
    return "app check" in combined ||
        "attestation" in combined ||
        NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combined)
}

fun isTransientAiException(e: Exception): Boolean {
    if (isNonTransientAuthOrClientError(e)) {
        return false
    }
    if (e is RequestTimeoutException || e is QuotaExceededException) {
        return true
    }
    val chain = generateSequence<Throwable>(e) { it.cause }.take(6).toList()
    if (chain.any { it is IOException || it is TimeoutException }) {
        return true
    }
    if (e is ServerException || e is UnknownException) {
        val combined = chain.joinToString(" ") { it.message.orEmpty() }.lowercase()
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combined) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in combined }
    }
    return false
}

fun formatAiExceptionMessage(e: Throwable, fallbackMessage: String): String {
    val chain = generateSequence(e) { it.cause }.take(6).toList()
    val combined = chain.joinToString(" ") { it.message.orEmpty() }.lowercase()

    if ("app check" in combined || "attestation" in combined ||
        ("403" in combined && "quota" !in combined && "billing" !in combined)
    ) {
        return "Verifikasi Firebase App Check gagal (HTTP 403). Pastikan layanan Firebase AI Logic dan App Check sudah aktif untuk aplikasi ini."
    }

    if (chain.any { it is QuotaExceededException } ||
        "resource_exhausted" in combined ||
        "resource exhausted" in combined ||
        "exceeded your current quota" in combined ||
        "quota" in combined
    ) {
        if ("limit: 0" in combined || "free_tier" in combined || "free tier" in combined) {
            return "Kuota Free Tier untuk model Gemini ini bernilai 0 (limit: 0). Fitur seperti pembuatan gambar atau model pro memerlukan paket penagihan Firebase Blaze (pay-as-you-go). Anda tetap dapat menggunakan chat Gemini 4 Hydrogen / 3.5 Flash-Lite secara gratis."
        }
        return "Batas permintaan (rate limit) Gemini API tercapai sementara. Tunggu beberapa saat lalu coba lagi."
    }

    if (chain.any { it is UnknownHostException || it is ConnectException }) {
        return "Tidak dapat terhubung ke server Firebase AI Logic. Periksa koneksi internet Anda lalu coba lagi."
    }

    if (chain.any { it is RequestTimeoutException || it is SocketTimeoutException || it is TimeoutException } ||
        "timeout" in combined ||
        "deadline exceeded" in combined
    ) {
        return "Koneksi ke layanan Gemini habis waktu. Silakan coba lagi."
    }

    // Unwrap UnknownException cause chain to surface informative message rather than generic "Something unexpected happened."
    val meaningfulMessage = chain
        .asReversed()
        .firstNotNullOfOrNull { t ->
            val msg = t.localizedMessage?.trim()
            msg?.takeIf {
                it.isNotBlank() &&
                    !it.equals("Something unexpected happened.", ignoreCase = true)
            }
        }
        ?: (e as? FirebaseAIException)?.localizedMessage?.takeIf {
            it.isNotBlank() && !it.equals("Something unexpected happened.", ignoreCase = true)
        }

    return meaningfulMessage ?: fallbackMessage
}
