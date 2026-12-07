package com.example.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.SearchGroundingOption
import com.example.auth.authStateFlow
import com.example.data.cloud.OctaCloudViewModel
import com.example.ui.about.AboutScreen
import com.example.ui.about.LegalDocumentScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.chat.ChatScreen
import com.example.ui.chat.OctaViewModel
import com.example.ui.closing.ClosingScreen
import com.example.ui.cloud.CloudWorkspaceScreen
import com.example.ui.emulator.EmulatorScreen
import com.example.ui.game.OctaArcadeGameScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.studio.ImageStudioScreen
import com.example.ui.studio.OctaStudioHubScreen
import com.example.ui.studio.OctaStudioViewModel
import com.example.ui.studio.SmartToolsScreen
import com.example.ui.studio.VoiceTranslateScreen
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.OctaTheme
import com.example.ui.theme.stringsForLanguage
import com.example.ui.welcome.WelcomeScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object OctaRoutes {
    const val WELCOME = "welcome"
    const val WORKSPACE = "workspace"
    const val CHAT = "chat"
    const val STUDIO_HUB = "studio_hub"
    const val IMAGE_STUDIO = "image_studio"
    const val VOICE_TRANSLATE = "voice_translate"
    const val SMART_TOOLS = "smart_tools"
    const val GAME = "game"
    const val CLOUD_WORKSPACE = "cloud_workspace"
    const val EMULATOR = "emulator"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val CLOSING = "closing"
    const val LEGAL_DETAIL = "legal/{entityId}"

    fun legalDetail(entityId: String): String = "legal/$entityId"
}

@Composable
fun OctaApp(
    viewModel: OctaViewModel = viewModel()
) {
    val rootNavController = rememberNavController()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currentUser by produceState<FirebaseUser?>(initialValue = null) {
        val firebaseAuth = withContext(Dispatchers.IO) { Firebase.auth }
        value = firebaseAuth.currentUser
        firebaseAuth.authStateFlow().collect { user ->
            value = user
        }
    }

    CompositionLocalProvider(LocalAppStrings provides stringsForLanguage(settings.language)) {
        OctaTheme(themeMode = settings.themeMode) {
            NavHost(
                navController = rootNavController,
                startDestination = OctaRoutes.WELCOME
            ) {
                composable(OctaRoutes.WELCOME) {
                    WelcomeScreen(
                        selectedLanguage = settings.language,
                        onSelectLanguage = viewModel::setLanguage,
                        onStartClick = {
                            rootNavController.navigate(OctaRoutes.WORKSPACE) {
                                popUpTo(OctaRoutes.WELCOME) { inclusive = true }
                            }
                        },
                        onOpenAbout = {
                            rootNavController.navigate(OctaRoutes.ABOUT)
                        },
                        onExitClick = {
                            rootNavController.navigate(OctaRoutes.CLOSING) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }

                composable(OctaRoutes.WORKSPACE) {
                    val user = currentUser
                    if (user == null) {
                        AuthScreen(
                            onAuthSuccess = { /* Reactive authStateFlow transitions automatically */ },
                            onExitClick = {
                                rootNavController.navigate(OctaRoutes.CLOSING) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    } else {
                        key(user.uid) {
                            AuthenticatedOctaWorkspace(
                                user = user,
                                octaViewModel = viewModel,
                                onExitApp = {
                                    rootNavController.navigate(OctaRoutes.CLOSING) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            )
                        }
                    }
                }

                composable(OctaRoutes.CLOSING) {
                    ClosingScreen()
                }

                composable(OctaRoutes.ABOUT) {
                    AboutScreen(
                        onBack = { rootNavController.popBackStack() },
                        onOpenLegalDocument = { entityId ->
                            rootNavController.navigate(OctaRoutes.legalDetail(entityId))
                        }
                    )
                }

                composable(
                    route = OctaRoutes.LEGAL_DETAIL,
                    arguments = listOf(navArgument("entityId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val entityId = backStackEntry.arguments?.getString("entityId").orEmpty()
                    LegalDocumentScreen(
                        entityId = entityId,
                        onBack = { rootNavController.popBackStack() }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedOctaWorkspace(
    user: FirebaseUser,
    octaViewModel: OctaViewModel,
    onExitApp: () -> Unit
) {
    val navController = rememberNavController()
    val cloudViewModel: OctaCloudViewModel = viewModel(
        key = user.uid,
        factory = OctaCloudViewModel.provideFactory(user.uid)
    )
    val studioViewModel: OctaStudioViewModel = viewModel(key = "studio_${user.uid}")

    val settings by octaViewModel.settings.collectAsStateWithLifecycle()
    val chatState by octaViewModel.chatState.collectAsStateWithLifecycle()
    val emulatorState by octaViewModel.emulatorState.collectAsStateWithLifecycle()
    val notesState by cloudViewModel.notesState.collectAsStateWithLifecycle()
    val scoresState by cloudViewModel.gameScoresState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = OctaRoutes.CHAT
    ) {
        composable(OctaRoutes.CHAT) {
            ChatScreen(
                uiState = chatState,
                settings = settings,
                onInputChanged = octaViewModel::onInputChanged,
                onCapabilityModeSelected = octaViewModel::onCapabilityModeSelected,
                onGroundingSelected = octaViewModel::onGroundingOptionSelected,
                onReasoningTierSelected = octaViewModel::onReasoningTierSelected,
                onSendMessage = octaViewModel::sendMessage,
                onSuggestionClick = octaViewModel::sendPromptSuggestion,
                onImageSelected = octaViewModel::onImageSelected,
                onClearImage = octaViewModel::clearSelectedImage,
                onDocumentSelected = octaViewModel::onDocumentSelected,
                onClearDocument = octaViewModel::clearSelectedDocument,
                onSaveSessionToCloud = {
                    val snapshot = octaViewModel.buildSessionSnapshotForCloud()
                    if (snapshot != null) {
                        cloudViewModel.saveChatSession(
                            title = snapshot.first,
                            mode = chatState.activeCapabilityMode.name,
                            transcript = snapshot.second,
                            messageCount = snapshot.third
                        )
                    }
                },
                onNewChat = octaViewModel::startNewChat,
                onOpenSettings = { navController.navigate(OctaRoutes.SETTINGS) },
                onOpenStudioHub = { navController.navigate(OctaRoutes.STUDIO_HUB) },
                onOpenEmulator = { message ->
                    octaViewModel.openEmulator(message)
                    navController.navigate(OctaRoutes.EMULATOR)
                },
                onExitApp = onExitApp
            )
        }

        composable(OctaRoutes.STUDIO_HUB) {
            OctaStudioHubScreen(
                userEmail = user.email,
                onBack = { navController.popBackStack() },
                onOpenImageStudio = { navController.navigate(OctaRoutes.IMAGE_STUDIO) },
                onOpenVoiceTranslate = { navController.navigate(OctaRoutes.VOICE_TRANSLATE) },
                onOpenSmartTools = { navController.navigate(OctaRoutes.SMART_TOOLS) },
                onOpenGame = { navController.navigate(OctaRoutes.GAME) },
                onOpenCloudWorkspace = { navController.navigate(OctaRoutes.CLOUD_WORKSPACE) },
                onOpenChatWithMaps = {
                    octaViewModel.onGroundingOptionSelected(SearchGroundingOption.GOOGLE_MAPS)
                    navController.popBackStack(OctaRoutes.CHAT, inclusive = false)
                }
            )
        }

        composable(OctaRoutes.IMAGE_STUDIO) {
            ImageStudioScreen(
                viewModel = studioViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(OctaRoutes.VOICE_TRANSLATE) {
            VoiceTranslateScreen(
                viewModel = studioViewModel,
                activeLanguage = settings.language,
                onBack = { navController.popBackStack() },
                onSaveNoteToCloud = cloudViewModel::addNote
            )
        }

        composable(OctaRoutes.SMART_TOOLS) {
            SmartToolsScreen(
                viewModel = studioViewModel,
                notesState = notesState,
                activeLanguage = settings.language,
                onBack = { navController.popBackStack() },
                onSaveNoteToCloud = cloudViewModel::addNote,
                onOpenCloudWorkspace = { navController.navigate(OctaRoutes.CLOUD_WORKSPACE) }
            )
        }

        composable(OctaRoutes.GAME) {
            OctaArcadeGameScreen(
                cloudScoresState = scoresState,
                onSaveScore = cloudViewModel::saveGameScore,
                onBack = { navController.popBackStack() }
            )
        }

        composable(OctaRoutes.CLOUD_WORKSPACE) {
            CloudWorkspaceScreen(
                cloudViewModel = cloudViewModel,
                userDisplayName = user.displayName,
                userEmail = user.email,
                onBack = { navController.popBackStack() },
                onLoadChatTranscript = { sess ->
                    octaViewModel.loadCloudSession(sess)
                    navController.popBackStack(OctaRoutes.CHAT, inclusive = false)
                }
            )
        }

        composable(OctaRoutes.EMULATOR) {
            EmulatorScreen(
                state = emulatorState,
                onSelectMode = octaViewModel::setEmulatorMode,
                onUpdateSourceText = octaViewModel::updateEmulatorSourceText,
                onBack = { navController.popBackStack() }
            )
        }

        composable(OctaRoutes.SETTINGS) {
            SettingsScreen(
                settings = settings,
                hasMessages = chatState.messages.isNotEmpty(),
                onBack = { navController.popBackStack() },
                onSelectThemeMode = octaViewModel::setThemeMode,
                onSelectResponseStyle = octaViewModel::setResponseStyle,
                onSelectDefaultCapabilityMode = octaViewModel::setDefaultCapabilityMode,
                onTogglePromptSuggestions = octaViewModel::setShowPromptSuggestions,
                onClearChatHistory = octaViewModel::startNewChat,
                onOpenAbout = { navController.navigate(OctaRoutes.ABOUT) }
            )
        }

        composable(OctaRoutes.ABOUT) {
            AboutScreen(
                onBack = { navController.popBackStack() },
                onOpenLegalDocument = { entityId ->
                    navController.navigate(OctaRoutes.legalDetail(entityId))
                }
            )
        }

        composable(
            route = OctaRoutes.LEGAL_DETAIL,
            arguments = listOf(navArgument("entityId") { type = NavType.StringType })
        ) { backStackEntry ->
            val entityId = backStackEntry.arguments?.getString("entityId").orEmpty()
            LegalDocumentScreen(
                entityId = entityId,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
