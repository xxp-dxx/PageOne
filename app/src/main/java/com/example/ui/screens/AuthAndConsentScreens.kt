package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.data.auth.GoogleSignInButton
import com.example.data.auth.attemptAutoSignIn
import com.example.data.model.AppTheme
import com.example.data.model.EntryVisibility
import com.example.data.repository.UserAndSocialRepository
import com.example.ui.components.PageOneCard
import com.example.ui.components.PageOneCrest
import com.example.ui.components.PageOneInputField
import com.example.ui.components.PageOnePillButton
import com.example.ui.components.ThemeSelectorGrid
import com.example.ui.components.WavyHairlineAccent
import com.example.ui.components.WriterAvatar
import com.example.util.DateUtils
import kotlinx.coroutines.delay

@Composable
fun AuthScreen(
    selectedTheme: AppTheme,
    onSelectTheme: (AppTheme) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
        delay(350L)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(340)) + slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 14 }
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top chrome: Circular Crest + Theme Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PageOneCrest(modifier = Modifier.size(40.dp))
                    Surface(
                        onClick = {
                            val entries = AppTheme.entries
                            val next = entries[(entries.indexOf(selectedTheme) + 1) % entries.size]
                            onSelectTheme(next)
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = "Switch theme",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = selectedTheme.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Hero Headline + Wavy Hairline Accent + Pill Action (Image 1 middle phone)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Page One",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Quiet your feed. Keep your craft.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(18.dp))
                    WavyHairlineAccent(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    )
                    Spacer(Modifier.height(28.dp))

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }

                    GoogleSignInButton(
                        onAuthSuccess = {
                            errorMessage = null
                            onAuthSuccess()
                        },
                        onAuthError = { msg -> errorMessage = msg },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "End-to-end encrypted letters · EU DSA controls",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Bottom Palette Selector Pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 12.dp)
                ) {
                    AppTheme.entries.forEach { theme ->
                        val active = theme == selectedTheme
                        Surface(
                            onClick = { onSelectTheme(theme) },
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = theme.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingConsentScreen(
    initialDisplayName: String,
    initialHandle: String,
    initialBio: String,
    initialAvatarUrl: String,
    termsAlreadyAccepted: Boolean,
    selectedTheme: AppTheme,
    onSelectTheme: (AppTheme) -> Unit,
    onCheckHandle: suspend (String) -> Result<Boolean>,
    onSaveProfileStep: (
        handle: String,
        displayName: String,
        bio: String,
        newAvatarUri: Uri?,
        personalizedFeed: Boolean,
        onSaved: () -> Unit
    ) -> Unit,
    onPublishFirstEntry: (
        title: String,
        body: String,
        mood: String,
        photoUris: List<Uri>,
        videoUri: Uri?,
        visibility: String,
        onPublished: () -> Unit
    ) -> Unit,
    onFinishOnboarding: () -> Unit,
    isBusy: Boolean,
    uploadProgress: Float?
) {
    var step by remember { mutableIntStateOf(if (termsAlreadyAccepted && initialHandle.isNotBlank()) 2 else 0) }
    var personalizedFeed by remember { mutableStateOf(true) }
    var acceptedGuidelines by remember { mutableStateOf(termsAlreadyAccepted) }

    var handle by remember(initialHandle) { mutableStateOf(initialHandle) }
    var displayName by remember(initialDisplayName) {
        mutableStateOf(initialDisplayName.ifBlank { "Page One Writer" })
    }
    var bio by remember(initialBio) {
        mutableStateOf(
            if (initialBio == "Writing pages on Page One." || initialBio == "Writing quiet pages on Drift.") ""
            else initialBio
        )
    }
    var pendingAvatarUri by remember { mutableStateOf<Uri?>(null) }

    var handleAvailable by remember { mutableStateOf<Boolean?>(null) }
    var checkingHandle by remember { mutableStateOf(false) }

    LaunchedEffect(handle) {
        val clean = handle.trim().lowercase()
        if (!UserAndSocialRepository.HANDLE_REGEX.matches(clean)) {
            handleAvailable = null
            return@LaunchedEffect
        }
        if (clean == initialHandle && initialHandle.isNotBlank()) {
            handleAvailable = true
            return@LaunchedEffect
        }
        checkingHandle = true
        delay(300)
        handleAvailable = onCheckHandle(clean).getOrNull()
        checkingHandle = false
    }

    if (step in 1..2) {
        BackHandler(enabled = !isBusy) {
            step = (step - 1).coerceAtLeast(0)
        }
    }

    val targetProgress = when (step) {
        0 -> 0.33f
        1 -> 0.66f
        else -> 1f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
        label = "onboarding_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (step < 3) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (step > 0) {
                                Surface(
                                    onClick = { if (!isBusy) step -= 1 },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Previous step",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            } else {
                                PageOneCrest(modifier = Modifier.size(36.dp))
                            }
                            Text(
                                text = "Step ${step + 1} of 3",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (step == 2) {
                            TextButton(
                                onClick = onFinishOnboarding,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("skip_first_entry_button")
                            ) {
                                Text("Skip for now")
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState > initialState
                    val slideIn = slideInHorizontally(
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                    ) { width -> if (forward) width / 3 else -width / 3 }
                    val slideOut = slideOutHorizontally(
                        animationSpec = tween(220)
                    ) { width -> if (forward) -width / 4 else width / 4 }
                    (slideIn + fadeIn(tween(260))) togetherWith (slideOut + fadeOut(tween(180))) using
                        SizeTransform(clip = false)
                },
                modifier = Modifier.weight(1f),
                label = "onboarding_step_transition"
            ) { currentStep ->
                when (currentStep) {
                    0 -> OnboardingThemeAndConsentStep(
                        selectedTheme = selectedTheme,
                        onSelectTheme = onSelectTheme,
                        personalizedFeed = personalizedFeed,
                        onTogglePersonalized = { personalizedFeed = it },
                        acceptedGuidelines = acceptedGuidelines,
                        onToggleGuidelines = { acceptedGuidelines = it },
                        onContinue = { step = 1 }
                    )

                    1 -> OnboardingProfileStep(
                        handle = handle,
                        onHandleChange = { handle = it },
                        displayName = displayName,
                        onDisplayNameChange = { displayName = it },
                        bio = bio,
                        onBioChange = { bio = it },
                        currentAvatarUrl = initialAvatarUrl,
                        pendingAvatarUri = pendingAvatarUri,
                        onAvatarPicked = { pendingAvatarUri = it },
                        handleAvailable = handleAvailable,
                        checkingHandle = checkingHandle,
                        isBusy = isBusy,
                        uploadProgress = uploadProgress,
                        onContinue = {
                            onSaveProfileStep(
                                handle,
                                displayName,
                                bio.ifBlank { "Writing pages on Page One." },
                                pendingAvatarUri,
                                personalizedFeed
                            ) {
                                step = 2
                            }
                        }
                    )

                    2 -> OnboardingFirstEntryStep(
                        displayName = displayName,
                        isBusy = isBusy,
                        uploadProgress = uploadProgress,
                        onPublish = { title, body, mood, photos, video, visibility ->
                            onPublishFirstEntry(title, body, mood, photos, video, visibility) {
                                step = 3
                            }
                        }
                    )

                    else -> OnboardingCelebrationStep(
                        displayName = displayName,
                        onEnterApp = onFinishOnboarding
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingThemeAndConsentStep(
    selectedTheme: AppTheme,
    onSelectTheme: (AppTheme) -> Unit,
    personalizedFeed: Boolean,
    onTogglePersonalized: (Boolean) -> Unit,
    acceptedGuidelines: Boolean,
    onToggleGuidelines: (Boolean) -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Set your paper & ink.",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Pick your shell palette now—switch it anytime in Settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        ThemeSelectorGrid(
            selectedTheme = selectedTheme,
            onSelectTheme = onSelectTheme
        )

        PageOneCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Personalized For You (EU DSA)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Rank by reading dwell & mood. Toggle to chronological anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = personalizedFeed,
                        onCheckedChange = onTogglePersonalized,
                        modifier = Modifier.testTag("gdpr_personalization_switch")
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onToggleGuidelines(!acceptedGuidelines) }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = acceptedGuidelines,
                        onCheckedChange = onToggleGuidelines,
                        modifier = Modifier.testTag("terms_accept_checkbox")
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "I accept Page One's Community Guidelines and Privacy Notice (zero tolerance for abuse; full Report, Block, Export & Delete controls).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        PageOnePillButton(
            onClick = onContinue,
            enabled = acceptedGuidelines,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_step1_continue")
        ) {
            Text("Continue to Your Identity", style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun OnboardingProfileStep(
    handle: String,
    onHandleChange: (String) -> Unit,
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    bio: String,
    onBioChange: (String) -> Unit,
    currentAvatarUrl: String,
    pendingAvatarUri: Uri?,
    onAvatarPicked: (Uri) -> Unit,
    handleAvailable: Boolean?,
    checkingHandle: Boolean,
    isBusy: Boolean,
    uploadProgress: Float?,
    onContinue: () -> Unit
) {
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAvatarPicked(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Claim your pen name.",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Add a portrait, reserve your @handle, and introduce your voice.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        PageOneCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .clickable {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("onboarding_pfp_picker"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (pendingAvatarUri != null) {
                            AsyncImage(
                                model = pendingAvatarUri,
                                contentDescription = "Selected profile picture",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .border(1.5.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                            )
                        } else {
                            WriterAvatar(
                                avatarUrl = currentAvatarUrl,
                                displayName = displayName,
                                size = 76.dp
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Portrait (optional)", style = MaterialTheme.typography.titleSmall)
                        Surface(
                            onClick = {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.heightIn(min = 46.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (pendingAvatarUri != null || currentAvatarUrl.isNotBlank()) "Change Photo" else "Choose Photo",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (uploadProgress != null) {
                    LinearProgressIndicator(progress = { uploadProgress }, modifier = Modifier.fillMaxWidth())
                }

                PageOneInputField(
                    value = handle,
                    onValueChange = { input ->
                        onHandleChange(
                            input.lowercase().filter { it.isLetterOrDigit() || it == '_' || it == '.' }.take(20)
                        )
                    },
                    label = "Unique @username",
                    placeholder = "pen_name",
                    prefix = "@",
                    supportingText = when {
                        handle.isBlank() -> "3-20 chars: lowercase letters, numbers, _ or ."
                        !UserAndSocialRepository.HANDLE_REGEX.matches(handle) -> "Must be 3-20 valid characters"
                        checkingHandle -> "Checking availability..."
                        handleAvailable == true -> "@$handle is available"
                        handleAvailable == false -> "@$handle is already taken"
                        else -> null
                    },
                    supportingColor = when {
                        handle.isNotBlank() && (!UserAndSocialRepository.HANDLE_REGEX.matches(handle) || handleAvailable == false) -> MaterialTheme.colorScheme.error
                        handleAvailable == true -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    trailingContent = {
                        when {
                            checkingHandle -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            handleAvailable == true -> Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = "Available",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    modifier = Modifier.testTag("onboarding_handle_input")
                )

                PageOneInputField(
                    value = displayName,
                    onValueChange = { onDisplayNameChange(it.take(50)) },
                    label = "Display Name",
                    placeholder = "Freya Sinclair",
                    modifier = Modifier.testTag("onboarding_display_name_input")
                )

                PageOneInputField(
                    value = bio,
                    onValueChange = { onBioChange(it.take(300)) },
                    label = "Short Bio",
                    placeholder = "Collecting late-night train notes and sunlit postcards...",
                    singleLine = false,
                    minLines = 3,
                    maxLines = 4,
                    supportingText = "${bio.length}/300",
                    modifier = Modifier.testTag("onboarding_bio_input")
                )
            }
        }

        val canProceed = UserAndSocialRepository.HANDLE_REGEX.matches(handle) &&
            handleAvailable != false &&
            displayName.isNotBlank() &&
            !isBusy

        PageOnePillButton(
            onClick = onContinue,
            enabled = canProceed,
            isLoading = isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("complete_onboarding_button")
        ) {
            Text("Save & Write Today's Page", style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun OnboardingFirstEntryStep(
    displayName: String,
    isBusy: Boolean,
    uploadProgress: Float?,
    onPublish: (
        title: String,
        body: String,
        mood: String,
        photoUris: List<Uri>,
        videoUri: Uri?,
        visibility: String
    ) -> Unit
) {
    val todayLabel = remember {
        DateUtils.todayPrettyLabel()
    }
    val starterPrompts = listOf(
        "My Page One today",
        "Something I noticed today",
        "A quiet win from today",
        "What's on my mind tonight"
    )
    val moods = listOf("Serene", "Hopeful", "Reflective", "Golden", "Rainy", "Midnight")

    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf("Reflective") }
    val selectedPhotos = remember { mutableStateListOf<Uri>() }
    var selectedVideo by remember { mutableStateOf<Uri?>(null) }
    var visibility by remember { mutableStateOf(EntryVisibility.PUBLIC) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedPhotos.clear()
            selectedPhotos.addAll(uris.take(4))
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedVideo = uri
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EditNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = todayLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "Start your first chapter.",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${displayName.substringBefore(' ')}, drop one honest scene from today to ignite your streak.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            starterPrompts.forEach { prompt ->
                val selected = title == prompt
                Surface(
                    onClick = { title = prompt },
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        PageOneCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PageOneInputField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = "Today's Headline",
                    placeholder = "Coffee before the rain...",
                    modifier = Modifier.testTag("onboarding_entry_title_input")
                )

                val words = body.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size
                PageOneInputField(
                    value = body,
                    onValueChange = { body = it.take(10000) },
                    label = "Your Page",
                    placeholder = "What happened today, or what do you want to remember?",
                    singleLine = false,
                    minLines = 5,
                    maxLines = 10,
                    supportingText = "$words words",
                    modifier = Modifier.testTag("onboarding_entry_body_input")
                )

                Text("Mood", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    moods.forEach { mood ->
                        val active = selectedMood == mood
                        Surface(
                            onClick = { selectedMood = mood },
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = mood,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = {
                            multiPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Photos (${selectedPhotos.size})", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                    Surface(
                        onClick = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (selectedVideo == null) "Video" else "1 Video", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }

                if (selectedPhotos.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectedPhotos) { uri ->
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            ) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = "Selected photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = { selectedPhotos.remove(uri) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f))
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }

                if (uploadProgress != null) {
                    LinearProgressIndicator(progress = { uploadProgress }, modifier = Modifier.fillMaxWidth())
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EntryVisibility.entries.forEach { vis ->
                        val active = visibility == vis
                        Surface(
                            onClick = { visibility = vis },
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = vis.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        PageOnePillButton(
            onClick = {
                onPublish(
                    title.ifBlank { "My Page One" },
                    body,
                    selectedMood,
                    selectedPhotos.toList(),
                    selectedVideo,
                    visibility.id
                )
            },
            enabled = body.isNotBlank() && !isBusy,
            isLoading = isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_publish_button")
        ) {
            Text(
                text = if (visibility == EntryVisibility.PRIVATE) "Save Draft & Enter Page One" else "Publish Page One",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OnboardingCelebrationStep(
    displayName: String,
    onEnterApp: () -> Unit
) {
    val badgeScale = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) {
        badgeScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
        delay(1500)
        onEnterApp()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        PageOneCard(
            cornerRadius = 28.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .scale(badgeScale.value)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = "Streak Ignited",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Text(
                    text = "Page One Published!",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Day 1 streak lit, ${displayName.substringBefore(' ')}. Your feed is ready.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                PageOnePillButton(
                    onClick = onEnterApp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open My Feed", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
