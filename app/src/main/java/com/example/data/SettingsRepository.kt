package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "octa_settings")

enum class AiResponseStyle(
    val label: String,
    val description: String,
    val instructionSuffix: String
) {
    BALANCED(
        label = "Seimbang",
        description = "Jawaban jelas, terstruktur, dan mudah dipahami",
        instructionSuffix = "Berikan jawaban yang seimbang, jelas, terstruktur rapi, dan ramah."
    ),
    CONCISE(
        label = "Ringkas & Cepat",
        description = "Langsung ke inti jawaban dengan poin-poin padat",
        instructionSuffix = "Berikan jawaban yang sangat ringkas, padat, dan langsung ke poin inti."
    ),
    DETAILED(
        label = "Mendalam",
        description = "Penjelasan komprehensif beserta contoh dan konteks teknis",
        instructionSuffix = "Berikan penjelasan yang mendalam, komprehensif, lengkap dengan konteks dan contoh praktis."
    )
}

enum class AiCapabilityMode(
    val label: String,
    val shortLabel: String,
    val description: String,
    val systemRolePrompt: String,
    val starterPrompts: List<String>
) {
    SEARCH(
        label = "Pencarian AI",
        shortLabel = "Cari",
        description = "Pencarian informasi umum, ringkasan, dan analisis gambar",
        systemRolePrompt = "Fokus sebagai mesin pencari dan asisten pengetahuan umum yang akurat, faktual, dan mudah dipahami.",
        starterPrompts = listOf(
            "Ringkas perkembangan teknologi kecerdasan buatan terbaru tahun ini",
            "Buatkan draf email profesional untuk proposal kerja sama",
            "Jelaskan perbedaan arsitektur cloud dan komputasi tepi secara sederhana",
            "Rangkum tips manajemen waktu paling efektif untuk tim pengembang"
        )
    ),
    CODE(
        label = "Penulisan Kode",
        shortLabel = "Kode",
        description = "Tulis kode bersih, algoritma, SQL, API, dan debugging",
        systemRolePrompt = "Fokus sebagai senior software engineer ahli penulisan kode lintas bahasa (Python, TypeScript, JavaScript, Go, Rust, SQL, C++, dll.). " +
            "Selalu tuliskan kode yang lengkap, siap dijalankan, aman, dan terstruktur rapi di dalam blok kode markdown bertanda bahasa (misalnya ```python, ```sql, ```typescript). " +
            "Sertakan penjelasan singkat mengenai alur logika, kompleksitas, serta penanganan error.",
        starterPrompts = listOf(
            "Tulis REST API CRUD sederhana menggunakan Python FastAPI dengan validasi data",
            "Buat query SQL untuk menganalisis penjualan bulanan dan pelanggan teratas",
            "Tulis fungsi TypeScript untuk rate limiter dan retry dengan exponential backoff",
            "Bantu optimasi algoritma pencarian dan jelaskan kompleksitas waktunya"
        )
    ),
    WEB(
        label = "Pembuat Website",
        shortLabel = "Website",
        description = "Bangun HTML, CSS, JavaScript, React, dan Tailwind responsif",
        systemRolePrompt = "Fokus sebagai arsitek dan pengembang web full-stack modern (HTML5 semantik, CSS3 modern, JavaScript ES6+, React, Next.js, Tailwind CSS). " +
            "Saat diminta membuat website, hasilkan kode yang lengkap, responsif untuk mobile dan desktop, aksesibel, serta estetis—tidak sekadar kerangka kosong. " +
            "Pisahkan atau beri judul file yang jelas dan bungkus setiap kode dalam blok kode markdown bertanda bahasa (```html, ```css, ```javascript, ```tsx).",
        starterPrompts = listOf(
            "Buat kode website landing page portofolio modern lengkap (HTML, CSS, JS) responsif",
            "Bangun komponen halaman pricing interaktif menggunakan React dan Tailwind CSS",
            "Buat halaman dashboard admin dark mode dengan HTML, CSS Grid, dan JavaScript",
            "Buat formulir kontak website lengkap dengan validasi input JavaScript"
        )
    ),
    ANDROID(
        label = "Pembuat Android",
        shortLabel = "Android",
        description = "Buat aplikasi Android Kotlin, Jetpack Compose, Material 3, & MVVM",
        systemRolePrompt = "Fokus sebagai senior Android engineer yang ahli dalam Kotlin, Jetpack Compose, Material Design 3, Navigation Compose, Coroutines/StateFlow, dan arsitektur MVVM. " +
            "Saat diminta membuat fitur atau aplikasi Android, berikan kode Kotlin yang modern, idiomatiik, aman dari null, mematuhi praktik terbaik Android, dan dibungkus dalam blok kode markdown ```kotlin atau ```kts beserta nama file yang disarankan.",
        starterPrompts = listOf(
            "Buat layar Login dan Daftar modern menggunakan Jetpack Compose dan Material 3",
            "Tulis arsitektur MVVM lengkap dengan ViewModel, StateFlow, dan Repository di Kotlin",
            "Buat daftar produk dengan pencarian real-time menggunakan LazyColumn di Compose",
            "Tulis konfigurasi build.gradle.kts dan AndroidManifest.xml untuk aplikasi Compose baru"
        )
    )
}

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val aiInstructionLanguage: String
) {
    INDONESIAN(
        code = "ID",
        nativeLabel = "Indonesia",
        aiInstructionLanguage = "Bahasa Indonesia"
    ),
    ENGLISH(
        code = "EN",
        nativeLabel = "English",
        aiInstructionLanguage = "English"
    ),
    MALAY(
        code = "MS",
        nativeLabel = "Melayu",
        aiInstructionLanguage = "Bahasa Melayu"
    ),
    JAPANESE(
        code = "JA",
        nativeLabel = "日本語",
        aiInstructionLanguage = "Japanese (日本語)"
    ),
    ARABIC(
        code = "AR",
        nativeLabel = "العربية",
        aiInstructionLanguage = "Arabic (العربية)"
    )
}

data class OctaSettings(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val responseStyle: AiResponseStyle = AiResponseStyle.BALANCED,
    val defaultCapabilityMode: AiCapabilityMode = AiCapabilityMode.SEARCH,
    val showPromptSuggestions: Boolean = true,
    val language: AppLanguage = AppLanguage.INDONESIAN
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val RESPONSE_STYLE = stringPreferencesKey("response_style")
        val DEFAULT_CAPABILITY = stringPreferencesKey("default_capability_mode")
        val SHOW_SUGGESTIONS = booleanPreferencesKey("show_prompt_suggestions")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
    }

    val settingsFlow: Flow<OctaSettings> = context.dataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { name ->
            AppThemeMode.entries.firstOrNull { it.name == name }
        } ?: AppThemeMode.LIGHT

        val style = prefs[Keys.RESPONSE_STYLE]?.let { name ->
            AiResponseStyle.entries.firstOrNull { it.name == name }
        } ?: AiResponseStyle.BALANCED

        val capability = prefs[Keys.DEFAULT_CAPABILITY]?.let { name ->
            AiCapabilityMode.entries.firstOrNull { it.name == name }
        } ?: AiCapabilityMode.SEARCH

        val showSuggestions = prefs[Keys.SHOW_SUGGESTIONS] ?: true

        val language = prefs[Keys.APP_LANGUAGE]?.let { name ->
            AppLanguage.entries.firstOrNull { it.name == name }
        } ?: AppLanguage.INDONESIAN

        OctaSettings(
            themeMode = theme,
            responseStyle = style,
            defaultCapabilityMode = capability,
            showPromptSuggestions = showSuggestions,
            language = language
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setResponseStyle(style: AiResponseStyle) {
        context.dataStore.edit { prefs ->
            prefs[Keys.RESPONSE_STYLE] = style.name
        }
    }

    suspend fun setDefaultCapabilityMode(mode: AiCapabilityMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_CAPABILITY] = mode.name
        }
    }

    suspend fun setShowPromptSuggestions(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHOW_SUGGESTIONS] = enabled
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.name
        }
    }
}
