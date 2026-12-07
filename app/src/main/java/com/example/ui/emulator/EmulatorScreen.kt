package com.example.ui.emulator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AiCapabilityMode
import com.example.ui.chat.EmulatorPreviewState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppStrings
import kotlinx.coroutines.launch

private val emulatorModes = listOf(
    AiCapabilityMode.CODE,
    AiCapabilityMode.WEB,
    AiCapabilityMode.ANDROID
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmulatorScreen(
    state: EmulatorPreviewState,
    onSelectMode: (AiCapabilityMode) -> Unit,
    onUpdateSourceText: (String) -> Unit,
    onBack: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboardManager = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    val copiedLabel = stringResource(R.string.copied_to_clipboard)

    fun dismissSelectionAndKeyboard() {
        try {
            textToolbar.hide()
        } catch (_: Exception) {
        }
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    // 0 = Pratinjau Emulator, 1 = Editor Kode
    var subTabIndex by remember { mutableIntStateOf(0) }
    var draftText by remember(state.mode, state.sourceText) {
        mutableStateOf(state.sourceText)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = {
                            dismissSelectionAndKeyboard()
                            onBack()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("emulator_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.nav_back)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = LocalAppStrings.current.emulatorTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = state.sourceTitle.ifBlank { state.mode.label },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val textToCopy = state.sourceText.ifBlank { draftText }
                            if (textToCopy.isNotBlank()) {
                                clipboardManager.setText(AnnotatedString(textToCopy))
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(copiedLabel)
                                }
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("emulator_copy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy),
                            tint = MaterialTheme.colorScheme.primary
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
                    .widthIn(max = 860.dp)
                    .fillMaxSize()
            ) {
                // 3-Mode Emulator Switcher: Penulisan Kode | Pembuat Website | Pembuat Android
                val selectedModeIdx = emulatorModes.indexOf(state.mode).coerceAtLeast(0)
                TabRow(
                    selectedTabIndex = selectedModeIdx,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    emulatorModes.forEach { mode ->
                        val selected = mode == state.mode
                        Tab(
                            selected = selected,
                            onClick = {
                                dismissSelectionAndKeyboard()
                                onSelectMode(mode)
                            },
                            icon = {
                                Icon(
                                    imageVector = emulatorModeIcon(mode),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            text = {
                                Text(
                                    text = mode.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.testTag("emulator_tab_${mode.name.lowercase()}")
                        )
                    }
                }

                // Pratinjau Emulator vs Editor Kode Sub-Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubViewToggleButton(
                        selected = subTabIndex == 0,
                        icon = Icons.Rounded.Visibility,
                        label = "Layar Emulator",
                        onClick = {
                            dismissSelectionAndKeyboard()
                            subTabIndex = 0
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("emulator_subtab_preview")
                    )
                    SubViewToggleButton(
                        selected = subTabIndex == 1,
                        icon = Icons.Rounded.EditNote,
                        label = "Editor Kode",
                        onClick = {
                            dismissSelectionAndKeyboard()
                            subTabIndex = 1
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("emulator_subtab_editor")
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (subTabIndex == 1) {
                        CodeEditorPane(
                            mode = state.mode,
                            draftText = draftText,
                            onDraftChanged = { draftText = it },
                            onApplyToEmulator = {
                                dismissSelectionAndKeyboard()
                                onUpdateSourceText(draftText)
                                subTabIndex = 0
                            }
                        )
                    } else {
                        when (state.mode) {
                            AiCapabilityMode.WEB -> WebEmulatorPane(
                                sourceText = state.sourceText,
                                onSwitchToEditor = {
                                    dismissSelectionAndKeyboard()
                                    subTabIndex = 1
                                }
                            )
                            AiCapabilityMode.ANDROID -> AndroidEmulatorPane(
                                sourceText = state.sourceText,
                                onSwitchToEditor = {
                                    dismissSelectionAndKeyboard()
                                    subTabIndex = 1
                                }
                            )
                            else -> CodeEmulatorPane(
                                sourceText = state.sourceText,
                                onCopyCode = { code ->
                                    clipboardManager.setText(AnnotatedString(code))
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(copiedLabel)
                                    }
                                },
                                onSwitchToEditor = {
                                    dismissSelectionAndKeyboard()
                                    subTabIndex = 1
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
private fun SubViewToggleButton(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CodeEditorPane(
    mode: AiCapabilityMode,
    draftText: String,
    onDraftChanged: (String) -> Unit,
    onApplyToEmulator: () -> Unit
) {
    val hint = when (mode) {
        AiCapabilityMode.WEB -> "Tempel atau tulis kode HTML, CSS, atau JavaScript di sini..."
        AiCapabilityMode.ANDROID -> "Tempel atau tulis kode Jetpack Compose / XML Android di sini..."
        else -> "Tempel atau tulis kode JavaScript, HTML, Python, SQL, atau Kotlin di sini..."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = draftText,
            onValueChange = onDraftChanged,
            placeholder = { Text(hint) },
            textStyle = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 13.sp,
                lineHeight = 19.sp
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("emulator_code_editor")
        )
        Button(
            onClick = onApplyToEmulator,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("emulator_apply_code_button")
        ) {
            Text(
                text = "Terapkan & Jalankan di Emulator",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun emulatorModeIcon(mode: AiCapabilityMode): ImageVector = when (mode) {
    AiCapabilityMode.CODE -> Icons.Rounded.Code
    AiCapabilityMode.WEB -> Icons.Rounded.Language
    AiCapabilityMode.ANDROID -> Icons.Rounded.PhoneAndroid
    AiCapabilityMode.SEARCH -> Icons.Rounded.Code
}
