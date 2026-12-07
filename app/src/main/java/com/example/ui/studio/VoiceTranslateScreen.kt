package com.example.ui.studio

import android.Manifest
import android.content.pm.PackageManager
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.ui.components.OctaSpectrumVisualizer
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VoiceTranslateScreen(
    viewModel: OctaStudioViewModel,
    activeLanguage: AppLanguage,
    onBack: () -> Unit,
    onSaveNoteToCloud: (title: String, content: String, category: String) -> Unit
) {
    val state by viewModel.voiceState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var pendingMicAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    var ttsReady by remember { mutableStateOf(false) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }

    androidx.compose.runtime.LaunchedEffect(selectedTab) {
        if (selectedTab == 2 && ttsInstance == null) {
            ttsInstance = TextToSpeech(context) { status ->
                ttsReady = (status == TextToSpeech.SUCCESS)
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            ttsInstance?.stop()
            ttsInstance?.shutdown()
            ttsInstance = null
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingMicAction?.invoke()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Izin mikrofon diperlukan untuk fitur suara dan transkrip.")
            }
        }
        pendingMicAction = null
    }

    fun withMicPermission(action: () -> Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            action()
        } else {
            pendingMicAction = action
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.selectAudioFile(uri)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (state.isLiveActive) viewModel.stopLiveVoiceConversation()
                            onBack()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("voice_screen_back")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Suara, Transkrip & Terjemahan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Gemini Live • Transkrip Audio • Terjemahan",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxSize()
            ) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Suara Live") },
                        icon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Transkrip") },
                        icon = { Icon(Icons.Rounded.Mic, contentDescription = null) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Terjemahan") },
                        icon = { Icon(Icons.Rounded.Translate, contentDescription = null) }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Percakapan Suara Dua Arah (Gemini Live)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    OctaSpectrumVisualizer(
                                        isActive = state.isLiveActive || state.isLiveConnecting,
                                        height = 140.dp,
                                        barCount = 25,
                                        interactive = true
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                if (state.isLiveActive) {
                                                    viewModel.stopLiveVoiceConversation()
                                                } else {
                                                    withMicPermission {
                                                        viewModel.startLiveVoiceConversation(activeLanguage)
                                                    }
                                                }
                                            },
                                            enabled = !state.isLiveConnecting,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (state.isLiveActive) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    MaterialTheme.colorScheme.primary
                                                }
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .testTag("live_voice_toggle_btn")
                                        ) {
                                            if (state.isLiveConnecting) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(20.dp),
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    strokeWidth = 2.dp
                                                )
                                                Spacer(modifier = Modifier.size(8.dp))
                                                Text("Menghubungkan Gemini Live...")
                                            } else if (state.isLiveActive) {
                                                Icon(Icons.Rounded.CallEnd, contentDescription = null)
                                                Spacer(modifier = Modifier.size(8.dp))
                                                Text("Akhiri Sesi Live")
                                            } else {
                                                Icon(Icons.Rounded.Call, contentDescription = null)
                                                Spacer(modifier = Modifier.size(8.dp))
                                                Text("Mulai Bicara dengan Gemini Live")
                                            }
                                        }
                                    }
                                }
                            }

                            if (!state.liveError.isNullOrBlank()) {
                                ErrorBanner(state.liveError!!)
                            }

                            if (state.liveLines.isNotEmpty()) {
                                Text(
                                    text = "Transkrip Percakapan Langsung",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                state.liveLines.forEach { line ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (line.isUser) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = if (line.isUser) "Anda" else "Octa Live AI",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = line.text,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (state.isRecordingAudio) {
                                            viewModel.stopAudioRecordingAndLoad()
                                        } else {
                                            withMicPermission {
                                                viewModel.startAudioRecording()
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (state.isRecordingAudio) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("audio_record_toggle_btn")
                                ) {
                                    Icon(
                                        imageVector = if (state.isRecordingAudio) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(if (state.isRecordingAudio) "Stop Rekam" else "Rekam Suara")
                                }

                                OutlinedButton(
                                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                    enabled = !state.isRecordingAudio,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("audio_pick_file_btn")
                                ) {
                                    Icon(Icons.Rounded.AudioFile, contentDescription = null)
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Pilih File Audio")
                                }
                            }

                            if (!state.recordedAudioName.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Audio siap: ${state.recordedAudioName} (${state.recordedAudioSizeKb} KB)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Sertakan terjemahan ke ${activeLanguage.nativeLabel}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Switch(
                                    checked = state.translateAudioTranscript,
                                    onCheckedChange = viewModel::setTranslateAudioTranscript
                                )
                            }

                            Button(
                                onClick = { viewModel.runAudioTranscription(activeLanguage) },
                                enabled = !state.isRecordingAudio && !state.recordedAudioName.isNullOrBlank(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("run_transcribe_btn")
                            ) {
                                Text("Transkrip Audio dengan Gemini")
                            }

                            StudioTextResultCard(
                                state = state.audioTranscriptResult,
                                onSaveToCloud = { text ->
                                    onSaveNoteToCloud(
                                        "Transkrip: ${state.recordedAudioName ?: "Audio"}",
                                        text,
                                        "Transkrip"
                                    )
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Transkrip disimpan ke Catatan Cloud.")
                                    }
                                }
                            )
                        }

                        2 -> {
                            OutlinedTextField(
                                value = state.liveTranslateSourceText,
                                onValueChange = viewModel::updateLiveTranslateSourceText,
                                label = { Text("Teks yang akan diterjemahkan") },
                                placeholder = { Text("Ketik atau tempel kalimat dalam bahasa apa pun...") },
                                minLines = 3,
                                maxLines = 6,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("live_translate_input")
                            )

                            Text(
                                text = "Bahasa Tujuan",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AppLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = state.liveTranslateTargetLang == lang,
                                        onClick = { viewModel.updateLiveTranslateTargetLang(lang) },
                                        label = { Text("${lang.code} • ${lang.nativeLabel}") }
                                    )
                                }
                            }

                            Button(
                                onClick = viewModel::runLiveTranslation,
                                enabled = state.liveTranslateSourceText.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("run_live_translate_btn")
                            ) {
                                Icon(Icons.Rounded.Translate, contentDescription = null)
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Terjemahkan Sekarang")
                            }

                            val speakLocale = when (state.liveTranslateTargetLang) {
                                AppLanguage.INDONESIAN -> Locale("id", "ID")
                                AppLanguage.ENGLISH -> Locale.US
                                AppLanguage.MALAY -> Locale("ms", "MY")
                                AppLanguage.JAPANESE -> Locale.JAPAN
                                AppLanguage.ARABIC -> Locale("ar", "SA")
                            }

                            StudioTextResultCard(
                                state = state.liveTranslateResult,
                                onSpeak = { translated ->
                                    val activeTts = ttsInstance
                                    if (ttsReady && activeTts != null) {
                                        activeTts.language = speakLocale
                                        activeTts.speak(translated, TextToSpeech.QUEUE_FLUSH, null, "octa_tts")
                                    } else {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Text-to-Speech belum siap di perangkat ini.")
                                        }
                                    }
                                },
                                onSaveToCloud = { translated ->
                                    onSaveNoteToCloud(
                                        "Terjemahan (${state.liveTranslateTargetLang.code})",
                                        translated,
                                        "Terjemahan"
                                    )
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Terjemahan disimpan ke Catatan Cloud.")
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioTextResultCard(
    state: StudioUiState<String>,
    onSpeak: ((String) -> Unit)? = null,
    onSaveToCloud: (String) -> Unit
) {
    when (state) {
        is StudioUiState.Idle -> Unit
        is StudioUiState.Loading -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                Text("Memproses dengan Gemini...", style = MaterialTheme.typography.bodyMedium)
            }
        }

        is StudioUiState.Streaming -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.text,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        is StudioUiState.Error -> ErrorBanner(state.message)

        is StudioUiState.Success -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = state.data,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onSpeak != null) {
                            OutlinedButton(
                                onClick = { onSpeak(state.data) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Ucapkan")
                            }
                        }
                        OutlinedButton(
                            onClick = { onSaveToCloud(state.data) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Simpan Cloud")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}
