package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Book
import com.example.data.model.BookChapter
import com.example.ui.components.AnimatedWavyRibbon
import com.example.ui.components.BookCoverArt
import com.example.ui.components.BoostActionSheet
import com.example.ui.components.BoostBadgePill
import com.example.ui.components.PageOneCard
import com.example.ui.components.PageOneInputField
import com.example.ui.components.PageOnePillButton
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.LocalDriftAccessibility
import com.example.viewmodel.DriftViewModel
import kotlin.math.ceil

/**
 * Discovery shelf rendered in Home Feed when `FeedMode.BOOKS` is active.
 * Uses an asymmetric spotlight + multi-column adaptive grid with wavy-line accents.
 */
@Composable
fun BooksDiscoveryShelf(
    books: List<Book>,
    bottomInsetPadding: Dp,
    onOpenBook: (String) -> Unit,
    onOpenCompose: () -> Unit
) {
    if (books.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 28.dp)
                .padding(bottom = bottomInsetPadding),
            contentAlignment = Alignment.Center
        ) {
            PageOneCard(
                cornerRadius = 28.dp,
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AnimatedWavyRibbon(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        ribbonCount = 3
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "The Bookshelf Is Quiet",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Publish a multi-chapter book with your own cover image and watch it appear here for Page One readers.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PageOnePillButton(
                            onClick = onOpenCompose,
                            modifier = Modifier.testTag("books_empty_write_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Write a Book")
                        }
                    }
                }
            }
        }
        return
    }

    val spotlight = books.firstOrNull { it.isBoostActive() } ?: books.first()
    val shelfBooks = books.filterNot { it.id == spotlight.id }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 860.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomInsetPadding + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Featured Spotlight Book Card with flowing wavy contour header
            item(key = "spotlight_${spotlight.id}") {
                PageOneCard(
                    cornerRadius = 28.dp,
                    onClick = { onOpenBook(spotlight.id) },
                    borderColor = if (spotlight.isBoostActive()) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("book_spotlight_card")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            AnimatedWavyRibbon(modifier = Modifier.fillMaxSize(), ribbonCount = 3)
                            Row(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (spotlight.isBoostActive()) {
                                    BoostBadgePill(hoursRemaining = spotlight.boostHoursRemaining())
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = "Featured Book · ${spotlight.genre}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 18.dp, bottom = 18.dp, top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BookCoverArt(
                                title = spotlight.title,
                                authorName = spotlight.authorDisplayName,
                                coverUrl = spotlight.coverUrl,
                                genre = spotlight.genre,
                                compact = true,
                                modifier = Modifier.width(104.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = spotlight.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "by ${spotlight.authorDisplayName.ifBlank { "@${spotlight.authorUsername}" }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (spotlight.blurb.isNotBlank()) {
                                    Text(
                                        text = spotlight.blurb,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${spotlight.chapterCount.coerceAtLeast(1)} ch.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${spotlight.readsCount} reads",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${spotlight.likesCount} likes",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (shelfBooks.isNotEmpty()) {
                item(key = "books_section_label") {
                    Text(
                        text = "More on the Shelf",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                }

                val rows = shelfBooks.chunked(columns)
                itemsIndexed(rows, key = { idx, row -> "book_row_${idx}_${row.first().id}" }) { _, rowBooks ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowBooks.forEach { book ->
                            BookGridTile(
                                book = book,
                                onClick = { onOpenBook(book.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columns - rowBooks.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookGridTile(
    book: Book,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PageOneCard(
        cornerRadius = 24.dp,
        onClick = onClick,
        borderColor = if (book.isBoostActive()) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        },
        modifier = modifier.testTag("book_card_${book.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box {
                BookCoverArt(
                    title = book.title,
                    authorName = book.authorDisplayName,
                    coverUrl = book.coverUrl,
                    genre = book.genre,
                    compact = true,
                    cornerRadius = 14.dp,
                    modifier = Modifier.fillMaxWidth()
                )
                if (book.isBoostActive()) {
                    BoostBadgePill(
                        hoursRemaining = book.boostHoursRemaining(),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    )
                }
            }
            Text(
                text = book.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = book.authorDisplayName.ifBlank { "@${book.authorUsername}" },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${book.chapterCount.coerceAtLeast(1)} ch.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${book.likesCount} likes",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Detailed book landing page with wavy-ribbon hero, cover art, blurb, boost action,
 * chapter publishing (for the author), and clickable Table of Contents.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailScreen(
    bookId: String,
    viewModel: DriftViewModel,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onReadChapter: (bookId: String, chapterIndex: Int) -> Unit
) {
    val bookFlow = remember(bookId) { viewModel.observeBook(bookId) }
    val book by bookFlow.collectAsState(initial = null)
    val likedBookIds by viewModel.likedBookIds.collectAsStateWithLifecycle()
    val freeBoostsRemaining by viewModel.freeBoostsRemaining.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val chaptersFlow = remember(book?.id, book?.visibility, book?.authorId) {
        book?.let { viewModel.observeBookChapters(it) }
    }
    val chapters by (chaptersFlow?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList<BookChapter>()) })

    var showBoostSheet by remember { mutableStateOf(false) }
    var showAddChapterSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val currentBook = book
        if (currentBook == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
                Text("Opening book...", style = MaterialTheme.typography.bodyMedium)
            }
            return@Box
        }

        val isOwner = currentBook.authorId == viewModel.currentUserId
        val isLiked = currentBook.id in likedBookIds

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 700.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Wavy Hero Header
            item(key = "book_hero") {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AnimatedWavyRibbon(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(128.dp),
                        ribbonCount = 3
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("book_detail_back_button")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Box(
                                        modifier = Modifier.size(40.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            if (currentBook.isBoostActive()) {
                                BoostBadgePill(hoursRemaining = currentBook.boostHoursRemaining())
                            } else if (isOwner && currentBook.visibility == "PUBLIC") {
                                Surface(
                                    onClick = { showBoostSheet = true },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                    modifier = Modifier.testTag("boost_book_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Bolt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Boost ($freeBoostsRemaining)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        // Book Cover + Editorial Info
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            BookCoverArt(
                                title = currentBook.title,
                                authorName = currentBook.authorDisplayName,
                                coverUrl = currentBook.coverUrl,
                                genre = currentBook.genre,
                                modifier = Modifier.width(134.dp)
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = currentBook.genre.ifBlank { "Book" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }

                                Text(
                                    text = currentBook.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )

                                if (currentBook.subtitle.isNotBlank()) {
                                    Text(
                                        text = currentBook.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onOpenProfile(currentBook.authorId) }
                                        .padding(vertical = 4.dp)
                                ) {
                                    WriterAvatar(
                                        avatarUrl = currentBook.authorAvatarUrl,
                                        displayName = currentBook.authorDisplayName,
                                        size = 28.dp
                                    )
                                    Text(
                                        text = currentBook.authorDisplayName.ifBlank { "@${currentBook.authorUsername}" },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Text(
                                    text = "${chapters.size.coerceAtLeast(currentBook.chapterCount.toInt())} chapters · ${currentBook.readsCount} reads · ${currentBook.likesCount} likes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Primary Actions Row
            item(key = "book_actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PageOnePillButton(
                        onClick = { onReadChapter(currentBook.id, 0) },
                        enabled = chapters.isNotEmpty(),
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("read_book_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (chapters.isEmpty()) "No Chapters Yet" else "Read Chapter 1")
                    }

                    PageOnePillButton(
                        onClick = { viewModel.toggleBookLike(currentBook) },
                        outlinedAccent = !isLiked,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("like_book_button")
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isLiked) "Unlike book" else "Like book",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(currentBook.likesCount.toString())
                    }

                    if (isOwner) {
                        PageOnePillButton(
                            onClick = { showAddChapterSheet = true },
                            outlinedAccent = true,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("open_add_chapter_sheet_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add chapter", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Blurb Card
            if (currentBook.blurb.isNotBlank()) {
                item(key = "book_blurb") {
                    PageOneCard(
                        cornerRadius = 24.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "About This Book",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = currentBook.blurb,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Table of Contents Header
            item(key = "toc_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Chapters",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${chapters.size} published",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            itemsIndexed(chapters, key = { _, ch -> ch.id }) { index, chapter ->
                val readMins = ceil(chapter.wordCount.coerceAtLeast(100) / 210.0).toInt().coerceAtLeast(1)
                PageOneCard(
                    cornerRadius = 22.dp,
                    onClick = { onReadChapter(currentBook.id, index) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("book_chapter_row_$index")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "CHAPTER ${chapter.chapterNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = chapter.title.ifBlank { "Chapter ${chapter.chapterNumber}" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${chapter.wordCount} words · ~$readMins min read",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Read chapter",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (showBoostSheet) {
            BoostActionSheet(
                targetTitle = currentBook.title,
                targetKindLabel = "Book",
                freeBoostsRemaining = freeBoostsRemaining.toInt(),
                isAlreadyBoosted = currentBook.isBoostActive(),
                hoursRemaining = currentBook.boostHoursRemaining(),
                isBusy = isBusy,
                onConfirmBoost = {
                    viewModel.boostBook(currentBook) {
                        showBoostSheet = false
                    }
                },
                onDismiss = { showBoostSheet = false }
            )
        }

        if (showAddChapterSheet) {
            AddChapterBottomSheet(
                book = currentBook,
                isBusy = isBusy,
                onPublish = { chTitle, chBody ->
                    viewModel.addChapterToBook(currentBook, chTitle, chBody) {
                        showAddChapterSheet = false
                    }
                },
                onDismiss = { showAddChapterSheet = false }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddChapterBottomSheet(
    book: Book,
    isBusy: Boolean,
    onPublish: (title: String, body: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var chapterTitle by remember { mutableStateOf("") }
    var chapterBody by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Add Chapter ${book.chapterCount + 1}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            PageOneInputField(
                value = chapterTitle,
                onValueChange = { chapterTitle = it.take(140) },
                label = "Chapter Title",
                placeholder = "Chapter ${book.chapterCount + 1}",
                singleLine = true
            )
            PageOneInputField(
                value = chapterBody,
                onValueChange = { chapterBody = it.take(40000) },
                label = "Chapter Text",
                placeholder = "Write the next chapter...",
                singleLine = false,
                minLines = 6,
                maxLines = 14
            )
            PageOnePillButton(
                onClick = {
                    onPublish(
                        chapterTitle.ifBlank { "Chapter ${book.chapterCount + 1}" },
                        chapterBody
                    )
                },
                enabled = chapterBody.isNotBlank() && !isBusy,
                isLoading = isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_publish_chapter_button")
            ) {
                Text("Publish Chapter ${book.chapterCount + 1}")
            }
        }
    }
}

/**
 * Editorial distraction-free Chapter Reader with reading progress bar,
 * typography size stepper, and spring horizontal slide chapter transitions.
 */
@Composable
fun ChapterReaderScreen(
    bookId: String,
    initialChapterIndex: Int,
    viewModel: DriftViewModel,
    onBack: () -> Unit
) {
    val bookFlow = remember(bookId) { viewModel.observeBook(bookId) }
    val book by bookFlow.collectAsState(initial = null)
    val chaptersFlow = remember(book?.id, book?.visibility, book?.authorId) {
        book?.let { viewModel.observeBookChapters(it) }
    }
    val chapters by (chaptersFlow?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList<BookChapter>()) })

    val reducedMotion = LocalDriftAccessibility.current.reducedMotion
    var currentIndex by remember(bookId, initialChapterIndex) { mutableIntStateOf(initialChapterIndex) }
    var fontSizeSp by remember { mutableIntStateOf(18) }

    LaunchedEffect(bookId) {
        viewModel.recordBookRead(bookId)
    }

    val safeIndex = if (chapters.isEmpty()) 0 else currentIndex.coerceIn(0, chapters.lastIndex)
    val scrollState = rememberScrollState()
    LaunchedEffect(safeIndex) {
        scrollState.scrollTo(0)
    }

    val scrollProgress by remember {
        derivedStateOf {
            if (scrollState.maxValue <= 0) 1f
            else (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
        }
    }
    val animatedProgress by animateFloatAsState(
        targetValue = scrollProgress,
        animationSpec = tween(140),
        label = "chapter_read_progress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
    ) {
        // Reader Top Chrome
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("reader_back_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to book",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = book?.title.orEmpty().ifBlank { "Reading" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (chapters.isNotEmpty()) {
                    Text(
                        text = "Chapter ${safeIndex + 1} of ${chapters.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // A- / A+ font size stepper (each button guaranteed >= 48dp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { fontSizeSp = (fontSizeSp - 2).coerceAtLeast(14) },
                    modifier = Modifier.testTag("reader_font_smaller")
                ) {
                    Text(
                        text = "A-",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = { fontSizeSp = (fontSizeSp + 2).coerceAtMost(26) },
                    modifier = Modifier.testTag("reader_font_larger")
                ) {
                    Text(
                        text = "A+",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )

        if (chapters.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return@Column
        }

        // Animated Spring-Slide Chapter Content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = safeIndex,
                transitionSpec = {
                    val forward = targetState > initialState
                    if (reducedMotion) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                    } else {
                        val enterSlide = slideInHorizontally(
                            animationSpec = spring(
                                dampingRatio = 0.86f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { w -> if (forward) w / 4 else -w / 4 }
                        val exitSlide = slideOutHorizontally(
                            animationSpec = spring(
                                dampingRatio = 0.9f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { w -> if (forward) -w / 5 else w / 5 }
                        (enterSlide + fadeIn(tween(220)) + scaleIn(initialScale = 0.97f, animationSpec = tween(220))) togetherWith
                            (exitSlide + fadeOut(tween(160)) + scaleOut(targetScale = 0.97f, animationSpec = tween(180)))
                    }
                },
                label = "chapter_slide_transition"
            ) { index ->
                val chapter = chapters[index]
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "CHAPTER ${chapter.chapterNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = chapter.title.ifBlank { "Chapter ${chapter.chapterNumber}" },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    AnimatedWavyRibbon(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp),
                        ribbonCount = 2
                    )
                    Text(
                        text = chapter.body,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.62f).sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(28.dp))
                }
            }
        }

        // Bottom Chapter Navigation Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PageOnePillButton(
                    onClick = { if (safeIndex > 0) currentIndex = safeIndex - 1 },
                    enabled = safeIndex > 0,
                    outlinedAccent = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reader_prev_chapter")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Previous", maxLines = 1)
                }

                if (safeIndex < chapters.lastIndex) {
                    PageOnePillButton(
                        onClick = { currentIndex = safeIndex + 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reader_next_chapter")
                    ) {
                        Text("Next Chapter", maxLines = 1)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                } else {
                    PageOnePillButton(
                        onClick = onBack,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reader_finish_button")
                    ) {
                        Text("Finish Book", maxLines = 1)
                    }
                }
            }
        }
    }
}
