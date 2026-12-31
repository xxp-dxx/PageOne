package com.example

import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.crypto.E2eeCryptoManager
import com.example.data.auth.authStateFlow
import com.example.data.firebase.UiState
import com.example.data.model.GlassPreset
import com.example.data.repository.BookRepository
import com.example.data.repository.ChatRepository
import com.example.data.repository.DiaryRepository
import com.example.data.repository.MediaUploadRepository
import com.example.data.repository.UserAndSocialRepository
import com.example.data.theme.ThemePreferences
import com.example.ui.screens.AnalyticsDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookDetailScreen
import com.example.ui.screens.ChapterReaderScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ComposerScreen
import com.example.ui.screens.EditProfileScreen
import com.example.ui.screens.HomeReelsScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.OnboardingConsentScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsAndComplianceScreen
import com.example.ui.theme.DriftAccessibilityConfig
import com.example.ui.theme.DriftTheme
import com.example.ui.theme.LocalAppTheme
import com.example.ui.theme.LocalDriftAccessibility
import com.example.viewmodel.DriftViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.serialization.Serializable

@Serializable object HomeRoute
@Serializable object ComposeRoute
@Serializable object InboxRoute
@Serializable object ProfileRoute
@Serializable object EditProfileRoute
@Serializable object AnalyticsRoute
@Serializable object SettingsRoute
@Serializable data class UserProfileRoute(val uid: String)
@Serializable data class ChatRoute(val chatId: String, val peerUid: String)
@Serializable data class BookDetailRoute(val bookId: String)
@Serializable data class ChapterReaderRoute(val bookId: String, val chapterIndex: Int = 0)

class MainActivity : ComponentActivity() {
    private var lastAppliedDarkTheme: Boolean? = null

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemePreferences.init(applicationContext)
        val initialIsDark = ThemePreferences.currentTheme.value.isDark
        applyEdgeToEdgeForTheme(initialIsDark)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            val selectedTheme by ThemePreferences.currentTheme.collectAsStateWithLifecycle()
            LaunchedEffect(selectedTheme.isDark) {
                applyEdgeToEdgeForTheme(selectedTheme.isDark)
            }
            val windowSizeClass = calculateWindowSizeClass(this)
            val useNavRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
            PageOneAppRoot(useNavRail = useNavRail)
        }
    }

    private fun applyEdgeToEdgeForTheme(isDarkTheme: Boolean) {
        if (lastAppliedDarkTheme == isDarkTheme) return
        lastAppliedDarkTheme = isDarkTheme
        val style = if (isDarkTheme) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}

@Composable
fun PageOneAppRoot(useNavRail: Boolean) {
    val context = LocalContext.current
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val selectedTheme by ThemePreferences.currentTheme.collectAsStateWithLifecycle()
    val user = currentUser

    if (user == null) {
        DriftTheme(appTheme = selectedTheme) {
            AuthScreen(
                selectedTheme = selectedTheme,
                onSelectTheme = { ThemePreferences.setTheme(context, it) },
                onAuthSuccess = {}
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedPageOneApp(
                currentUserId = user.uid,
                useNavRail = useNavRail
            )
        }
    }
}

@Composable
private fun AuthenticatedPageOneApp(
    currentUserId: String,
    useNavRail: Boolean
) {
    val context = LocalContext.current
    val driftViewModel: DriftViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                val db = FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))
                val crypto = E2eeCryptoManager(appCtx)
                DriftViewModel(
                    userRepo = UserAndSocialRepository(db, crypto),
                    diaryRepo = DiaryRepository(db),
                    bookRepo = BookRepository(db),
                    mediaRepo = MediaUploadRepository(appCtx),
                    chatRepo = ChatRepository(db, crypto),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val profileState by driftViewModel.myProfileState.collectAsStateWithLifecycle()
    val settingsState by driftViewModel.mySettingsState.collectAsStateWithLifecycle()
    val actionMessage by driftViewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by driftViewModel.isBusy.collectAsStateWithLifecycle()
    val uploadProgress by driftViewModel.uploadProgress.collectAsStateWithLifecycle()
    val selectedTheme by ThemePreferences.currentTheme.collectAsStateWithLifecycle()

    val settings = (settingsState as? UiState.Success)?.data
    val profile = (profileState as? UiState.Success)?.data

    LaunchedEffect(settings?.appTheme) {
        ThemePreferences.syncFromRemote(context, settings?.appTheme)
    }

    val accessibilityConfig = remember(settings?.reducedMotion) {
        DriftAccessibilityConfig(
            reducedMotion = settings?.reducedMotion ?: false,
            highContrastGlass = false
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        driftViewModel.clearMessage()
    }

    var onboardingActive by rememberSaveable(currentUserId) { mutableStateOf(false) }
    var onboardingCompleted by rememberSaveable(currentUserId) { mutableStateOf(false) }

    LaunchedEffect(settings?.termsAccepted, profile?.username, onboardingCompleted) {
        if (!onboardingCompleted && settings != null && profile != null) {
            if (!settings.termsAccepted || profile.username.isBlank()) {
                onboardingActive = true
            }
        }
    }

    DriftTheme(
        appTheme = selectedTheme,
        accessibilityConfig = accessibilityConfig
    ) {
        val isBootstrapping = profileState is UiState.Loading || settingsState is UiState.Loading

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
            when {
                isBootstrapping -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                onboardingActive && settings != null && profile != null -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        OnboardingConsentScreen(
                            initialDisplayName = profile.displayName,
                            initialHandle = profile.username,
                            initialBio = profile.bio,
                            initialAvatarUrl = profile.avatarUrl,
                            termsAlreadyAccepted = settings.termsAccepted,
                            selectedTheme = selectedTheme,
                            onSelectTheme = { chosen ->
                                driftViewModel.updateAppTheme(context, chosen)
                            },
                            onCheckHandle = { handle -> driftViewModel.checkHandleAvailability(handle) },
                            onSaveProfileStep = { handle, displayName, bio, newAvatarUri, personalized, onSaved ->
                                driftViewModel.acceptTermsAndGdpr(personalized, selectedTheme)
                                driftViewModel.saveProfile(
                                    desiredHandle = handle,
                                    displayName = displayName,
                                    bio = bio,
                                    currentAvatarUrl = profile.avatarUrl,
                                    newAvatarUri = newAvatarUri,
                                    links = profile.externalLinks,
                                    showSuccessBanner = false,
                                    onSuccess = onSaved
                                )
                            },
                            onPublishFirstEntry = { title, body, mood, photos, video, visibility, onPublished ->
                                driftViewModel.publishDiaryEntry(
                                    title = title,
                                    body = body,
                                    mood = mood,
                                    weather = "",
                                    tags = emptyList(),
                                    photoUris = photos,
                                    videoUri = video,
                                    glassPreset = GlassPreset.AURORA.id,
                                    visibility = visibility,
                                    onSuccess = onPublished
                                )
                            },
                            onFinishOnboarding = {
                                onboardingCompleted = true
                                onboardingActive = false
                            },
                            isBusy = isBusy,
                            uploadProgress = uploadProgress
                        )

                        PageOneSnackbarOverlay(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }
                else -> {
                    MainNavScaffold(
                        viewModel = driftViewModel,
                        useNavRail = useNavRail,
                        snackbarHostState = snackbarHostState
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun PageOneSnackbarOverlay(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
    ) { data ->
        Snackbar(
            snackbarData = data,
            shape = RoundedCornerShape(22.dp),
            containerColor = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            actionColor = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun MainNavScaffold(
    viewModel: DriftViewModel,
    useNavRail: Boolean,
    snackbarHostState: SnackbarHostState
) {
    val reducedMotion = LocalDriftAccessibility.current.reducedMotion
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val dest = backStackEntry?.destination
    val isTopLevel = dest?.hasRoute<HomeRoute>() == true ||
        dest?.hasRoute<ComposeRoute>() == true ||
        dest?.hasRoute<InboxRoute>() == true ||
        dest?.hasRoute<ProfileRoute>() == true

    val navBarInsetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomInsetPadding = if (!useNavRail && isTopLevel) navBarInsetBottom + 88.dp else navBarInsetBottom

    Row(modifier = Modifier.fillMaxSize()) {
        if (useNavRail && isTopLevel && dest != null) {
            NavigationRail(
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxHeight()
            ) {
                NavigationRailItem(
                    selected = dest.hasRoute<HomeRoute>(),
                    onClick = {
                        navController.navigate(HomeRoute) {
                            popUpTo(HomeRoute) { inclusive = true }
                        }
                    },
                    icon = { Icon(Icons.Filled.AutoStories, contentDescription = "Feed") },
                    label = { Text("Feed") }
                )
                NavigationRailItem(
                    selected = dest.hasRoute<ComposeRoute>(),
                    onClick = { navController.navigate(ComposeRoute) },
                    icon = { Icon(Icons.Filled.AddCircle, contentDescription = "Write") },
                    label = { Text("Write") }
                )
                NavigationRailItem(
                    selected = dest.hasRoute<InboxRoute>(),
                    onClick = { navController.navigate(InboxRoute) },
                    icon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Inbox") },
                    label = { Text("Inbox") }
                )
                NavigationRailItem(
                    selected = dest.hasRoute<ProfileRoute>(),
                    onClick = { navController.navigate(ProfileRoute) },
                    icon = { Icon(Icons.Filled.Person, contentDescription = "Profile") },
                    label = { Text("Profile") }
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
        ) {
            NavHost(
                navController = navController,
                startDestination = HomeRoute,
                enterTransition = {
                    if (reducedMotion) {
                        fadeIn(tween(120))
                    } else {
                        slideInHorizontally(
                            animationSpec = spring(
                                dampingRatio = 0.86f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { fullWidth -> fullWidth / 6 } +
                            scaleIn(
                                initialScale = 0.96f,
                                animationSpec = spring(
                                    dampingRatio = 0.88f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) +
                            fadeIn(tween(200))
                    }
                },
                exitTransition = {
                    if (reducedMotion) {
                        fadeOut(tween(120))
                    } else {
                        slideOutHorizontally(
                            animationSpec = spring(
                                dampingRatio = 0.92f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { fullWidth -> -fullWidth / 8 } +
                            scaleOut(targetScale = 0.96f, animationSpec = tween(200)) +
                            fadeOut(tween(170))
                    }
                },
                popEnterTransition = {
                    if (reducedMotion) {
                        fadeIn(tween(120))
                    } else {
                        slideInHorizontally(
                            animationSpec = spring(
                                dampingRatio = 0.86f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { fullWidth -> -fullWidth / 6 } +
                            scaleIn(
                                initialScale = 0.96f,
                                animationSpec = spring(
                                    dampingRatio = 0.88f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) +
                            fadeIn(tween(200))
                    }
                },
                popExitTransition = {
                    if (reducedMotion) {
                        fadeOut(tween(120))
                    } else {
                        slideOutHorizontally(
                            animationSpec = spring(
                                dampingRatio = 0.90f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { fullWidth -> fullWidth / 6 } +
                            scaleOut(targetScale = 0.95f, animationSpec = tween(190)) +
                            fadeOut(tween(160))
                    }
                },
                modifier = Modifier.fillMaxSize()
            ) {
                composable<HomeRoute> {
                    HomeReelsScreen(
                        viewModel = viewModel,
                        onOpenAuthorProfile = { uid ->
                            if (uid == viewModel.currentUserId) navController.navigate(ProfileRoute)
                            else navController.navigate(UserProfileRoute(uid))
                        },
                        onNavigateToCompose = { navController.navigate(ComposeRoute) },
                        bottomInsetPadding = bottomInsetPadding,
                        onOpenBook = { bookId -> navController.navigate(BookDetailRoute(bookId)) }
                    )
                }
                composable<ComposeRoute> {
                    ComposerScreen(
                        viewModel = viewModel,
                        bottomInsetPadding = bottomInsetPadding,
                        onPublished = {
                            navController.navigate(HomeRoute) {
                                popUpTo(HomeRoute) { inclusive = true }
                            }
                        },
                        onBookPublished = { bookId ->
                            navController.navigate(BookDetailRoute(bookId))
                        }
                    )
                }
                composable<InboxRoute> {
                    InboxScreen(
                        viewModel = viewModel,
                        bottomInsetPadding = bottomInsetPadding,
                        onOpenChat = { chatId, peerUid ->
                            navController.navigate(ChatRoute(chatId, peerUid))
                        }
                    )
                }
                composable<ProfileRoute> {
                    ProfileScreen(
                        viewModel = viewModel,
                        targetUid = null,
                        bottomInsetPadding = bottomInsetPadding,
                        onEditProfile = { navController.navigate(EditProfileRoute) },
                        onOpenAnalytics = { navController.navigate(AnalyticsRoute) },
                        onOpenSettings = { navController.navigate(SettingsRoute) },
                        onOpenChat = { chatId, peerUid -> navController.navigate(ChatRoute(chatId, peerUid)) },
                        onOpenBook = { bookId -> navController.navigate(BookDetailRoute(bookId)) }
                    )
                }
                composable<UserProfileRoute> { entry ->
                    val args = entry.toRoute<UserProfileRoute>()
                    ProfileScreen(
                        viewModel = viewModel,
                        targetUid = args.uid,
                        bottomInsetPadding = navBarInsetBottom,
                        onNavigateBack = { navController.popBackStack() },
                        onEditProfile = {},
                        onOpenAnalytics = {},
                        onOpenSettings = {},
                        onOpenChat = { chatId, peerUid -> navController.navigate(ChatRoute(chatId, peerUid)) },
                        onOpenBook = { bookId -> navController.navigate(BookDetailRoute(bookId)) }
                    )
                }
                composable<EditProfileRoute> {
                    EditProfileScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<AnalyticsRoute> {
                    AnalyticsDashboardScreen(
                        viewModel = viewModel,
                        bottomInsetPadding = navBarInsetBottom,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<SettingsRoute> {
                    SettingsAndComplianceScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onSignedOut = {}
                    )
                }
                composable<ChatRoute> { entry ->
                    val args = entry.toRoute<ChatRoute>()
                    ChatScreen(
                        driftViewModel = viewModel,
                        chatId = args.chatId,
                        peerUid = args.peerUid,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<BookDetailRoute> { entry ->
                    val args = entry.toRoute<BookDetailRoute>()
                    BookDetailScreen(
                        bookId = args.bookId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenProfile = { uid ->
                            if (uid == viewModel.currentUserId) navController.navigate(ProfileRoute)
                            else navController.navigate(UserProfileRoute(uid))
                        },
                        onReadChapter = { id, idx ->
                            navController.navigate(ChapterReaderRoute(id, idx))
                        }
                    )
                }
                composable<ChapterReaderRoute> { entry ->
                    val args = entry.toRoute<ChapterReaderRoute>()
                    ChapterReaderScreen(
                        bookId = args.bookId,
                        initialChapterIndex = args.chapterIndex,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // Elevated Snackbar cleanly positioned ABOVE the FloatingPillBottomDock (never overlapping)
            PageOneSnackbarOverlay(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = bottomInsetPadding + 8.dp
                    )
            )

            if (!useNavRail && isTopLevel && dest != null) {
                val selectedDockIndex = when {
                    dest.hasRoute<ComposeRoute>() -> 1
                    dest.hasRoute<InboxRoute>() -> 2
                    dest.hasRoute<ProfileRoute>() -> 3
                    else -> 0
                }
                FloatingPillBottomDock(
                    selectedIndex = selectedDockIndex,
                    onSelectHome = {
                        navController.navigate(HomeRoute) {
                            popUpTo(HomeRoute) { inclusive = true }
                        }
                    },
                    onSelectCompose = { navController.navigate(ComposeRoute) },
                    onSelectInbox = { navController.navigate(InboxRoute) },
                    onSelectProfile = { navController.navigate(ProfileRoute) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 24.dp, vertical = 10.dp)
                )
            }
        }
    }
}

private data class DockTabSpec(
    val icon: ImageVector,
    val contentDescription: String,
    val tag: String,
    val onClick: () -> Unit
)

/**
 * Floating pill navigation dock with spring-animated sliding active pill indicator,
 * tactile press squish, and subtle haptic feedback.
 */
@Composable
private fun FloatingPillBottomDock(
    selectedIndex: Int,
    onSelectHome: () -> Unit,
    onSelectCompose: () -> Unit,
    onSelectInbox: () -> Unit,
    onSelectProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTheme = LocalAppTheme.current
    val reducedMotion = LocalDriftAccessibility.current.reducedMotion
    val dockColor = if (activeTheme.isDark) Color(0xFF17181D) else Color(0xFF211812)
    val dockBorder = if (activeTheme.isDark) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    } else {
        Color(0xFF3A2B21)
    }

    val tabs = remember(onSelectHome, onSelectCompose, onSelectInbox, onSelectProfile) {
        listOf(
            DockTabSpec(Icons.Filled.AutoStories, "Feed", "nav_feed", onSelectHome),
            DockTabSpec(Icons.Filled.AddCircle, "Write", "nav_write", onSelectCompose),
            DockTabSpec(Icons.AutoMirrored.Filled.Chat, "Inbox", "nav_inbox", onSelectInbox),
            DockTabSpec(Icons.Filled.Person, "Profile", "nav_profile", onSelectProfile)
        )
    }

    Surface(
        shape = CircleShape,
        color = dockColor,
        border = BorderStroke(1.dp, dockBorder),
        shadowElevation = 10.dp,
        modifier = modifier
            .widthIn(max = 316.dp)
            .height(60.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val slotWidth = maxWidth / tabs.size
            val indicatorSize = 46.dp
            val targetOffset = (slotWidth * selectedIndex) + ((slotWidth - indicatorSize) / 2f).coerceAtLeast(0.dp)
            val animatedOffset by animateDpAsState(
                targetValue = targetOffset,
                animationSpec = if (reducedMotion) {
                    tween(120)
                } else {
                    spring(
                        dampingRatio = 0.72f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                },
                label = "dock_sliding_pill"
            )

            // Sliding spring accent capsule behind active icon
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset(animatedOffset.roundToPx(), 0) }
                    .size(indicatorSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, spec ->
                    FloatingDockItem(
                        icon = spec.icon,
                        contentDescription = spec.contentDescription,
                        selected = index == selectedIndex,
                        onClick = spec.onClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(spec.tag)
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingDockItem(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalDriftAccessibility.current.reducedMotion
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val iconScale by animateFloatAsState(
        targetValue = when {
            reducedMotion -> 1f
            pressed -> 0.86f
            selected -> 1.08f
            else -> 1f
        },
        animationSpec = if (reducedMotion) {
            tween(1)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "dock_icon_scale"
    )
    val tint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else Color(0xFFA8AAB3),
        animationSpec = tween(200),
        label = "dock_item_tint"
    )

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(22.dp)
                .scale(iconScale)
        )
    }
}
