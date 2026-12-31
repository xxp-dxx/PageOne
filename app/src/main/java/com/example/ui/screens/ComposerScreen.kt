package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.Book
import com.example.data.model.ComposerMode
import com.example.data.model.EntryVisibility
import com.example.data.model.GlassPreset
import com.example.ui.components.AnimatedWavyRibbon
import com.example.ui.components.BookCoverArt
import com.example.ui.components.PageOneCard
import com.example.ui.components.PageOneInputField
import com.example.ui.components.PageOnePillButton
import com.example.ui.components.SlidingSegmentedPillBar
import com.example.ui.theme.LocalDriftAccessibility
import com.example.data.firebase.UiState
import com.example.viewmodel.DriftViewModel

private enum class BookWriteTab(val label: String) {
    NEW_BOOK("New Book"),
    ADD_CHAPTER("Add Chapter")
}

@Composable
fun ComposerScreen(
    viewModel: DriftViewModel,
    bottomInsetPadding: Dp,
    onPublished: () -> Unit,
    onBookPublished: (String) -> Unit = { onPublished() }
) {
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val uploadProgress by viewModel.uploadProgress.collectAsStateWithLifecycle()
    val myBooksState by viewModel.myBooksState.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val reducedMotion = LocalDriftAccessibility.current.reducedMotion

    val myBooks = (myBooksState as? UiState.Success)?.data.orEmpty()
    val authorDisplayName = (myProfileState as? UiState.Success)?.data?.displayName.orEmpty()

    var composerMode by remember { mutableStateOf(ComposerMode.DIARY) }

    // Diary state
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf("Serene") }
    var weather by remember { mutableStateOf("") }
    var tagInput by remember { mutableStateOf("") }
    val tags = remember { mutableStateListOf<String>() }
    val selectedPhotos = remember { mutableStateListOf<Uri>() }
    var selectedVideo by remember { mutableStateOf<Uri?>(null) }
    var visibility by remember { mutableStateOf(EntryVisibility.PUBLIC) }

    // Book state
    var bookWriteTab by remember { mutableStateOf(BookWriteTab.NEW_BOOK) }
    var bookTitle by remember { mutableStateOf("") }
    var bookSubtitle by remember { mutableStateOf("") }
    var bookBlurb by remember { mutableStateOf("") }
    var bookGenre by remember { mutableStateOf("Fiction") }
    var bookCoverUri by remember { mutableStateOf<Uri?>(null) }
    var bookVisibility by remember { mutableStateOf(EntryVisibility.PUBLIC) }
    var firstChapterTitle by remember { mutableStateOf("") }
    var firstChapterBody by remember { mutableStateOf("") }

    // Add-chapter state
    var selectedExistingBookId by remember(myBooks) {
        mutableStateOf(myBooks.firstOrNull()?.id.orEmpty())
    }
    var nextChapterTitle by remember { mutableStateOf("") }
    var nextChapterBody by remember { mutableStateOf("") }

    val moods = listOf("Serene", "Rainy", "Golden", "Electric", "Nostalgic", "Midnight")
    val genres = listOf("Fiction", "Memoir", "Poetry", "Essays", "Sci-Fi", "Travel", "Fantasy", "Journal")

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedPhotos.clear()
            selectedPhotos.addAll(uris.take(6))
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedVideo = uri
        }
    }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            bookCoverUri = uri
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .padding(bottom = bottomInsetPadding + 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (composerMode == ComposerMode.DIARY) "New Page" else "Book Studio",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    val activeVis = if (composerMode == ComposerMode.DIARY) visibility else bookVisibility
                    Text(
                        text = activeVis.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Smooth spring-sliding Diary vs Book mode selector
            SlidingSegmentedPillBar(
                items = ComposerMode.entries,
                selectedItem = composerMode,
                labelFor = { mode ->
                    when (mode) {
                        ComposerMode.DIARY -> "Diary Page"
                        ComposerMode.BOOK -> "Book"
                    }
                },
                onSelect = { composerMode = it },
                testTagFor = { mode -> "composer_mode_${mode.name.lowercase()}" },
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedContent(
                targetState = composerMode,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    if (reducedMotion) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                    } else {
                        val enterSlide = slideInHorizontally(
                            animationSpec = spring(
                                dampingRatio = 0.84f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { width -> if (forward) width / 5 else -width / 5 }
                        val exitSlide = slideOutHorizontally(
                            animationSpec = spring(
                                dampingRatio = 0.9f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { width -> if (forward) -width / 6 else width / 6 }
                        (enterSlide + fadeIn(tween(200)) + scaleIn(initialScale = 0.97f, animationSpec = tween(220))) togetherWith
                            (exitSlide + fadeOut(tween(160)) + scaleOut(targetScale = 0.97f, animationSpec = tween(180)))
                    }
                },
                label = "composer_mode_content"
            ) { mode ->
                when (mode) {
                    ComposerMode.DIARY -> {
                        DiaryComposerForm(
                            title = title,
                            onTitleChange = { title = it.take(120) },
                            body = body,
                            onBodyChange = { body = it.take(10000) },
                            selectedMood = selectedMood,
                            moods = moods,
                            onSelectMood = { selectedMood = it },
                            weather = weather,
                            onWeatherChange = { weather = it.take(40) },
                            tagInput = tagInput,
                            onTagInputChange = { tagInput = it.take(24) },
                            tags = tags,
                            onAddTag = {
                                val clean = tagInput.trim().removePrefix("#")
                                if (clean.isNotEmpty() && clean !in tags && tags.size < 8) {
                                    tags.add(clean)
                                    tagInput = ""
                                }
                            },
                            onRemoveTag = { tags.remove(it) },
                            selectedPhotos = selectedPhotos,
                            onPickPhotos = {
                                multiPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemovePhoto = { selectedPhotos.remove(it) },
                            selectedVideo = selectedVideo,
                            onPickVideo = {
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            onRemoveVideo = { selectedVideo = null },
                            uploadProgress = uploadProgress,
                            visibility = visibility,
                            onVisibilityChange = { visibility = it },
                            isBusy = isBusy,
                            onPublish = {
                                viewModel.publishDiaryEntry(
                                    title = title,
                                    body = body,
                                    mood = selectedMood,
                                    weather = weather,
                                    tags = tags.toList(),
                                    photoUris = selectedPhotos.toList(),
                                    videoUri = selectedVideo,
                                    glassPreset = GlassPreset.AURORA.id,
                                    visibility = visibility.id,
                                    onSuccess = {
                                        title = ""
                                        body = ""
                                        weather = ""
                                        tags.clear()
                                        selectedPhotos.clear()
                                        selectedVideo = null
                                        onPublished()
                                    }
                                )
                            }
                        )
                    }

                    ComposerMode.BOOK -> {
                        BookComposerForm(
                            writeTab = bookWriteTab,
                            onSelectWriteTab = { bookWriteTab = it },
                            myBooks = myBooks,
                            authorDisplayName = authorDisplayName,
                            bookTitle = bookTitle,
                            onBookTitleChange = { bookTitle = it.take(120) },
                            bookSubtitle = bookSubtitle,
                            onBookSubtitleChange = { bookSubtitle = it.take(160) },
                            bookBlurb = bookBlurb,
                            onBookBlurbChange = { bookBlurb = it.take(1200) },
                            bookGenre = bookGenre,
                            genres = genres,
                            onSelectGenre = { bookGenre = it },
                            bookCoverUri = bookCoverUri,
                            onPickCover = {
                                coverPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onClearCover = { bookCoverUri = null },
                            bookVisibility = bookVisibility,
                            onBookVisibilityChange = { bookVisibility = it },
                            firstChapterTitle = firstChapterTitle,
                            onFirstChapterTitleChange = { firstChapterTitle = it.take(120) },
                            firstChapterBody = firstChapterBody,
                            onFirstChapterBodyChange = { firstChapterBody = it.take(30000) },
                            selectedExistingBookId = selectedExistingBookId,
                            onSelectExistingBook = { selectedExistingBookId = it },
                            nextChapterTitle = nextChapterTitle,
                            onNextChapterTitleChange = { nextChapterTitle = it.take(120) },
                            nextChapterBody = nextChapterBody,
                            onNextChapterBodyChange = { nextChapterBody = it.take(30000) },
                            uploadProgress = uploadProgress,
                            isBusy = isBusy,
                            onPublishBook = {
                                viewModel.publishBookWithFirstChapter(
                                    title = bookTitle,
                                    subtitle = bookSubtitle,
                                    blurb = bookBlurb,
                                    coverUri = bookCoverUri,
                                    genre = bookGenre,
                                    tags = listOf(bookGenre.lowercase()),
                                    visibility = bookVisibility.id,
                                    chapterTitle = firstChapterTitle.ifBlank { "Chapter 1" },
                                    chapterBody = firstChapterBody,
                                    onSuccess = { bookId ->
                                        bookTitle = ""
                                        bookSubtitle = ""
                                        bookBlurb = ""
                                        bookCoverUri = null
                                        firstChapterTitle = ""
                                        firstChapterBody = ""
                                        onBookPublished(bookId)
                                    }
                                )
                            },
                            onPublishNextChapter = { targetBook ->
                                viewModel.addChapterToBook(
                                    book = targetBook,
                                    chapterTitle = nextChapterTitle.ifBlank { "Chapter ${targetBook.chapterCount + 1}" },
                                    chapterBody = nextChapterBody,
                                    onSuccess = {
                                        nextChapterTitle = ""
                                        nextChapterBody = ""
                                        onBookPublished(targetBook.id)
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiaryComposerForm(
    title: String,
    onTitleChange: (String) -> Unit,
    body: String,
    onBodyChange: (String) -> Unit,
    selectedMood: String,
    moods: List<String>,
    onSelectMood: (String) -> Unit,
    weather: String,
    onWeatherChange: (String) -> Unit,
    tagInput: String,
    onTagInputChange: (String) -> Unit,
    tags: List<String>,
    onAddTag: () -> Unit,
    onRemoveTag: (String) -> Unit,
    selectedPhotos: List<Uri>,
    onPickPhotos: () -> Unit,
    onRemovePhoto: (Uri) -> Unit,
    selectedVideo: Uri?,
    onPickVideo: () -> Unit,
    onRemoveVideo: () -> Unit,
    uploadProgress: Float?,
    visibility: EntryVisibility,
    onVisibilityChange: (EntryVisibility) -> Unit,
    isBusy: Boolean,
    onPublish: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PageOneCard(cornerRadius = 28.dp) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PageOneInputField(
                    value = title,
                    onValueChange = onTitleChange,
                    label = "Entry Title",
                    placeholder = "Rain on the late tram...",
                    singleLine = true,
                    modifier = Modifier.testTag("composer_title_input")
                )

                val words = body.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size
                PageOneInputField(
                    value = body,
                    onValueChange = onBodyChange,
                    label = "Your Page",
                    placeholder = "Capture what you noticed, felt, or overheard today...",
                    singleLine = false,
                    minLines = 6,
                    maxLines = 14,
                    supportingText = "$words words · ${body.length}/10000",
                    modifier = Modifier.testTag("composer_body_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Mood",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        moods.forEach { mood ->
                            ComposerPillChip(
                                label = mood,
                                selected = selectedMood == mood,
                                onClick = { onSelectMood(mood) }
                            )
                        }
                    }
                }

                PageOneInputField(
                    value = weather,
                    onValueChange = onWeatherChange,
                    label = "Atmosphere / Weather (optional)",
                    placeholder = "14°C Misty dusk",
                    singleLine = true
                )

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PageOneInputField(
                        value = tagInput,
                        onValueChange = onTagInputChange,
                        label = "Add Topic Tag",
                        placeholder = "midnight-walk",
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    PageOnePillButton(
                        onClick = onAddTag,
                        outlinedAccent = true,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Text("Add", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }

                if (tags.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tags.forEach { tag ->
                            ComposerPillChip(
                                label = "#$tag ×",
                                selected = true,
                                onClick = { onRemoveTag(tag) }
                            )
                        }
                    }
                }
            }
        }

        // Zero-Permission Android Photo Picker Media Attachments
        PageOneCard(cornerRadius = 28.dp) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Photos & Video Clip", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PageOnePillButton(
                        onClick = onPickPhotos,
                        outlinedAccent = true,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_photos_button")
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Photos (${selectedPhotos.size})",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    PageOnePillButton(
                        onClick = onPickVideo,
                        outlinedAccent = true,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_video_button")
                    ) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (selectedVideo == null) "Video Clip" else "1 Video",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (selectedPhotos.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(selectedPhotos) { uri ->
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(20.dp))
                            ) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = "Selected photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = { onRemovePhoto(uri) },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.68f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Remove photo",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedVideo != null) {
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
                            Text("Video clip attached", style = MaterialTheme.typography.bodyMedium)
                            IconButton(onClick = onRemoveVideo) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove video", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                uploadProgress?.let { progress ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Uploading media ${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }
        }

        // Visibility Card
        PageOneCard(cornerRadius = 28.dp) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Visibility", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EntryVisibility.entries.forEach { vis ->
                        ComposerPillChip(
                            label = vis.label,
                            selected = visibility == vis,
                            onClick = { onVisibilityChange(vis) }
                        )
                    }
                }
            }
        }

        PageOnePillButton(
            onClick = onPublish,
            enabled = title.isNotBlank() && body.isNotBlank() && !isBusy,
            isLoading = isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("publish_entry_button")
        ) {
            Text(
                text = if (visibility == EntryVisibility.PRIVATE) "Save Private Draft" else "Publish Entry",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BookComposerForm(
    writeTab: BookWriteTab,
    onSelectWriteTab: (BookWriteTab) -> Unit,
    myBooks: List<Book>,
    authorDisplayName: String,
    bookTitle: String,
    onBookTitleChange: (String) -> Unit,
    bookSubtitle: String,
    onBookSubtitleChange: (String) -> Unit,
    bookBlurb: String,
    onBookBlurbChange: (String) -> Unit,
    bookGenre: String,
    genres: List<String>,
    onSelectGenre: (String) -> Unit,
    bookCoverUri: Uri?,
    onPickCover: () -> Unit,
    onClearCover: () -> Unit,
    bookVisibility: EntryVisibility,
    onBookVisibilityChange: (EntryVisibility) -> Unit,
    firstChapterTitle: String,
    onFirstChapterTitleChange: (String) -> Unit,
    firstChapterBody: String,
    onFirstChapterBodyChange: (String) -> Unit,
    selectedExistingBookId: String,
    onSelectExistingBook: (String) -> Unit,
    nextChapterTitle: String,
    onNextChapterTitleChange: (String) -> Unit,
    nextChapterBody: String,
    onNextChapterBodyChange: (String) -> Unit,
    uploadProgress: Float?,
    isBusy: Boolean,
    onPublishBook: () -> Unit,
    onPublishNextChapter: (Book) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Wavy accent studio banner + New Book vs Add Chapter sub-toggle
        PageOneCard(cornerRadius = 28.dp) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    AnimatedWavyRibbon(modifier = Modifier.fillMaxSize(), ribbonCount = 2)
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Multi-Chapter Book Publishing",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                    SlidingSegmentedPillBar(
                        items = BookWriteTab.entries,
                        selectedItem = writeTab,
                        labelFor = { it.label },
                        onSelect = onSelectWriteTab,
                        testTagFor = { "book_submode_${it.name.lowercase()}" },
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (writeTab == BookWriteTab.NEW_BOOK) {
            // Cover Picker & Live 2:3 Preview Card
            PageOneCard(cornerRadius = 28.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.width(106.dp)) {
                        if (bookCoverUri != null) {
                            BookCoverArt(
                                title = bookTitle.ifBlank { "Your Book" },
                                authorName = authorDisplayName,
                                coverUrl = bookCoverUri.toString(),
                                genre = bookGenre,
                                compact = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            BookCoverArt(
                                title = bookTitle.ifBlank { "Your Book" },
                                authorName = authorDisplayName,
                                coverUrl = "",
                                genre = bookGenre,
                                compact = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Book Cover",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Upload a 2:3 cover photo from your gallery, or keep Page One's editorial wave cover.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PageOnePillButton(
                                onClick = onPickCover,
                                outlinedAccent = true,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("pick_book_cover_button")
                            ) {
                                Icon(
                                    Icons.Filled.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (bookCoverUri == null) "Upload Cover" else "Change",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                            if (bookCoverUri != null) {
                                IconButton(onClick = onClearCover) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove cover image",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Book Metadata Card
            PageOneCard(cornerRadius = 28.dp) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Book Details", style = MaterialTheme.typography.titleMedium)

                    PageOneInputField(
                        value = bookTitle,
                        onValueChange = onBookTitleChange,
                        label = "Book Title",
                        placeholder = "The Glass Archipelago",
                        singleLine = true,
                        modifier = Modifier.testTag("book_title_input")
                    )

                    PageOneInputField(
                        value = bookSubtitle,
                        onValueChange = onBookSubtitleChange,
                        label = "Subtitle (optional)",
                        placeholder = "Letters from a winter crossing",
                        singleLine = true
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Genre",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            genres.forEach { g ->
                                ComposerPillChip(
                                    label = g,
                                    selected = bookGenre == g,
                                    onClick = { onSelectGenre(g) }
                                )
                            }
                        }
                    }

                    PageOneInputField(
                        value = bookBlurb,
                        onValueChange = onBookBlurbChange,
                        label = "Synopsis / Blurb",
                        placeholder = "A short hook for readers discovering your book...",
                        singleLine = false,
                        minLines = 3,
                        maxLines = 6
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Visibility",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(EntryVisibility.PUBLIC, EntryVisibility.PRIVATE).forEach { vis ->
                                ComposerPillChip(
                                    label = vis.label,
                                    selected = bookVisibility == vis,
                                    onClick = { onBookVisibilityChange(vis) }
                                )
                            }
                        }
                    }
                }
            }

            // Chapter 1 Card
            PageOneCard(cornerRadius = 28.dp) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Chapter 1", style = MaterialTheme.typography.titleMedium)

                    PageOneInputField(
                        value = firstChapterTitle,
                        onValueChange = onFirstChapterTitleChange,
                        label = "Chapter 1 Title",
                        placeholder = "Departure at Dawn",
                        singleLine = true,
                        modifier = Modifier.testTag("chapter_title_input")
                    )

                    val chWords = firstChapterBody.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size
                    PageOneInputField(
                        value = firstChapterBody,
                        onValueChange = onFirstChapterBodyChange,
                        label = "Chapter 1 Text",
                        placeholder = "Write the opening chapter of your book...",
                        singleLine = false,
                        minLines = 7,
                        maxLines = 18,
                        supportingText = "$chWords words · ${firstChapterBody.length}/30000",
                        modifier = Modifier.testTag("chapter_body_input")
                    )

                    uploadProgress?.let { progress ->
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }

            PageOnePillButton(
                onClick = onPublishBook,
                enabled = bookTitle.isNotBlank() && firstChapterBody.isNotBlank() && !isBusy,
                isLoading = isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_book_button")
            ) {
                Text(
                    text = if (bookVisibility == EntryVisibility.PRIVATE) "Save Private Book" else "Publish Book & Chapter 1",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }
        } else {
            // Add Chapter to Existing Book
            if (myBooks.isEmpty()) {
                PageOneCard(cornerRadius = 28.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No Books Yet",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Create your first book under \"New Book\" before adding follow-up chapters.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PageOnePillButton(
                            onClick = { onSelectWriteTab(BookWriteTab.NEW_BOOK) },
                            outlinedAccent = true
                        ) {
                            Text("Start a New Book")
                        }
                    }
                }
            } else {
                val selectedBook = myBooks.firstOrNull { it.id == selectedExistingBookId } ?: myBooks.first()

                PageOneCard(cornerRadius = 28.dp) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Choose a Book", style = MaterialTheme.typography.titleMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(myBooks, key = { it.id }) { book ->
                                val isSelected = book.id == selectedBook.id
                                Surface(
                                    onClick = { onSelectExistingBook(book.id) },
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.width(126.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        BookCoverArt(
                                            title = book.title,
                                            authorName = book.authorDisplayName,
                                            coverUrl = book.coverUrl,
                                            genre = book.genre,
                                            compact = true,
                                            cornerRadius = 12.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = book.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${book.chapterCount} ch.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                PageOneCard(cornerRadius = 28.dp) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Chapter ${selectedBook.chapterCount + 1} · ${selectedBook.title}",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        PageOneInputField(
                            value = nextChapterTitle,
                            onValueChange = onNextChapterTitleChange,
                            label = "Chapter Title",
                            placeholder = "Chapter ${selectedBook.chapterCount + 1}",
                            singleLine = true
                        )
                        val words = nextChapterBody.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size
                        PageOneInputField(
                            value = nextChapterBody,
                            onValueChange = onNextChapterBodyChange,
                            label = "Chapter Text",
                            placeholder = "Continue your story...",
                            singleLine = false,
                            minLines = 7,
                            maxLines = 18,
                            supportingText = "$words words · ${nextChapterBody.length}/30000"
                        )
                    }
                }

                PageOnePillButton(
                    onClick = { onPublishNextChapter(selectedBook) },
                    enabled = nextChapterBody.isNotBlank() && !isBusy,
                    isLoading = isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_chapter_button")
                ) {
                    Text(
                        text = "Publish Chapter ${selectedBook.chapterCount + 1}",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ComposerPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
