package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.signOutUser
import com.example.core.configureAppCheck
import com.example.ui.CreatorViewModel
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AdvisorChatScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.CreatorPilotTheme
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioSurface
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class StudioTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    ADVISOR("AI Chat", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_advisor"),
    STUDIO("Studio", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_studio"),
    SCHEDULE("Queue", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_schedule"),
    ACCOUNTS("Accounts", Icons.Rounded.ManageAccounts, Icons.Outlined.ManageAccounts, "nav_accounts")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI/ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge and render UI
        enableEdgeToEdge()
        setContent {
            CreatorPilotTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = ObsidianBg) {
                    CreatorPilotRoot()
                }
            }
        }
    }
}

@Composable
fun CreatorPilotRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            CreatorStudioApp(
                currentUserId = user.uid,
                userEmail = user.email,
                displayName = user.displayName
            )
        }
    }
}

@Composable
private fun CreatorStudioApp(
    currentUserId: String,
    userEmail: String?,
    displayName: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: CreatorViewModel = viewModel(
        key = currentUserId,
        factory = CreatorViewModel.provideFactory(context, displayName)
    )

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val accounts by viewModel.socialAccounts.collectAsStateWithLifecycle()
    val posts by viewModel.scheduledPosts.collectAsStateWithLifecycle()
    val audits by viewModel.auditSuggestions.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val attachedChatVideo by viewModel.attachedChatVideo.collectAsStateWithLifecycle()
    val videoUrisByMessage by viewModel.lastChatVideoUriByMessage.collectAsStateWithLifecycle()
    val chatBusy by viewModel.chatBusy.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val auditState by viewModel.auditState.collectAsStateWithLifecycle()
    val studioVideo by viewModel.studioVideo.collectAsStateWithLifecycle()
    val packState by viewModel.studioPackState.collectAsStateWithLifecycle()
    val analysisState by viewModel.videoAnalysisState.collectAsStateWithLifecycle()
    val thumbnailState by viewModel.thumbnailState.collectAsStateWithLifecycle()
    val savedApiKey by viewModel.savedYouTubeApiKey.collectAsStateWithLifecycle()
    val savedChannelInput by viewModel.savedYouTubeChannelInput.collectAsStateWithLifecycle()
    val liveYouTubeState by viewModel.liveYouTubeState.collectAsStateWithLifecycle()
    val toastEvent by viewModel.toastEvent.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(StudioTab.HOME) }
    var advisorOpenAudit by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastEvent) {
        toastEvent?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeToast()
        }
    }

    BackHandler(enabled = currentTab != StudioTab.HOME) {
        currentTab = StudioTab.HOME
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = StudioSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab == StudioTab.ADVISOR) advisorOpenAudit = false
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CrimsonPrimary,
                                    selectedTextColor = CrimsonPrimary,
                                    indicatorColor = CrimsonContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = StudioSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab == StudioTab.ADVISOR) advisorOpenAudit = false
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(ObsidianBg)
                ) {
                    when (currentTab) {
                        StudioTab.HOME -> HomeScreen(
                            profile = profile,
                            accounts = accounts,
                            posts = posts,
                            audits = audits,
                            onNavigateToAdvisor = { openAudit ->
                                advisorOpenAudit = openAudit
                                currentTab = StudioTab.ADVISOR
                            },
                            onNavigateToStudio = { currentTab = StudioTab.STUDIO },
                            onNavigateToSchedule = { currentTab = StudioTab.SCHEDULE },
                            onNavigateToAccounts = { currentTab = StudioTab.ACCOUNTS }
                        )
                        StudioTab.ADVISOR -> AdvisorChatScreen(
                            initialShowAudit = advisorOpenAudit,
                            messages = chatMessages,
                            audits = audits,
                            attachedVideo = attachedChatVideo,
                            videoUrisByMessage = videoUrisByMessage,
                            chatBusy = chatBusy,
                            chatError = chatError,
                            auditState = auditState,
                            onSendMessage = viewModel::sendChatMessage,
                            onAttachVideo = { uri -> viewModel.attachVideoToChat(context, uri) },
                            onRemoveVideo = viewModel::removeChatVideo,
                            onApproveAction = viewModel::approveChatAction,
                            onCancelAction = viewModel::cancelChatAction,
                            onClearChatError = viewModel::clearChatError,
                            onRunAudit = viewModel::runChannelAudit,
                            onApplyAudit = viewModel::applyAuditSuggestion,
                            onDismissAudit = viewModel::dismissAuditSuggestion
                        )
                        StudioTab.STUDIO -> StudioScreen(
                            studioVideo = studioVideo,
                            packState = packState,
                            analysisState = analysisState,
                            thumbnailState = thumbnailState,
                            onAttachVideo = { uri -> viewModel.attachVideoToStudio(context, uri) },
                            onRemoveVideo = viewModel::removeStudioVideo,
                            onGeneratePack = viewModel::generateStudioPack,
                            onAnalyzeVideo = viewModel::analyzeStudioVideo,
                            onGenerateThumbnail = viewModel::generateAiThumbnail,
                            onSavePackToSchedule = viewModel::savePackAsScheduledPost
                        )
                        StudioTab.SCHEDULE -> ScheduleScreen(
                            posts = posts,
                            onMarkStatus = viewModel::markPostStatus,
                            onDeletePost = viewModel::deletePost,
                            onOpenAdvisor = {
                                advisorOpenAudit = false
                                currentTab = StudioTab.ADVISOR
                            }
                        )
                        StudioTab.ACCOUNTS -> AccountsScreen(
                            userEmail = userEmail,
                            profile = profile,
                            accounts = accounts,
                            savedApiKey = savedApiKey,
                            savedChannelInput = savedChannelInput,
                            liveYouTubeState = liveYouTubeState,
                            onUpdateProfile = viewModel::updateProfileSettings,
                            onUpdateAccount = viewModel::updateSocialAccount,
                            onSyncYouTubeApi = viewModel::saveAndSyncYouTubeApi,
                            onSignOut = { signOutUser(credentialManager, scope) }
                        )
                    }
                }
            }
        }
    }
}
