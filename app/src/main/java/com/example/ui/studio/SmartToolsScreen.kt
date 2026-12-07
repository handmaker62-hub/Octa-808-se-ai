package com.example.ui.studio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.cloud.CloudSavedNote
import com.example.data.cloud.CloudUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartToolsScreen(
    viewModel: OctaStudioViewModel,
    notesState: CloudUiState<List<CloudSavedNote>>,
    activeLanguage: AppLanguage,
    onBack: () -> Unit,
    onSaveNoteToCloud: (title: String, content: String, category: String) -> Unit,
    onOpenCloudWorkspace: () -> Unit
) {
    val state by viewModel.smartToolsState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.selectDocument(uri)
        }
    }

    val currentNotes = (notesState as? CloudUiState.Success)?.data.orEmpty()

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
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("smart_tools_back")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Dokumen, Skor & Pencarian",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Multimodal File • Structured JSON • Semantic Match",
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
                        text = { Text("Dokumen") },
                        icon = { Icon(Icons.Rounded.Description, contentDescription = null) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Sortir Skor") },
                        icon = { Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Cocokkan") },
                        icon = { Icon(Icons.Rounded.ManageSearch, contentDescription = null) }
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
                            OutlinedButton(
                                onClick = {
                                    docPicker.launch(
                                        arrayOf(
                                            "application/pdf",
                                            "text/plain",
                                            "text/csv",
                                            "text/markdown",
                                            "application/json"
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("pick_doc_button")
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null)
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    state.selectedDocName?.let {
                                        "Berkas: $it (${state.selectedDocSizeKb} KB)"
                                    } ?: "Pilih Dokumen (PDF, TXT, CSV, JSON)"
                                )
                            }

                            OutlinedTextField(
                                value = state.docInstruction,
                                onValueChange = viewModel::updateDocInstruction,
                                label = { Text("Pertanyaan / instruksi analisis") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("doc_instruction_input")
                            )

                            Button(
                                onClick = { viewModel.analyzeSelectedDocument(activeLanguage) },
                                enabled = state.selectedDocName != null &&
                                    state.docResult !is StudioUiState.Loading &&
                                    state.docResult !is StudioUiState.Streaming,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("analyze_doc_btn")
                            ) {
                                Text("Analisis Dokumen dengan Gemini")
                            }

                            when (val res = state.docResult) {
                                is StudioUiState.Idle -> Unit
                                is StudioUiState.Loading -> LoadingRow("Membaca dokumen...")
                                is StudioUiState.Streaming -> {
                                    ResultCard(res.text, null)
                                }
                                is StudioUiState.Error -> SmartErrorCard(res.message)
                                is StudioUiState.Success -> {
                                    ResultCard(res.data) {
                                        onSaveNoteToCloud(
                                            "Analisis: ${state.selectedDocName ?: "Dokumen"}",
                                            res.data,
                                            "Dokumen"
                                        )
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Ringkasan dokumen disimpan ke Cloud Notes.")
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            OutlinedTextField(
                                value = state.decisionGoal,
                                onValueChange = viewModel::updateDecisionGoal,
                                label = { Text("Tujuan keputusan") },
                                placeholder = { Text("Contoh: Memilih framework backend untuk aplikasi startup") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("decision_goal_input")
                            )
                            OutlinedTextField(
                                value = state.decisionCriteria,
                                onValueChange = viewModel::updateDecisionCriteria,
                                label = { Text("Kriteria penilaian") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = state.decisionOptions,
                                onValueChange = viewModel::updateDecisionOptions,
                                label = { Text("Daftar pilihan (satu per baris atau dipisah koma)") },
                                placeholder = { Text("Kotlin Ktor\nNode.js Fastify\nGo Fiber\nPython FastAPI") },
                                minLines = 3,
                                maxLines = 6,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("decision_options_input")
                            )
                            Button(
                                onClick = { viewModel.runDecisionScorer(activeLanguage) },
                                enabled = state.decisionResult !is StudioUiState.Loading,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("run_decision_btn")
                            ) {
                                Text("Sortir, Skor & Rekomendasikan")
                            }

                            when (val res = state.decisionResult) {
                                is StudioUiState.Idle -> Unit
                                is StudioUiState.Loading -> LoadingRow("Menghitung matriks skor terstruktur...")
                                is StudioUiState.Streaming -> Unit
                                is StudioUiState.Error -> SmartErrorCard(res.message)
                                is StudioUiState.Success -> {
                                    val matrix = res.data
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Pilihan Terbaik: ${matrix.topChoice}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = matrix.executiveSummary,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                    matrix.items.forEach { item ->
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "#${item.rank}  ${item.optionName}",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "${item.score}/100",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                LinearProgressIndicator(
                                                    progress = { item.score / 100f },
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                Text("Kelebihan: ${item.pros}", style = MaterialTheme.typography.bodySmall)
                                                Text("Kekurangan: ${item.cons}", style = MaterialTheme.typography.bodySmall)
                                                if (item.verdict.isNotBlank()) {
                                                    Text(
                                                        text = item.verdict,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Catatan Cloud tersedia: ${currentNotes.size}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                    OutlinedButton(
                                        onClick = onOpenCloudWorkspace,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text("Kelola Catatan")
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = state.smartMatchQuery,
                                onValueChange = viewModel::updateSmartMatchQuery,
                                label = { Text("Cari makna & cocokkan dengan catatan Anda") },
                                placeholder = { Text("Contoh: catatan tentang arsitektur atau ringkasan meeting") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("smart_match_query")
                            )

                            Button(
                                onClick = { viewModel.runSmartSearchAndMatch(currentNotes, activeLanguage) },
                                enabled = state.smartMatchQuery.isNotBlank() &&
                                    state.smartMatchResult !is StudioUiState.Loading,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("run_smart_match_btn")
                            ) {
                                Text("Cocokkan Catatan Secara Semantik")
                            }

                            when (val res = state.smartMatchResult) {
                                is StudioUiState.Idle -> Unit
                                is StudioUiState.Loading -> LoadingRow("Mencocokkan catatan cloud...")
                                is StudioUiState.Streaming -> Unit
                                is StudioUiState.Error -> SmartErrorCard(res.message)
                                is StudioUiState.Success -> {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = res.data.answerSummary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                    res.data.matches.forEach { m ->
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = m.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "${m.relevanceScore}%",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Text(m.matchReason, style = MaterialTheme.typography.bodySmall)
                                                if (m.snippet.isNotBlank()) {
                                                    Text(
                                                        text = m.snippet,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingRow(label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SmartErrorCard(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
        }
    }
}

@Composable
private fun ResultCard(text: String, onSave: (() -> Unit)?) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
            if (onSave != null) {
                OutlinedButton(
                    onClick = onSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Simpan ke Catatan Cloud")
                }
            }
        }
    }
}
