package com.example.ui.chat

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.AiReasoningTier
import com.example.ai.SearchGroundingOption
import com.example.data.AiCapabilityMode
import com.example.data.OctaSettings
import com.example.ui.components.GroundingSourcesBlock
import com.example.ui.components.OctaFramedTitle
import com.example.ui.components.OctaMessageContent
import com.example.ui.components.OctaPrismBadge
import com.example.ui.components.OctaSpectrumVisualizer
import com.example.ui.theme.LocalAppStrings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    uiState: ChatScreenUiState,
    settings: OctaSettings,
    onInputChanged: (String) -> Unit,
    onCapabilityModeSelected: (AiCapabilityMode) -> Unit,
    onGroundingSelected: (SearchGroundingOption) -> Unit,
    onReasoningTierSelected: (AiReasoningTier) -> Unit,
    onSendMessage: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onImageSelected: (android.net.Uri?) -> Unit,
    onClearImage: () -> Unit,
    onDocumentSelected: (android.net.Uri) -> Unit,
    onClearDocument: () -> Unit,
    onSaveSessionToCloud: () -> Unit,
    onNewChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStudioHub: () -> Unit,
    onOpenEmulator: (ChatMessage?) -> Unit,
    onExitApp: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboardManager = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val copiedLabel = stringResource(R.string.copied_to_clipboard)

    fun dismissSelectionAndKeyboard() {
        try {
            textToolbar.hide()
        } catch (_: Exception) {
        }
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImageSelected(uri)
        }
    }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onDocumentSelected(uri)
        }
    }

    val isGenerating = uiState.turnState is AiTurnState.Loading || uiState.turnState is AiTurnState.Streaming

    LaunchedEffect(uiState.messages.size, uiState.messages.lastOrNull()?.text?.length) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    OctaFramedTitle(compact = true)
                },
                actions = {
                    if (uiState.messages.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onSaveSessionToCloud()
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Sesi disimpan ke Cloud Firestore.")
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("save_cloud_session_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = "Simpan ke Cloud",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                dismissSelectionAndKeyboard()
                                onNewChat()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("new_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddComment,
                                contentDescription = stringResource(R.string.action_new_chat),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            dismissSelectionAndKeyboard()
                            onOpenSettings()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.action_settings),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            dismissSelectionAndKeyboard()
                            onExitApp()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("exit_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                            contentDescription = stringResource(R.string.action_exit),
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
            Row(
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    // Compact grounding & reasoning options bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = uiState.groundingOption == SearchGroundingOption.GOOGLE_SEARCH,
                            onClick = {
                                val next = if (uiState.groundingOption == SearchGroundingOption.GOOGLE_SEARCH) {
                                    SearchGroundingOption.OFF
                                } else {
                                    SearchGroundingOption.GOOGLE_SEARCH
                                }
                                onGroundingSelected(next)
                            },
                            enabled = !isGenerating,
                            leadingIcon = {
                                Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Google Search") }
                        )
                        FilterChip(
                            selected = uiState.groundingOption == SearchGroundingOption.GOOGLE_MAPS,
                            onClick = {
                                val next = if (uiState.groundingOption == SearchGroundingOption.GOOGLE_MAPS) {
                                    SearchGroundingOption.OFF
                                } else {
                                    SearchGroundingOption.GOOGLE_MAPS
                                }
                                onGroundingSelected(next)
                            },
                            enabled = !isGenerating,
                            leadingIcon = {
                                Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Google Maps") }
                        )
                        FilterChip(
                            selected = uiState.reasoningTier == AiReasoningTier.DEEP,
                            onClick = {
                                val next = if (uiState.reasoningTier == AiReasoningTier.DEEP) {
                                    AiReasoningTier.STANDARD
                                } else {
                                    AiReasoningTier.DEEP
                                }
                                onReasoningTierSelected(next)
                            },
                            enabled = !isGenerating,
                            leadingIcon = {
                                Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(if (uiState.reasoningTier == AiReasoningTier.DEEP) "Argon Pro" else "Mode Cepat") }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        if (uiState.messages.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                OctaSpectrumVisualizer(
                                    isActive = isGenerating,
                                    modifier = Modifier.fillMaxSize(),
                                    barCount = 31,
                                    interactive = true,
                                    fillParent = true
                                )
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(
                                    items = uiState.messages,
                                    key = { it.id }
                                ) { message ->
                                    ChatMessageItem(
                                        message = message,
                                        onCopy = { text ->
                                            clipboardManager.setText(AnnotatedString(text))
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar(copiedLabel)
                                            }
                                        },
                                        onOpenInEmulator = {
                                            dismissSelectionAndKeyboard()
                                            onOpenEmulator(message)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    MinimalComposerDock(
                        inputText = uiState.inputText,
                        activeMode = uiState.activeCapabilityMode,
                        selectedImageUri = uiState.selectedImageUri,
                        selectedDocName = uiState.selectedDocName,
                        isGenerating = isGenerating,
                        onInputChanged = onInputChanged,
                        onPickImage = {
                            dismissSelectionAndKeyboard()
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearImage = onClearImage,
                        onPickDocument = {
                            dismissSelectionAndKeyboard()
                            docPickerLauncher.launch(
                                arrayOf(
                                    "application/pdf",
                                    "text/plain",
                                    "text/csv",
                                    "text/markdown",
                                    "application/json"
                                )
                            )
                        },
                        onClearDocument = onClearDocument,
                        onSend = {
                            dismissSelectionAndKeyboard()
                            onSendMessage()
                        }
                    )
                }

                RightCapabilityTabRail(
                    selectedMode = uiState.activeCapabilityMode,
                    enabled = !isGenerating,
                    onSelectMode = { mode ->
                        dismissSelectionAndKeyboard()
                        onCapabilityModeSelected(mode)
                    },
                    onOpenStudioHub = {
                        dismissSelectionAndKeyboard()
                        onOpenStudioHub()
                    },
                    onOpenEmulator = {
                        dismissSelectionAndKeyboard()
                        onOpenEmulator(null)
                    }
                )
            }
        }
    }
}

@Composable
private fun RightCapabilityTabRail(
    selectedMode: AiCapabilityMode,
    enabled: Boolean,
    onSelectMode: (AiCapabilityMode) -> Unit,
    onOpenStudioHub: () -> Unit,
    onOpenEmulator: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(74.dp)
            .fillMaxHeight()
            .padding(vertical = 8.dp, horizontal = 4.dp),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AiCapabilityMode.entries.forEach { mode ->
                val isSelected = mode == selectedMode
                val tabLabel = when (mode) {
                    AiCapabilityMode.SEARCH -> strings.tabSearch
                    AiCapabilityMode.CODE -> strings.tabCode
                    AiCapabilityMode.WEB -> strings.tabWeb
                    AiCapabilityMode.ANDROID -> strings.tabAndroid
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    } else {
                        Color.Transparent
                    },
                    border = if (isSelected) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = enabled) { onSelectMode(mode) }
                        .testTag("right_tab_${mode.name.lowercase()}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = modeIcon(mode),
                                contentDescription = mode.label,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = tabLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp
                                ),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(24.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenStudioHub)
                    .testTag("open_studio_hub_button")
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Studio AI",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Studio",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenEmulator)
                    .testTag("open_emulator_button")
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Devices,
                        contentDescription = strings.tabEmulator,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = strings.tabEmulator,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            lineHeight = 12.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun modeIcon(mode: AiCapabilityMode): ImageVector = when (mode) {
    AiCapabilityMode.SEARCH -> Icons.Rounded.Search
    AiCapabilityMode.CODE -> Icons.Rounded.Code
    AiCapabilityMode.WEB -> Icons.Rounded.Language
    AiCapabilityMode.ANDROID -> Icons.Rounded.PhoneAndroid
}

@Composable
private fun ChatMessageItem(
    message: ChatMessage,
    onCopy: (String) -> Unit,
    onOpenInEmulator: () -> Unit
) {
    if (message.isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 20.dp,
                    topEnd = 6.dp,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                ),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)
                ),
                modifier = Modifier.widthIn(max = 500.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (message.imageUri != null) {
                        AsyncImage(
                            model = message.imageUri,
                            contentDescription = "Gambar yang dikirim ke Octa 808 SE AI",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    if (!message.attachedDocName.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(message.attachedDocName, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    SelectionContainer {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    } else {
        val containerColor = if (message.isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
        val borderColor = if (message.isError) {
            MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }
        val textColor = if (message.isError) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = 6.dp,
                topEnd = 20.dp,
                bottomStart = 20.dp,
                bottomEnd = 20.dp
            ),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (message.isError) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            OctaPrismBadge(size = 22.dp)
                        }
                        Text(
                            text = if (message.isError) {
                                "Kendala Octa 808 SE AI"
                            } else {
                                "Octa 808 SE AI • ${message.capabilityMode.shortLabel}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (message.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }

                    if (!message.isStreaming && message.text.isNotBlank()) {
                        IconButton(
                            onClick = { onCopy(message.text) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("copy_message_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.action_copy),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (message.isStreaming && message.text.isEmpty()) {
                    OctaSpectrumVisualizer(
                        isActive = true,
                        height = 54.dp,
                        barCount = 23,
                        interactive = false
                    )
                } else {
                    OctaMessageContent(
                        text = message.text,
                        textColor = textColor,
                        onCopyCode = onCopy,
                        isSelectable = !message.isStreaming
                    )
                    val grounding = message.groundingInfo
                    if (grounding != null && grounding.hasAny && !message.isStreaming) {
                        GroundingSourcesBlock(grounding = grounding)
                    }
                    if (!message.isError &&
                        !message.isStreaming &&
                        message.text.isNotBlank() &&
                        message.capabilityMode != AiCapabilityMode.SEARCH
                    ) {
                        OutlinedButton(
                            onClick = onOpenInEmulator,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_emulator_msg_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Devices,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "  ${LocalAppStrings.current.openInEmulator}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalComposerDock(
    inputText: String,
    activeMode: AiCapabilityMode,
    selectedImageUri: android.net.Uri?,
    selectedDocName: String?,
    isGenerating: Boolean,
    onInputChanged: (String) -> Unit,
    onPickImage: () -> Unit,
    onClearImage: () -> Unit,
    onPickDocument: () -> Unit,
    onClearDocument: () -> Unit,
    onSend: () -> Unit
) {
    val strings = LocalAppStrings.current
    val dynamicHint = when (activeMode) {
        AiCapabilityMode.SEARCH -> strings.hintSearch
        AiCapabilityMode.CODE -> strings.hintCode
        AiCapabilityMode.WEB -> strings.hintWeb
        AiCapabilityMode.ANDROID -> strings.hintAndroid
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (selectedImageUri != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(8.dp)
            ) {
                AsyncImage(
                    model = selectedImageUri,
                    contentDescription = "Pratinjau gambar terpilih",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Text(
                    text = "Gambar terlampir",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onClearImage,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("remove_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_remove_image)
                    )
                }
            }
        }

        if (!selectedDocName.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = selectedDocName,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(
                    onClick = onClearDocument,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Hapus berkas")
                }
            }
        }

        val primary = MaterialTheme.colorScheme.primary
        val secondary = MaterialTheme.colorScheme.secondary

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onPickImage,
                enabled = !isGenerating,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("attach_image_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = stringResource(R.string.action_attach_image),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onPickDocument,
                enabled = !isGenerating,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("attach_doc_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = "Lampirkan dokumen",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(colors = listOf(primary, secondary))
                ),
                tonalElevation = 2.dp,
                modifier = Modifier.weight(1f)
            ) {
                TextField(
                    value = inputText,
                    onValueChange = onInputChanged,
                    placeholder = {
                        Text(
                            text = dynamicHint,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    maxLines = 4,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_input_field")
                )
            }

            val canSend = !isGenerating &&
                (inputText.isNotBlank() || selectedImageUri != null || selectedDocName != null)
            FilledIconButton(
                onClick = onSend,
                enabled = canSend,
                shape = RoundedCornerShape(12.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(R.string.action_send)
                )
            }
        }
    }
}
