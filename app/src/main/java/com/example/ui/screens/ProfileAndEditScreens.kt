package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Patterns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.auth.signOutUser
import com.example.data.firebase.UiState
import com.example.data.model.Book
import com.example.data.model.DiaryEntry
import com.example.data.model.ExternalLink
import com.example.data.model.UserProfile
import com.example.data.repository.UserAndSocialRepository
import com.example.data.theme.ThemePreferences
import com.example.ui.components.BookCoverArt
import com.example.ui.components.BoostActionSheet
import com.example.ui.components.BoostBadgePill
import com.example.ui.components.OrganicWaveCardOverlay
import com.example.ui.components.PageOneCard
import com.example.ui.components.PageOneInputField
import com.example.ui.components.PageOnePillButton
import com.example.ui.components.ThemeSelectorGrid
import com.example.ui.components.WriterAvatar
import com.example.ui.components.dustyTileColorForSeed
import com.example.ui.theme.EmeraldStreak
import com.example.ui.theme.LocalAppTheme
import com.example.ui.theme.WarmAmber
import com.example.util.DateUtils
import com.example.viewmodel.DriftViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    viewModel: DriftViewModel,
    targetUid: String?,
    bottomInsetPadding: Dp,
    onNavigateBack: (() -> Unit)? = null,
    onEditProfile: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChat: (chatId: String, peerUid: String) -> Unit,
    onOpenBook: (bookId: String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activeTheme = LocalAppTheme.current
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val myEntriesState by viewModel.myEntriesState.collectAsStateWithLifecycle()
    val publicEntriesState by viewModel.publicEntriesState.collectAsStateWithLifecycle()
    val myBooksState by viewModel.myBooksState.collectAsStateWithLifecycle()
    val publicBooksState by viewModel.publicBooksState.collectAsStateWithLifecycle()
    val followingList by viewModel.followingList.collectAsStateWithLifecycle()
    val freeBoostsRemaining by viewModel.freeBoostsRemaining.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val isOwnProfile = targetUid == null || targetUid == viewModel.currentUserId
    var loadedOtherProfile by remember(targetUid) { mutableStateOf<UserProfile?>(null) }
    var boostTargetEntry by remember { mutableStateOf<DiaryEntry?>(null) }

    LaunchedEffect(targetUid) {
        if (!isOwnProfile && targetUid != null) {
            loadedOtherProfile = viewModel.getUserProfile(targetUid)
        }
    }

    val profile = if (isOwnProfile) {
        (myProfileState as? UiState.Success)?.data
    } else {
        loadedOtherProfile
    }

    val entries: List<DiaryEntry> = if (isOwnProfile) {
        (myEntriesState as? UiState.Success)?.data ?: emptyList()
    } else {
        ((publicEntriesState as? UiState.Success)?.data ?: emptyList())
            .filter { it.authorId == targetUid }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    val books: List<Book> = if (isOwnProfile) {
        (myBooksState as? UiState.Success)?.data ?: emptyList()
    } else {
        ((publicBooksState as? UiState.Success)?.data ?: emptyList())
            .filter { it.authorId == targetUid }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    val isFollowing = targetUid != null && followingList.any { it.targetUid == targetUid }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 660.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .padding(bottom = bottomInsetPadding + 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar with circular action badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (onNavigateBack != null) {
                        CircularIconTile(
                            onClick = onNavigateBack,
                            contentDescription = "Back"
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isOwnProfile) "Your Profile" else "@${profile?.username.orEmpty()}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isOwnProfile) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularIconTile(
                            onClick = onOpenAnalytics,
                            contentDescription = "Creator Analytics",
                            modifier = Modifier.testTag("open_analytics_button")
                        ) {
                            Icon(Icons.Filled.Analytics, contentDescription = "Creator Analytics", modifier = Modifier.size(20.dp))
                        }
                        CircularIconTile(
                            onClick = onEditProfile,
                            contentDescription = "Edit Profile",
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Profile", modifier = Modifier.size(20.dp))
                        }
                        CircularIconTile(
                            onClick = onOpenSettings,
                            contentDescription = "Settings",
                            modifier = Modifier.testTag("open_settings_button")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            if (profile == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                // Hero Profile Card (28dp outer frame)
                PageOneCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            WriterAvatar(
                                avatarUrl = profile.avatarUrl,
                                displayName = profile.displayName,
                                size = 76.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = profile.displayName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${profile.username.ifBlank { "unclaimed" }}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Text(
                                        text = "${profile.followersCount} Followers",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${profile.followingCount} Following",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (profile.bio.isNotBlank()) {
                            Text(
                                text = profile.bio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (profile.externalLinks.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                profile.externalLinks.forEach { link ->
                                    Surface(
                                        onClick = {
                                            if (link.url.startsWith("https://")) {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(link.url))
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Link,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = link.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!isOwnProfile) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PageOnePillButton(
                                    onClick = { viewModel.toggleFollow(profile) },
                                    outlinedAccent = isFollowing,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (isFollowing) "Following" else "Follow",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                PageOnePillButton(
                                    onClick = {
                                        scope.launch {
                                            viewModel.openOrCreateChat(profile)
                                                .onSuccess { chatId -> onOpenChat(chatId, profile.uid) }
                                                .onFailure { viewModel.showMessage(it.message ?: "Unable to start chat") }
                                        }
                                    },
                                    outlinedAccent = true,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("message_writer_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Message",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PageOnePillButton(
                                    onClick = onOpenAnalytics,
                                    outlinedAccent = true,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Studio",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                PageOnePillButton(
                                    onClick = onEditProfile,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Edit Profile",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Asymmetric Bento Writing Streaks & Weekly Cadence
                StreakAndMilestonesCard(profile = profile, isLightTheme = !activeTheme.isDark)

                // Free Algorithm Boosts Quota Strip (Own Profile)
                if (isOwnProfile) {
                    PageOneCard(
                        cornerRadius = 24.dp,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Filled.Bolt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "$freeBoostsRemaining of 5 Free Boosts Left",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Give any public page or book 24h feed priority",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Writer's Bookshelf Section
                if (books.isNotEmpty() || isOwnProfile) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isOwnProfile) "Your Bookshelf" else "Published Books",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = "${books.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (books.isEmpty()) {
                        PageOneCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Switch to Book mode in Write to publish a multi-chapter book with a custom cover.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(books, key = { it.id }) { book ->
                                PageOneCard(
                                    cornerRadius = 22.dp,
                                    onClick = { onOpenBook(book.id) },
                                    modifier = Modifier.width(146.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box {
                                            BookCoverArt(
                                                title = book.title,
                                                authorName = book.authorDisplayName,
                                                coverUrl = book.coverUrl,
                                                genre = book.genre,
                                                compact = true,
                                                cornerRadius = 12.dp,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            if (book.isBoostActive()) {
                                                BoostBadgePill(
                                                    hoursRemaining = book.boostHoursRemaining(),
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(5.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = book.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${book.chapterCount.coerceAtLeast(1)} ch. · ${book.readsCount} reads",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Published Pages Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isOwnProfile) "Your Pages" else "Published Pages",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "${entries.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (entries.isEmpty()) {
                    PageOneCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No diary entries published yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(22.dp)
                        )
                    }
                } else {
                    entries.forEach { entry ->
                        PageOneCard(
                            cornerRadius = 28.dp,
                            borderColor = if (entry.isBoostActive()) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Text(
                                                text = entry.mood,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        if (entry.isBoostActive()) {
                                            BoostBadgePill(hoursRemaining = entry.boostHoursRemaining())
                                        }
                                    }
                                    Text(
                                        text = entry.visibility.replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = entry.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${entry.likesCount} likes · ${entry.commentsCount} replies · ${entry.impressions} views",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isOwnProfile && entry.visibility == "PUBLIC" && !entry.isBoostActive()) {
                                        Surface(
                                            onClick = { boostTargetEntry = entry },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.Bolt,
                                                    contentDescription = "Boost entry",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = "Boost",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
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

        boostTargetEntry?.let { entry ->
            BoostActionSheet(
                targetTitle = entry.title,
                targetKindLabel = "Diary Page",
                freeBoostsRemaining = freeBoostsRemaining.toInt(),
                isAlreadyBoosted = entry.isBoostActive(),
                hoursRemaining = entry.boostHoursRemaining(),
                isBusy = isBusy,
                onConfirmBoost = {
                    viewModel.boostEntry(entry) {
                        boostTargetEntry = null
                    }
                },
                onDismiss = { boostTargetEntry = null }
            )
        }
    }
}

@Composable
private fun CircularIconTile(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.size(42.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                content()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreakAndMilestonesCard(
    profile: UserProfile,
    isLightTheme: Boolean
) {
    val todayIso = remember { DateUtils.todayIsoDate() }
    val weekIsoDates = remember { DateUtils.currentWeekMondayToSunday() }
    val lastEntryIso = profile.lastEntryDate.trim()
    val streakStartExclusiveIso = remember(lastEntryIso, profile.currentStreak) {
        if (lastEntryIso.isBlank()) null
        else DateUtils.isoDateMinusDays(lastEntryIso, profile.currentStreak.coerceAtLeast(0L).toInt())
    }
    val heroTileColor = remember(profile.uid, isLightTheme) {
        dustyTileColorForSeed(profile.uid + "_streak", isLightTheme)
    }
    val tileInk = Color(0xFF131316)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Asymmetric bento pair (Guide Section 2 & Image 1)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = heroTileColor,
                modifier = Modifier
                    .weight(1.3f)
                    .height(112.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    OrganicWaveCardOverlay(lineColor = tileInk, animated = true, modifier = Modifier.fillMaxSize())
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = "Writing Streak",
                                tint = tileInk,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Writing Streak",
                                style = MaterialTheme.typography.labelMedium,
                                color = tileInk.copy(alpha = 0.78f)
                            )
                        }
                        Text(
                            text = "${profile.currentStreak} Days",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = tileInk,
                            maxLines = 1
                        )
                    }
                }
            }

            PageOneCard(
                cornerRadius = 28.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(112.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Filled.AcUnit,
                            contentDescription = "Streak Freeze Shields",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${profile.streakFreezes} Freeze",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column {
                        Text(
                            text = "Best ${profile.longestStreak}d",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Personal record",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Weekly 7-day strip & badges inside concentric 28dp card
        PageOneCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val labels = listOf("M", "T", "W", "T", "F", "S", "S")
                    labels.forEachIndexed { idx, dayLabel ->
                        val dateIso = weekIsoDates[idx]
                        val isActiveDay = lastEntryIso.isNotBlank() &&
                            streakStartExclusiveIso != null &&
                            dateIso <= lastEntryIso &&
                            dateIso > streakStartExclusiveIso
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = dayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (dateIso == todayIso) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isActiveDay) EmeraldStreak
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                    .border(
                                        width = if (dateIso == todayIso) 1.5.dp else 0.dp,
                                        color = if (dateIso == todayIso) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isActiveDay) {
                                    Icon(
                                        Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color(0xFF0E1110),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (profile.badges.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        profile.badges.take(4).forEach { badgeId ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = badgeLabel(badgeId),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun badgeLabel(badgeId: String): String = when (badgeId) {
    "first_page" -> "First Page"
    "streak_3" -> "3-Day Spark"
    "streak_7" -> "7-Day Shield"
    "streak_14" -> "14-Day Rhythm"
    "streak_30" -> "30-Day Chronicle"
    "longform_soul" -> "Longform Soul"
    else -> badgeId.replace('_', ' ')
}

@Composable
fun EditProfileScreen(
    viewModel: DriftViewModel,
    onBack: () -> Unit
) {
    val profileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data

    var handle by remember(profile?.uid) { mutableStateOf(profile?.username.orEmpty()) }
    var displayName by remember(profile?.uid) { mutableStateOf(profile?.displayName.orEmpty()) }
    var bio by remember(profile?.uid) { mutableStateOf(profile?.bio.orEmpty()) }
    var pendingAvatarUri by remember { mutableStateOf<Uri?>(null) }
    val links = remember(profile?.uid) {
        mutableStateListOf<ExternalLink>().apply {
            addAll(profile?.externalLinks.orEmpty())
        }
    }
    var newLinkLabel by remember { mutableStateOf("") }
    var newLinkUrl by remember { mutableStateOf("") }

    var handleAvailable by remember { mutableStateOf<Boolean?>(null) }
    var checkingHandle by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pendingAvatarUri = uri
    }

    LaunchedEffect(handle) {
        val clean = handle.trim().lowercase()
        if (!UserAndSocialRepository.HANDLE_REGEX.matches(clean)) {
            handleAvailable = null
            return@LaunchedEffect
        }
        if (clean == profile?.username) {
            handleAvailable = true
            return@LaunchedEffect
        }
        checkingHandle = true
        delay(350)
        handleAvailable = viewModel.checkHandleAvailability(clean).getOrNull()
        checkingHandle = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularIconTile(onClick = onBack, contentDescription = "Back") {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                }
                Text("Edit Profile", style = MaterialTheme.typography.headlineMedium)
            }

            PageOneCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (pendingAvatarUri != null) {
                                AsyncImage(
                                    model = pendingAvatarUri,
                                    contentDescription = "New profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                WriterAvatar(
                                    avatarUrl = profile?.avatarUrl.orEmpty(),
                                    displayName = displayName.ifBlank { "P" },
                                    size = 76.dp
                                )
                            }
                        }
                        PageOnePillButton(
                            onClick = {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            outlinedAccent = true,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                        ) {
                            Text("Change Photo", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }

                    val handleSupporting = when {
                        !UserAndSocialRepository.HANDLE_REGEX.matches(handle) ->
                            "3-20 chars: lowercase letters, digits, _ or ."
                        checkingHandle -> "Checking availability..."
                        handleAvailable == true -> "Available"
                        handleAvailable == false -> "Already claimed"
                        else -> null
                    }
                    val handleSupportingColor = when {
                        !UserAndSocialRepository.HANDLE_REGEX.matches(handle) || handleAvailable == false ->
                            MaterialTheme.colorScheme.error
                        handleAvailable == true -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    PageOneInputField(
                        value = handle,
                        onValueChange = { input ->
                            handle = input.lowercase().filter { it.isLetterOrDigit() || it == '_' || it == '.' }.take(20)
                        },
                        label = "Unique @username",
                        placeholder = "yourhandle",
                        prefix = "@",
                        singleLine = true,
                        supportingText = handleSupporting,
                        supportingColor = handleSupportingColor,
                        trailingContent = if (handleAvailable == true) {
                            {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = "Available",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null,
                        modifier = Modifier.testTag("edit_handle_input")
                    )

                    PageOneInputField(
                        value = displayName,
                        onValueChange = { displayName = it.take(50) },
                        label = "Display Name",
                        placeholder = "Your name",
                        singleLine = true,
                        modifier = Modifier.testTag("edit_display_name_input")
                    )

                    PageOneInputField(
                        value = bio,
                        onValueChange = { bio = it.take(300) },
                        label = "Bio",
                        placeholder = "What are you writing about right now?",
                        singleLine = false,
                        minLines = 3,
                        maxLines = 5,
                        supportingText = "${bio.length}/300",
                        modifier = Modifier.testTag("edit_bio_input")
                    )

                    Text("External Links (https://)", style = MaterialTheme.typography.titleSmall)
                    links.forEachIndexed { idx, link ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${link.label}: ${link.url}",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { links.removeAt(idx) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove link", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    if (links.size < 5) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PageOneInputField(
                                value = newLinkLabel,
                                onValueChange = { newLinkLabel = it.take(32) },
                                label = "Label",
                                placeholder = "Journal",
                                singleLine = true,
                                modifier = Modifier.weight(0.42f)
                            )
                            PageOneInputField(
                                value = newLinkUrl,
                                onValueChange = { newLinkUrl = it.take(200) },
                                label = "URL",
                                placeholder = "https://...",
                                singleLine = true,
                                modifier = Modifier.weight(0.58f)
                            )
                        }
                        PageOnePillButton(
                            onClick = {
                                val u = newLinkUrl.trim()
                                if (newLinkLabel.isNotBlank() && u.startsWith("https://") && Patterns.WEB_URL.matcher(u).matches()) {
                                    links.add(ExternalLink(newLinkLabel.trim(), u))
                                    newLinkLabel = ""
                                    newLinkUrl = ""
                                } else {
                                    viewModel.showMessage("Enter a valid https:// URL and label.")
                                }
                            },
                            outlinedAccent = true,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Link", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }

                    PageOnePillButton(
                        onClick = {
                            viewModel.saveProfile(
                                desiredHandle = handle,
                                displayName = displayName,
                                bio = bio,
                                currentAvatarUrl = profile?.avatarUrl.orEmpty(),
                                newAvatarUri = pendingAvatarUri,
                                links = links.toList(),
                                onSuccess = onBack
                            )
                        },
                        enabled = !isBusy && UserAndSocialRepository.HANDLE_REGEX.matches(handle) && handleAvailable != false,
                        isLoading = isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_profile_button")
                    ) {
                        Text("Save Profile", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsAndComplianceScreen(
    viewModel: DriftViewModel,
    onBack: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val settingsState by viewModel.mySettingsState.collectAsStateWithLifecycle()
    val settings = (settingsState as? UiState.Success)?.data
    val activeTheme by ThemePreferences.currentTheme.collectAsStateWithLifecycle()

    var gdprPersonalized by remember(settings) { mutableStateOf(settings?.gdprPersonalizedFeed ?: true) }
    var notificationsEnabled by remember(settings) { mutableStateOf(settings?.notificationsEnabled ?: false) }
    var reminderHour by remember(settings) { mutableIntStateOf((settings?.streakReminderHour ?: 20L).toInt()) }
    var reducedMotion by remember(settings) { mutableStateOf(settings?.reducedMotion ?: false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsEnabled = granted
        viewModel.updatePrivacyAndNotifications(
            context = context,
            gdprPersonalizedFeed = gdprPersonalized,
            notificationsEnabled = granted,
            streakReminderHour = reminderHour,
            reducedMotion = reducedMotion,
            highContrastGlass = false
        )
        if (!granted) {
            viewModel.showMessage("Notification permission denied. Enable in system settings for streak reminders.")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularIconTile(onClick = onBack, contentDescription = "Back") {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                }
                Text("Settings & Privacy", style = MaterialTheme.typography.headlineMedium)
            }

            // 4-Theme Selector Card
            PageOneCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Theme", style = MaterialTheme.typography.titleMedium)
                    }
                    ThemeSelectorGrid(
                        selectedTheme = activeTheme,
                        onSelectTheme = { chosen -> viewModel.updateAppTheme(context, chosen) }
                    )
                }
            }

            PageOneCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Personalized For You Feed (EU DSA)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Uses dwell-time & mood affinity. Turn off for non-profiled ranking.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = gdprPersonalized,
                            onCheckedChange = {
                                gdprPersonalized = it
                                viewModel.updatePrivacyAndNotifications(
                                    context, gdprPersonalized, notificationsEnabled, reminderHour, reducedMotion, false
                                )
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Evening Streak Reminders", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Daily reminder at ${reminderHour}:00 to keep your writing streak alive.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        notificationsEnabled = true
                                        viewModel.updatePrivacyAndNotifications(
                                            context, gdprPersonalized, true, reminderHour, reducedMotion, false
                                        )
                                    } else {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    notificationsEnabled = wantEnable
                                    viewModel.updatePrivacyAndNotifications(
                                        context, gdprPersonalized, wantEnable, reminderHour, reducedMotion, false
                                    )
                                }
                            },
                            modifier = Modifier.testTag("notifications_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reduced Motion", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Simplifies transitions and animations across the app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = reducedMotion,
                            onCheckedChange = {
                                reducedMotion = it
                                viewModel.updatePrivacyAndNotifications(
                                    context, gdprPersonalized, notificationsEnabled, reminderHour, reducedMotion, false
                                )
                            }
                        )
                    }
                }
            }

            if (!settings?.blockedUids.isNullOrEmpty()) {
                PageOneCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Blocked Writers", style = MaterialTheme.typography.titleSmall)
                        settings?.blockedUids.orEmpty().forEach { blockedUid ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(blockedUid.take(16) + "...", style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { viewModel.unblockUser(blockedUid) }) {
                                    Text("Unblock")
                                }
                            }
                        }
                    }
                }
            }

            PageOneCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("GDPR Data Rights & Account", style = MaterialTheme.typography.titleSmall)
                    }

                    PageOnePillButton(
                        onClick = {
                            viewModel.exportUserData { json ->
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Export Page One Data (JSON)"))
                            }
                        },
                        outlinedAccent = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Export My Data (GDPR JSON)",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    PageOnePillButton(
                        onClick = {
                            signOutUser(credentialManager, scope) {
                                onSignedOut()
                            }
                        },
                        outlinedAccent = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }

                    Button(
                        onClick = { showDeleteConfirm = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("delete_account_button")
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Delete Account Permanently",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account?") },
            text = {
                Text("This permanently erases your profile, @username reservation, diary entries, and local E2EE identity keys. This cannot be undone.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteAccount(onDeleted = onSignedOut)
                    }
                ) {
                    Text("Delete Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
