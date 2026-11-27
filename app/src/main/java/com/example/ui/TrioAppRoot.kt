package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.TrioRepository
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.model.SecretMessage
import com.example.model.UiState
import com.example.notifications.SecretNotificationHelper
import com.example.ui.components.EnvelopeReaderModal
import com.example.ui.components.FloatingGlassBanner
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.SentEnvelopeOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ComposeSecretScreen
import com.example.ui.screens.DeleteMessageConfirmDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.ReportMessageDialog
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPure
import com.example.ui.theme.MidnightViolet
import com.example.ui.theme.NeonOrchid
import com.example.ui.theme.RoseQuartzGlow
import com.example.viewmodel.TrioSecretsViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

enum class TrioTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", "TRIO", Icons.Rounded.Home, Icons.Outlined.Home),
    SEND("send", "Send", Icons.Rounded.Create, Icons.Outlined.Create),
    INBOX("inbox", "Inboxes", Icons.Rounded.MarkEmailUnread, Icons.Outlined.MarkEmailUnread),
}

@Composable
fun TrioAppRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedTrioShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: "TRIO Friend",
            )
        }
    }
}

@Composable
private fun AuthenticatedTrioShell(
    currentUserId: String,
    userDisplayName: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: TrioSecretsViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TrioSecretsViewModel(
                    repository = TrioRepository(db),
                    currentUserId = currentUserId,
                    defaultSenderName = userDisplayName,
                )
            }
        },
    )

    val allSlots by viewModel.allInboxSlots.collectAsStateWithLifecycle()
    val messagesState by viewModel.inboxMessagesState.collectAsStateWithLifecycle()
    val selectedMember by viewModel.selectedInboxMember.collectAsStateWithLifecycle()
    val inboxFilter by viewModel.inboxFilter.collectAsStateWithLifecycle()
    val composeRecipient by viewModel.composeRecipient.collectAsStateWithLifecycle()
    val composeBody by viewModel.composeBody.collectAsStateWithLifecycle()
    val composeAnonymous by viewModel.composeAnonymous.collectAsStateWithLifecycle()
    val composeSenderName by viewModel.composeSenderName.collectAsStateWithLifecycle()
    val composeMoodTag by viewModel.composeMoodTag.collectAsStateWithLifecycle()
    val isSending by viewModel.isSending.collectAsStateWithLifecycle()
    val showSentAnimation by viewModel.showSentAnimation.collectAsStateWithLifecycle()
    val isMutatingInbox by viewModel.isMutatingInbox.collectAsStateWithLifecycle()
    val inAppBanner by viewModel.inAppBanner.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(TrioTab.HOME) }
    var openedMessage by remember { mutableStateOf<SecretMessage?>(null) }
    var deleteCandidate by remember { mutableStateOf<SecretMessage?>(null) }
    var reportCandidate by remember { mutableStateOf<SecretMessage?>(null) }

    var hasNotifPermission by remember {
        mutableStateOf(SecretNotificationHelper.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }
    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotifPermission = true
        }
    }

    LaunchedEffect(Unit) {
        SecretNotificationHelper.ensureChannel(context)
        viewModel.newMessageEvents.collect { newMsg ->
            SecretNotificationHelper.showNewSecretNotification(context, newMsg)
        }
    }

    LaunchedEffect(inAppBanner) {
        if (inAppBanner != null) {
            delay(5000)
            viewModel.dismissBanner()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    // Return to Home on system Back when on secondary tabs
    BackHandler(enabled = currentTab != TrioTab.HOME && openedMessage == null && showSentAnimation == null) {
        currentTab = TrioTab.HOME
    }

    val allMessages = (messagesState as? UiState.Success)?.data.orEmpty()
    val totalUnread = allMessages.count { !it.isReadBy(currentUserId) }

    // Keep openedMessage synced with live Firestore updates (e.g. read toggle)
    val syncedOpenedMessage = openedMessage?.let { opened ->
        allMessages.firstOrNull { it.id == opened.id } ?: opened
    }

    LiquidGlassBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(bottom = if (isWideScreen) 16.dp else 84.dp),
                    )
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .statusBarsPadding(),
                ) {
                    if (isWideScreen) {
                        TrioNavigationRail(
                            currentTab = currentTab,
                            totalUnread = totalUnread,
                            onSelectTab = { currentTab = it },
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (currentTab) {
                            TrioTab.HOME -> HomeScreen(
                                currentUserId = currentUserId,
                                userDisplayName = userDisplayName,
                                allSlots = allSlots,
                                inboxMessages = allMessages,
                                hasNotificationPermission = hasNotifPermission,
                                onRequestNotificationPermission = requestNotificationPermission,
                                onSendSecretClick = { recipient ->
                                    viewModel.setComposeRecipient(recipient)
                                    currentTab = TrioTab.SEND
                                },
                                onOpenInboxClick = { member ->
                                    viewModel.selectInboxMember(member)
                                    currentTab = TrioTab.INBOX
                                },
                                onSignOutClick = {
                                    signOutUser(credentialManager, scope)
                                },
                            )

                            TrioTab.SEND -> ComposeSecretScreen(
                                selectedRecipient = composeRecipient,
                                body = composeBody,
                                isAnonymous = composeAnonymous,
                                senderName = composeSenderName,
                                moodTag = composeMoodTag,
                                isSending = isSending,
                                allSlots = allSlots,
                                onSelectRecipient = viewModel::setComposeRecipient,
                                onBodyChange = viewModel::setComposeBody,
                                onAppendEmoji = viewModel::appendEmojiToBody,
                                onAnonymousChange = viewModel::setComposeAnonymous,
                                onSenderNameChange = viewModel::setComposeSenderName,
                                onMoodTagChange = viewModel::setComposeMoodTag,
                                onSendClick = viewModel::sendSecretMessage,
                            )

                            TrioTab.INBOX -> InboxScreen(
                                currentUserId = currentUserId,
                                selectedMember = selectedMember,
                                inboxFilter = inboxFilter,
                                allSlots = allSlots,
                                messagesState = messagesState,
                                isMutatingInbox = isMutatingInbox,
                                hasNotificationPermission = hasNotifPermission,
                                onRequestNotificationPermission = requestNotificationPermission,
                                onSelectMember = viewModel::selectInboxMember,
                                onSelectFilter = viewModel::setInboxFilter,
                                onClaimInbox = viewModel::claimInbox,
                                onReleaseInbox = viewModel::releaseInbox,
                                onOpenEnvelope = { msg -> openedMessage = msg },
                                onToggleRead = viewModel::markMessageRead,
                                onRequestDelete = { msg -> deleteCandidate = msg },
                                onRequestReport = { msg -> reportCandidate = msg },
                                onComposeForMember = { recipient ->
                                    viewModel.setComposeRecipient(recipient)
                                    currentTab = TrioTab.SEND
                                },
                            )
                        }

                        // Floating Bottom Glass Navigation Bar for Handheld Screens
                        if (!isWideScreen) {
                            TrioBottomGlassNavBar(
                                currentTab = currentTab,
                                totalUnread = totalUnread,
                                onSelectTab = { currentTab = it },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                            )
                        }

                        // Real-time In-App Notification Banner
                        FloatingGlassBanner(
                            banner = inAppBanner,
                            onOpen = { banner ->
                                viewModel.selectInboxMember(banner.targetMember)
                                currentTab = TrioTab.INBOX
                                allMessages.firstOrNull { it.id == banner.messageId }?.let {
                                    openedMessage = it
                                }
                                viewModel.dismissBanner()
                            },
                            onDismiss = viewModel::dismissBanner,
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    }
                }
            }
        }

        // 3D Glass Envelope Reader Modal
        if (syncedOpenedMessage != null) {
            EnvelopeReaderModal(
                message = syncedOpenedMessage,
                currentUserId = currentUserId,
                onDismiss = { openedMessage = null },
                onToggleRead = { read -> viewModel.markMessageRead(syncedOpenedMessage, read) },
                onDelete = { deleteCandidate = syncedOpenedMessage },
                onReport = { reportCandidate = syncedOpenedMessage },
            )
        }

        // Sent Envelope Celebration Overlay
        SentEnvelopeOverlay(
            recipient = showSentAnimation,
            onDone = {
                viewModel.dismissSentAnimation()
                currentTab = TrioTab.HOME
            },
        )

        // Delete Confirmation Dialog
        deleteCandidate?.let { candidate ->
            DeleteMessageConfirmDialog(
                message = candidate,
                onConfirm = {
                    viewModel.deleteMessage(candidate) {
                        if (openedMessage?.id == candidate.id) openedMessage = null
                    }
                    deleteCandidate = null
                },
                onDismiss = { deleteCandidate = null },
            )
        }

        // Report Message Dialog
        reportCandidate?.let { candidate ->
            ReportMessageDialog(
                onSubmit = { reason, details ->
                    viewModel.reportMessage(candidate, reason, details) {
                        if (openedMessage?.id == candidate.id) openedMessage = null
                    }
                    reportCandidate = null
                },
                onDismiss = { reportCandidate = null },
            )
        }
    }
}

@Composable
private fun TrioBottomGlassNavBar(
    currentTab: TrioTab,
    totalUnread: Int,
    onSelectTab: (TrioTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MidnightViolet.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, GlassBorderLight),
        shadowElevation = 18.dp,
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            TrioTab.entries.forEach { tab ->
                val selected = currentTab == tab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        if (tab == TrioTab.INBOX && totalUnread > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(containerColor = NeonOrchid, contentColor = InkPure) {
                                        Text(totalUnread.toString())
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                )
                            }
                        } else {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                            )
                        }
                    },
                    label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = RoseQuartzGlow,
                        selectedTextColor = InkPure,
                        indicatorColor = NeonOrchid.copy(alpha = 0.24f),
                        unselectedIconColor = InkMuted,
                        unselectedTextColor = InkMuted,
                    ),
                    modifier = Modifier.testTag("nav_tab_${tab.route}"),
                )
            }
        }
    }
}

@Composable
private fun TrioNavigationRail(
    currentTab: TrioTab,
    totalUnread: Int,
    onSelectTab: (TrioTab) -> Unit,
) {
    NavigationRail(
        containerColor = MidnightViolet.copy(alpha = 0.72f),
        contentColor = InkPure,
        modifier = Modifier
            .fillMaxHeight()
            .navigationBarsPadding()
            .padding(vertical = 12.dp, horizontal = 8.dp)
            .clip(RoundedCornerShape(26.dp)),
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TrioTab.entries.forEach { tab ->
                val selected = currentTab == tab
                NavigationRailItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        if (tab == TrioTab.INBOX && totalUnread > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(containerColor = NeonOrchid, contentColor = InkPure) {
                                        Text(totalUnread.toString())
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                )
                            }
                        } else {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                            )
                        }
                    },
                    label = { Text(tab.label) },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = RoseQuartzGlow,
                        selectedTextColor = InkPure,
                        indicatorColor = NeonOrchid.copy(alpha = 0.24f),
                        unselectedIconColor = InkMuted,
                        unselectedTextColor = InkMuted,
                    ),
                    modifier = Modifier.testTag("rail_tab_${tab.route}"),
                )
            }
        }
    }
}
