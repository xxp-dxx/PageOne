package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firebase.UiState
import com.example.data.model.DiaryEntry
import com.example.data.model.EntryComment
import com.example.data.model.FeedMode
import com.example.data.model.FollowedWriterStripItem
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedWavyRibbon
import com.example.ui.components.BoostActionSheet
import com.example.ui.components.BoostBadgePill
import com.example.ui.components.DiaryPhotoCarousel
import com.example.ui.components.DiaryVideoPlayer
import com.example.ui.components.OrganicWaveCardOverlay
import com.example.ui.components.OverlappingWriterAvatarStack
import com.example.ui.components.PageOneCard
import com.example.ui.components.PageOneCrest
import com.example.ui.components.PageOneInputField
import com.example.ui.components.PageOnePillButton
import com.example.ui.components.SlidingSegmentedPillBar
import com.example.ui.components.WriterAvatar
import com.example.ui.components.dustyTileColorForSeed
import com.example.ui.theme.LocalAppTheme
import com.example.ui.theme.LocalDriftAccessibility
import com.example.viewmodel.DriftViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

@Composable
fun HomeReelsScreen(
    viewModel: DriftViewModel,
    onOpenAuthorProfile: (String) -> Unit,
    onNavigateToCompose: () -> Unit,
    bottomInsetPadding: Dp,
    onOpenBook: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalDriftAccessibility.current.reducedMotion
    val feedMode by viewModel.feedMode.collectAsStateWithLifecycle()
    val publicState by viewModel.publicEntriesState.collectAsStateWithLifecycle()
    val publicBooksState by viewModel.publicBooksState.collectAsStateWithLifecycle()
    val rankedBooks by viewModel.rankedPublicBooks.collectAsStateWithLifecycle()
    val rankedForYou by viewModel.rankedForYouFeed.collectAsStateWithLifecycle()
    val followingFeed by viewModel.followingFeed.collectAsStateWithLifecycle()
    val followedStrip by viewModel.followedStripItems.collectAsStateWithLifecycle()
    val followingList by viewModel.followingList.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedEntryIds.collectAsStateWithLifecycle()
    val bookmarkedIds by viewModel.bookmarkedEntryIds.collectAsStateWithLifecycle()
    val discoverableWriters by viewModel.discoverableWriters.collectAsStateWithLifecycle()
    val freeBoostsRemaining by viewModel.freeBoostsRemaining.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val entriesWithReasons: List<Pair<DiaryEntry, String>> = remember(feedMode, rankedForYou, followingFeed) {
        if (feedMode == FeedMode.FOR_YOU) {
            rankedForYou.map { it.entry to it.reasonLabel }
        } else {
            followingFeed.map { it to "Chronological" }
        }
    }

    val pagerState = rememberPagerState(pageCount = { entriesWithReasons.size.coerceAtLeast(1) })
    var commentsSheetEntry by remember { mutableStateOf<DiaryEntry?>(null) }
    var readerSheetEntry by remember { mutableStateOf<DiaryEntry?>(null) }
    var reportDialogEntry by remember { mutableStateOf<DiaryEntry?>(null) }
    var boostSheetEntry by remember { mutableStateOf<DiaryEntry?>(null) }
    var sessionCommentedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var stripExpanded by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isLifecycleResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isLifecycleResumed = event == Lifecycle.Event.ON_RESUME ||
                lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Quiet Header Chrome (Crest + 3-way Sliding Segmented Pill + Overlapping Followed Writers Stack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PageOneCrest(modifier = Modifier.size(34.dp))

                SlidingSegmentedPillBar(
                    items = FeedMode.entries,
                    selectedItem = feedMode,
                    labelFor = { mode ->
                        when (mode) {
                            FeedMode.FOR_YOU -> "For You"
                            FeedMode.FOLLOWING -> "Following"
                            FeedMode.BOOKS -> "Books"
                        }
                    },
                    onSelect = { viewModel.setFeedMode(it) },
                    testTagFor = { mode ->
                        when (mode) {
                            FeedMode.FOR_YOU -> "feed_tab_for_you"
                            FeedMode.FOLLOWING -> "feed_tab_following"
                            FeedMode.BOOKS -> "feed_tab_books"
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.weight(1f)
                )

                if (followedStrip.isNotEmpty() && feedMode != FeedMode.BOOKS) {
                    OverlappingWriterAvatarStack(
                        writers = followedStrip,
                        onClick = { stripExpanded = !stripExpanded }
                    )
                }
            }

            AnimatedVisibility(
                visible = feedMode != FeedMode.BOOKS &&
                    followedStrip.isNotEmpty() &&
                    (stripExpanded || followedStrip.any { it.unreadCount > 0 })
            ) {
                FollowedWritersStrip(
                    items = followedStrip,
                    onWriterClick = { writer ->
                        viewModel.markWriterViewed(writer.uid)
                        val targetIdx = entriesWithReasons.indexOfFirst { it.first.id == writer.newestEntryId }
                        if (targetIdx >= 0) {
                            scope.launch { pagerState.animateScrollToPage(targetIdx) }
                        } else {
                            onOpenAuthorProfile(writer.uid)
                        }
                    }
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = feedMode,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    if (reducedMotion) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                    } else {
                        val enterSlide = slideInHorizontally(
                            animationSpec = spring(
                                dampingRatio = 0.85f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { w -> if (forward) w / 6 else -w / 6 }
                        val exitSlide = slideOutHorizontally(
                            animationSpec = spring(
                                dampingRatio = 0.9f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { w -> if (forward) -w / 8 else w / 8 }
                        (enterSlide + fadeIn(tween(200)) + scaleIn(initialScale = 0.97f, animationSpec = tween(220))) togetherWith
                            (exitSlide + fadeOut(tween(150)) + scaleOut(targetScale = 0.97f, animationSpec = tween(160)))
                    }
                },
                label = "feed_mode_transition"
            ) { activeFeedMode ->
                if (activeFeedMode == FeedMode.BOOKS) {
                    when (val bState = publicBooksState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                PageOneCard(cornerRadius = 28.dp) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text("Unable to load books", style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            bState.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                        is UiState.Success -> {
                            BooksDiscoveryShelf(
                                books = rankedBooks.map { it.book },
                                bottomInsetPadding = bottomInsetPadding,
                                onOpenBook = onOpenBook,
                                onOpenCompose = onNavigateToCompose
                            )
                        }
                    }
                } else {
                    when (val state = publicState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                PageOneCard(cornerRadius = 28.dp) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text("Unable to load feed", style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            state.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                        is UiState.Success -> {
                            if (entriesWithReasons.isEmpty()) {
                                EmptyDiaryFeedState(
                                    feedMode = activeFeedMode,
                                    onSwitchToForYou = { viewModel.setFeedMode(FeedMode.FOR_YOU) },
                                    onWriteFirst = onNavigateToCompose
                                )
                            } else {
                                VerticalPager(
                                    state = pagerState,
                                    beyondViewportPageCount = 1,
                                    pageSpacing = 14.dp,
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 2.dp,
                                        bottom = bottomInsetPadding + 28.dp
                                    ),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("diary_vertical_pager")
                                ) { pageIndex ->
                                    val (entry, reasonLabel) = entriesWithReasons[pageIndex]
                                    val isSettled = pagerState.settledPage == pageIndex
                                    val isFollowed = followingList.any { it.targetUid == entry.authorId }
                                    val isLiked = entry.id in likedIds
                                    val isBookmarked = entry.id in bookmarkedIds

                                    val pageOffset = abs(pagerState.getOffsetDistanceInPages(pageIndex)).coerceIn(0f, 1f)
                                    val depthScale = if (reducedMotion) 1f else 1f - (pageOffset * 0.045f)
                                    val depthAlpha = if (reducedMotion) 1f else 1f - (pageOffset * 0.22f)

                                    val timerActive = isSettled &&
                                        isLifecycleResumed &&
                                        commentsSheetEntry == null &&
                                        readerSheetEntry == null &&
                                        reportDialogEntry == null &&
                                        boostSheetEntry == null
                                    var accumulatedDwellMs by remember(entry.id) { mutableLongStateOf(0L) }
                                    var completedRead by remember(entry.id) { mutableStateOf(false) }

                                    LaunchedEffect(entry.id, timerActive) {
                                        if (timerActive) {
                                            var lastTick = System.currentTimeMillis()
                                            while (true) {
                                                delay(500L)
                                                val now = System.currentTimeMillis()
                                                accumulatedDwellMs += (now - lastTick)
                                                lastTick = now
                                            }
                                        }
                                    }

                                    DisposableEffect(entry.id, isSettled) {
                                        onDispose {
                                            if (isSettled && accumulatedDwellMs >= 350L) {
                                                viewModel.recordDwellTelemetry(
                                                    entry = entry,
                                                    dwellMs = accumulatedDwellMs,
                                                    completedRead = completedRead,
                                                    commentedInSession = entry.id in sessionCommentedIds
                                                )
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = depthScale
                                                scaleY = depthScale
                                                alpha = depthAlpha
                                            }
                                    ) {
                                        DiaryReelPage(
                                            entry = entry,
                                            rankReason = reasonLabel,
                                            isSettled = isSettled && isLifecycleResumed,
                                            isOwnEntry = entry.authorId == viewModel.currentUserId,
                                            isFollowed = isFollowed,
                                            isLiked = isLiked,
                                            isBookmarked = isBookmarked,
                                            freeBoostsRemaining = freeBoostsRemaining.toInt(),
                                            onLike = { viewModel.toggleLike(entry) },
                                            onOpenComments = { commentsSheetEntry = entry },
                                            onBookmark = { viewModel.toggleBookmark(entry) },
                                            onBoost = { boostSheetEntry = entry },
                                            onShare = {
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(
                                                        Intent.EXTRA_TEXT,
                                                        "\"${entry.title}\" by @${entry.authorUsername.ifBlank { entry.authorDisplayName }} on Page One\n\n${entry.body.take(240)}"
                                                    )
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "Share diary entry"))
                                            },
                                            onFollowAuthor = {
                                                val target = discoverableWriters.firstOrNull { it.uid == entry.authorId }
                                                    ?: UserProfile(
                                                        uid = entry.authorId,
                                                        username = entry.authorUsername,
                                                        displayName = entry.authorDisplayName,
                                                        avatarUrl = entry.authorAvatarUrl
                                                    )
                                                viewModel.toggleFollow(target)
                                            },
                                            onOpenAuthorProfile = { onOpenAuthorProfile(entry.authorId) },
                                            onExpandReader = { readerSheetEntry = entry },
                                            onProseScrollCompleted = { completedRead = true },
                                            onReport = { reportDialogEntry = entry },
                                            onMute = { viewModel.muteUser(entry.authorId) },
                                            onBlock = { viewModel.blockUser(entry.authorId) }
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

    commentsSheetEntry?.let { targetEntry ->
        CommentsBottomSheet(
            entry = targetEntry,
            viewModel = viewModel,
            onCommentPosted = { sessionCommentedIds = sessionCommentedIds + targetEntry.id },
            onDismiss = { commentsSheetEntry = null }
        )
    }

    readerSheetEntry?.let { targetEntry ->
        ExpandedReaderBottomSheet(
            entry = targetEntry,
            onDismiss = { readerSheetEntry = null }
        )
    }

    boostSheetEntry?.let { targetEntry ->
        BoostActionSheet(
            targetTitle = targetEntry.title,
            targetKindLabel = "Diary Page",
            freeBoostsRemaining = freeBoostsRemaining.toInt(),
            isAlreadyBoosted = targetEntry.isBoostActive(),
            hoursRemaining = targetEntry.boostHoursRemaining(),
            isBusy = isBusy,
            onConfirmBoost = {
                viewModel.boostEntry(targetEntry) {
                    boostSheetEntry = null
                }
            },
            onDismiss = { boostSheetEntry = null }
        )
    }

    reportDialogEntry?.let { targetEntry ->
        ReportEntryDialog(
            onDismiss = { reportDialogEntry = null },
            onSubmit = { reason, details ->
                viewModel.submitReport(
                    targetType = "ENTRY",
                    targetId = targetEntry.id,
                    targetAuthorId = targetEntry.authorId,
                    reason = reason,
                    details = details
                )
                reportDialogEntry = null
            }
        )
    }
}

@Composable
private fun FollowedWritersStrip(
    items: List<FollowedWriterStripItem>,
    onWriterClick: (FollowedWriterStripItem) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(items, key = { it.uid }) { writer ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(62.dp)
                    .clickable { onWriterClick(writer) }
            ) {
                WriterAvatar(
                    avatarUrl = writer.avatarUrl,
                    displayName = writer.displayName,
                    size = 44.dp,
                    hasUnread = writer.unreadCount > 0,
                    unreadCount = writer.unreadCount
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "@${writer.username.ifBlank { writer.displayName.lowercase().take(8) }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DiaryReelPage(
    entry: DiaryEntry,
    rankReason: String,
    isSettled: Boolean,
    isOwnEntry: Boolean,
    isFollowed: Boolean,
    isLiked: Boolean,
    isBookmarked: Boolean,
    freeBoostsRemaining: Int,
    onLike: () -> Unit,
    onOpenComments: () -> Unit,
    onBookmark: () -> Unit,
    onBoost: () -> Unit,
    onShare: () -> Unit,
    onFollowAuthor: () -> Unit,
    onOpenAuthorProfile: () -> Unit,
    onExpandReader: () -> Unit,
    onProseScrollCompleted: () -> Unit,
    onReport: () -> Unit,
    onMute: () -> Unit,
    onBlock: () -> Unit
) {
    val activeTheme = LocalAppTheme.current
    val isBoosted = entry.isBoostActive()
    val proseScrollState = rememberScrollState()
    val readProgress = if (proseScrollState.maxValue > 0) {
        (proseScrollState.value.toFloat() / proseScrollState.maxValue.toFloat()).coerceIn(0f, 1f)
    } else 1f

    LaunchedEffect(readProgress) {
        if (readProgress >= 0.85f) {
            onProseScrollCompleted()
        }
    }

    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.18f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 280f),
        label = "like_bounce"
    )
    var moreExpanded by remember { mutableStateOf(false) }

    val formattedDate = remember(entry.createdAt) {
        val date = entry.createdAt?.toDate()
        if (date != null) SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(date)
        else "Just now"
    }

    val hasMedia = entry.videoUrl.isNotBlank() || entry.mediaUrls.isNotEmpty()
    val heroTileColor = remember(entry.id, activeTheme.isDark) {
        dustyTileColorForSeed(entry.id.ifBlank { entry.title }, !activeTheme.isDark)
    }

    // Concentric 28dp outer editorial card
    PageOneCard(
        cornerRadius = 28.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = if (isBoosted) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        },
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (isBoosted) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                    ) {
                        AnimatedWavyRibbon(modifier = Modifier.fillMaxSize(), ribbonCount = 2)
                        BoostBadgePill(
                            hoursRemaining = entry.boostHoursRemaining(),
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(horizontal = 14.dp)
                        )
                    }
                }
                if (hasMedia) {
                    // MEDIA IS HERO (Image 2 center phone: full-bleed media + lower-third dark scrim + big statement + translucent pills)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.56f)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(20.dp))
                    ) {
                        if (entry.videoUrl.isNotBlank()) {
                            DiaryVideoPlayer(
                                videoUrl = entry.videoUrl,
                                isActive = isSettled,
                                cornerRadius = 20.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            DiaryPhotoCarousel(
                                mediaUrls = entry.mediaUrls,
                                cornerRadius = 20.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Subtle lower-third dark scrim for guaranteed headline legibility
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.62f)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0xD90B0B0D))
                                    )
                                )
                        )

                        // Author Pill Top-Left over Media
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                .clickable(onClick = onOpenAuthorProfile)
                                .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            WriterAvatar(
                                avatarUrl = entry.authorAvatarUrl,
                                displayName = entry.authorDisplayName,
                                size = 28.dp
                            )
                            Text(
                                text = "@${entry.authorUsername.ifBlank { entry.authorDisplayName }}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1
                            )
                        }

                        // Lower-third Big Display Headline + Translucent Dark Chips
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 16.dp, end = 64.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TranslucentMediaChip(text = entry.mood)
                                if (entry.weather.isNotBlank()) {
                                    TranslucentMediaChip(text = entry.weather)
                                }
                                entry.tags.take(2).forEach { tag ->
                                    TranslucentMediaChip(text = "#$tag")
                                }
                            }
                        }
                    }
                } else {
                    // DUSTY PASTEL BENTO HERO TILE (Image 1 left/right phones: muted warm tone + organic wave lines + big statement)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(heroTileColor)
                    ) {
                        OrganicWaveCardOverlay(
                            lineColor = Color(0xFF141417),
                            modifier = Modifier.matchParentSize()
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 64.dp, top = 18.dp, bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.clickable(onClick = onOpenAuthorProfile)
                            ) {
                                WriterAvatar(
                                    avatarUrl = entry.authorAvatarUrl,
                                    displayName = entry.authorDisplayName,
                                    size = 38.dp,
                                    ringBackgroundColor = heroTileColor
                                )
                                Column {
                                    Text(
                                        text = entry.authorDisplayName.ifBlank { entry.authorUsername },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(0xFF141417),
                                        maxLines = 1
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Schedule,
                                            contentDescription = null,
                                            tint = Color(0xFF141417).copy(alpha = 0.65f),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "@${entry.authorUsername.ifBlank { "writer" }} · $formattedDate",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF141417).copy(alpha = 0.72f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color(0xFF111214),
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF141417).copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = entry.mood,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF141417),
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                    )
                                }
                                if (entry.weather.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0xFF141417).copy(alpha = 0.10f))
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.WbSunny,
                                            contentDescription = null,
                                            tint = Color(0xFF141417),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = entry.weather,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF141417)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Prose Body & Reading Progress (right edge padded to clear the floating circular action rail)
                Column(
                    modifier = Modifier
                        .weight(if (hasMedia) 0.44f else 1f)
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 68.dp, top = 8.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (hasMedia) formattedDate else rankReason,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (hasMedia) {
                            Text(
                                text = rankReason,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { readProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(proseScrollState),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = entry.body,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!hasMedia && entry.tags.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                entry.tags.take(4).forEach { tag ->
                                    Text(
                                        text = "#$tag",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = onExpandReader,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.testTag("expand_reader_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Read full page",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Floating Vertical Circular Edge Action Rail (Image 1 right phone + Guide Section 5 & 6)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(contentAlignment = Alignment.BottomCenter) {
                    WriterAvatar(
                        avatarUrl = entry.authorAvatarUrl,
                        displayName = entry.authorDisplayName,
                        size = 42.dp,
                        onClick = onOpenAuthorProfile
                    )
                    if (!isOwnEntry) {
                        Box(
                            modifier = Modifier
                                .offset(y = 6.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isFollowed) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                .border(1.5.dp, MaterialTheme.colorScheme.surfaceContainerLow, CircleShape)
                                .clickable(onClick = onFollowAuthor)
                                .testTag("quick_follow_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isFollowed) Icons.Filled.Check else Icons.Filled.Add,
                                contentDescription = if (isFollowed) "Following" else "Follow writer",
                                tint = if (isFollowed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.surface,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                // ONLY Primary Action (Like) gets the solid theme accent fill when active
                CircularRailAction(
                    icon = {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Like entry",
                            tint = if (isLiked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .size(20.dp)
                                .scale(likeScale)
                        )
                    },
                    filledAccent = isLiked,
                    badgeCount = entry.likesCount.toInt(),
                    onClick = onLike,
                    tag = "like_button"
                )

                CircularRailAction(
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = "Comments",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    filledAccent = false,
                    badgeCount = entry.commentsCount.toInt(),
                    onClick = onOpenComments,
                    tag = "comments_button"
                )

                CircularRailAction(
                    icon = {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "Bookmark entry",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    filledAccent = false,
                    badgeCount = entry.bookmarksCount.toInt(),
                    onClick = onBookmark,
                    tag = "bookmark_button"
                )

                if (isOwnEntry && entry.visibility == "PUBLIC") {
                    CircularRailAction(
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = "Boost entry",
                                tint = if (isBoosted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        filledAccent = isBoosted,
                        badgeCount = if (isBoosted) 0 else freeBoostsRemaining,
                        onClick = onBoost,
                        tag = "boost_entry_button"
                    )
                }

                CircularRailAction(
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share entry",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    filledAccent = false,
                    badgeCount = 0,
                    onClick = onShare,
                    tag = "share_button"
                )

                Box {
                    CircularRailAction(
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.MoreHoriz,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        filledAccent = false,
                        badgeCount = 0,
                        onClick = { moreExpanded = true },
                        tag = "more_options_button"
                    )
                    DropdownMenu(
                        expanded = moreExpanded,
                        onDismissRequest = { moreExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("View writer profile") },
                            onClick = {
                                moreExpanded = false
                                onOpenAuthorProfile()
                            }
                        )
                        if (isOwnEntry && entry.visibility == "PUBLIC") {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isBoosted) "Boost active (${entry.boostHoursRemaining()}h left)"
                                        else "Boost 24h ($freeBoostsRemaining free left)"
                                    )
                                },
                                onClick = {
                                    moreExpanded = false
                                    onBoost()
                                }
                            )
                        }
                        if (!isOwnEntry) {
                            DropdownMenuItem(
                                text = { Text("Report entry") },
                                onClick = {
                                    moreExpanded = false
                                    onReport()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Mute writer") },
                                onClick = {
                                    moreExpanded = false
                                    onMute()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Block writer") },
                                onClick = {
                                    moreExpanded = false
                                    onBlock()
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
private fun TranslucentMediaChip(text: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.56f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun CircularRailAction(
    icon: @Composable () -> Unit,
    filledAccent: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
    tag: String
) {
    val reducedMotion = LocalDriftAccessibility.current.reducedMotion
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.88f else 1f,
        animationSpec = if (reducedMotion) tween(1) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "rail_action_scale"
    )

    Box(
        modifier = Modifier
            .size(48.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            interactionSource = interactionSource,
            shape = CircleShape,
            color = if (filledAccent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = if (filledAccent) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .size(44.dp)
                .scale(scale)
        ) {
            Box(contentAlignment = Alignment.Center) {
                icon()
            }
        }

        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(1.5.dp, MaterialTheme.colorScheme.surfaceContainerLow, CircleShape)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun EmptyDiaryFeedState(
    feedMode: FeedMode,
    onSwitchToForYou: () -> Unit,
    onWriteFirst: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        PageOneCard(
            cornerRadius = 28.dp,
            modifier = Modifier.widthIn(max = 440.dp)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoStories,
                        contentDescription = "Empty journal",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = if (feedMode == FeedMode.FOLLOWING) "No followed pages yet" else "Your shelf is open.",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (feedMode == FeedMode.FOLLOWING) {
                        "Follow writers in For You to build your chronological reading stack."
                    } else {
                        "Drop a photo, video clip, or quiet late-night thought to open today's page."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (feedMode == FeedMode.FOLLOWING) {
                        OutlinedButton(
                            onClick = onSwitchToForYou,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("For You", maxLines = 1)
                        }
                    }
                    PageOnePillButton(
                        onClick = onWriteFirst,
                        modifier = Modifier.testTag("empty_write_button")
                    ) {
                        Text("Write Entry", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsBottomSheet(
    entry: DiaryEntry,
    viewModel: DriftViewModel,
    onCommentPosted: () -> Unit,
    onDismiss: () -> Unit
) {
    val comments by viewModel.observeComments(entry).collectAsStateWithLifecycle(initialValue = emptyList())
    var commentText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<EntryComment?>(null) }

    val topLevel = remember(comments) { comments.filter { it.parentCommentId.isBlank() } }
    val repliesByParent = remember(comments) {
        comments.filter { it.parentCommentId.isNotBlank() }.groupBy { it.parentCommentId }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Responses (${comments.size})",
                style = MaterialTheme.typography.titleLarge
            )

            if (comments.isEmpty()) {
                Text(
                    text = "Be the first to leave a note in the margins.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(topLevel, key = { it.id }) { comment ->
                        CommentRow(
                            comment = comment,
                            onReply = { replyingTo = comment }
                        )
                        val replies = repliesByParent[comment.id].orEmpty()
                        replies.forEach { reply ->
                            Box(modifier = Modifier.padding(start = 28.dp, top = 6.dp)) {
                                CommentRow(comment = reply, onReply = { replyingTo = comment })
                            }
                        }
                    }
                }
            }

            replyingTo?.let { target ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Replying to @${target.authorUsername.ifBlank { target.authorDisplayName }}",
                        style = MaterialTheme.typography.labelSmall
                    )
                    IconButton(onClick = { replyingTo = null }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel reply", modifier = Modifier.size(16.dp))
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    PageOneInputField(
                        value = commentText,
                        onValueChange = { commentText = it.take(1000) },
                        label = "",
                        placeholder = "Write a response...",
                        modifier = Modifier.testTag("comment_input")
                    )
                }
                Surface(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            viewModel.addComment(entry, commentText, replyingTo?.id.orEmpty())
                            onCommentPosted()
                            commentText = ""
                            replyingTo = null
                        }
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("send_comment_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send response",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentRow(
    comment: EntryComment,
    onReply: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        WriterAvatar(
            avatarUrl = comment.authorAvatarUrl,
            displayName = comment.authorDisplayName,
            size = 34.dp
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "@${comment.authorUsername.ifBlank { comment.authorDisplayName }}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(text = comment.body, style = MaterialTheme.typography.bodyMedium)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onReply)
                    .padding(vertical = 2.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reply", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpandedReaderBottomSheet(
    entry: DiaryEntry,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(entry.mood, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(entry.title, style = MaterialTheme.typography.headlineLarge)
            Text(
                text = "By @${entry.authorUsername.ifBlank { entry.authorDisplayName }}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(entry.body, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ReportEntryDialog(
    onDismiss: () -> Unit,
    onSubmit: (reason: String, details: String) -> Unit
) {
    val reasons = listOf(
        "Harassment or hate speech",
        "Spam or automated content",
        "Non-consensual or harmful media",
        "Other community violation"
    )
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report Diary Entry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reasons.forEach { reason ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = reason }
                    ) {
                        RadioButton(selected = selectedReason == reason, onClick = { selectedReason = reason })
                        Text(reason, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                PageOneInputField(
                    value = details,
                    onValueChange = { details = it.take(400) },
                    label = "Details (optional)",
                    placeholder = "Share brief context...",
                    singleLine = false,
                    minLines = 2
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(selectedReason, details) }) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
