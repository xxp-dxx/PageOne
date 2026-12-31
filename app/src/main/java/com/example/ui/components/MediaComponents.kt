package com.example.ui.components

import android.net.Uri
import android.util.Base64
import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppTheme
import com.example.data.model.FollowedWriterStripItem
import com.example.ui.theme.LocalAppTheme
import kotlin.math.abs

/**
 * Decodes `data:image/...;base64,...` strings into ByteArray so Coil 2 renders both
 * remote HTTPS URLs and resilient inline JPEG Data-URIs seamlessly.
 */
@Composable
fun rememberCoilImageModel(url: String): Any = remember(url) {
    if (url.startsWith("data:image", ignoreCase = true) && url.contains("base64,")) {
        runCatching {
            val base64Part = url.substringAfter("base64,")
            Base64.decode(base64Part, Base64.DEFAULT)
        }.getOrElse { url }
    } else {
        url
    }
}

/**
 * Tactile 2:3 editorial Book Cover with spine crease.
 * Renders the user's uploaded cover photo if present, or an expressive dusty-pastel +
 * wavy-contour typographic book cover otherwise.
 */
@Composable
fun BookCoverArt(
    title: String,
    authorName: String,
    coverUrl: String,
    genre: String = "",
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    compact: Boolean = false
) {
    val isLight = LocalAppTheme.current == AppTheme.SEPIA
    val tileColor = remember(title, authorName, isLight) {
        dustyTileColorForSeed(title + authorName, isLight)
    }
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .aspectRatio(2f / 3f)
            .clip(shape)
            .background(tileColor)
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
    ) {
        if (coverUrl.isNotBlank()) {
            val imageModel = rememberCoilImageModel(coverUrl)
            AsyncImage(
                model = imageModel,
                contentDescription = "$title cover",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle bottom contrast gradient & book spine fold
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.08f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.58f)
                            )
                        )
                    )
            )
        } else {
            // Intentional editorial typographic book cover with wavy contour lines
            OrganicWaveCardOverlay(
                lineColor = Color(0xFF141210),
                animated = !compact,
                modifier = Modifier.fillMaxSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (compact) 14.dp else 18.dp,
                        end = if (compact) 10.dp else 14.dp,
                        top = if (compact) 12.dp else 16.dp,
                        bottom = if (compact) 12.dp else 16.dp
                    ),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (genre.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF141210).copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = genre,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF141210),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.height(4.dp))
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title.ifBlank { "Untitled Book" },
                        style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF141210),
                        maxLines = if (compact) 3 else 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (authorName.isNotBlank()) {
                        Text(
                            text = authorName,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF141210).copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Tactile left book spine crease
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(12.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.30f),
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

/**
 * Circular writer avatar with thin light ring.
 * Supports remote URLs, inline Data-URIs, and expressive vector portraits.
 */
@Composable
fun WriterAvatar(
    avatarUrl: String,
    displayName: String,
    size: Dp = 46.dp,
    hasUnread: Boolean = false,
    unreadCount: Int = 0,
    ringBackgroundColor: Color = MaterialTheme.colorScheme.background,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ringModifier = if (hasUnread) {
        Modifier.border(
            width = 2.dp,
            brush = Brush.sweepGradient(
                listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.secondary,
                    MaterialTheme.colorScheme.primary
                )
            ),
            shape = CircleShape
        )
    } else {
        Modifier.border(1.25.dp, Color.White.copy(alpha = 0.72f), CircleShape)
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .then(ringModifier)
                .padding(if (hasUnread) 2.5.dp else 1.5.dp)
                .clip(CircleShape)
                .background(ringBackgroundColor)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            if (avatarUrl.isNotBlank()) {
                val imageModel = rememberCoilImageModel(avatarUrl)
                AsyncImage(
                    model = imageModel,
                    contentDescription = "$displayName avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                ExpressiveVectorPortrait(
                    seed = displayName.ifBlank { "PageOne" },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (unreadCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(1.5.dp, ringBackgroundColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Deterministic expressive portrait illustration in warm editorial color grading.
 */
@Composable
private fun ExpressiveVectorPortrait(
    seed: String,
    modifier: Modifier = Modifier
) {
    val hash = abs(seed.hashCode())
    val bgPalettes = listOf(
        Color(0xFFC98B6B) to Color(0xFF9C5D43),
        Color(0xFF8AA89E) to Color(0xFF56766D),
        Color(0xFFC4929F) to Color(0xFF8C5566),
        Color(0xFFD1AE62) to Color(0xFF9A7732),
        Color(0xFF967AA8) to Color(0xFF634877)
    )
    val skinTones = listOf(
        Color(0xFFF0C6A8),
        Color(0xFFD99E76),
        Color(0xFFA86F4C),
        Color(0xFF7B4C32),
        Color(0xFFF6D5BD)
    )
    val hairTones = listOf(
        Color(0xFF1F1918),
        Color(0xFF4A2B1D),
        Color(0xFF8E492A),
        Color(0xFFD8B87E),
        Color(0xFF332D3B)
    )
    val coatTones = listOf(
        Color(0xFF1A1B20),
        Color(0xFF2F3E46),
        Color(0xFF6E352C),
        Color(0xFF3E3552),
        Color(0xFF282623)
    )

    val (bgTop, bgBottom) = bgPalettes[hash % bgPalettes.size]
    val skin = skinTones[(hash / 7) % skinTones.size]
    val hair = hairTones[(hash / 13) % hairTones.size]
    val coat = coatTones[(hash / 19) % coatTones.size]
    val hasGlasses = (hash % 3) == 0

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(brush = Brush.verticalGradient(listOf(bgTop, bgBottom)))

        drawCircle(
            color = Color.White.copy(alpha = 0.18f),
            radius = w * 0.34f,
            center = Offset(w * 0.56f, h * 0.40f)
        )
        drawCircle(
            color = hair,
            radius = w * 0.27f,
            center = Offset(w * 0.50f, h * 0.37f)
        )
        drawOval(
            color = coat,
            topLeft = Offset(w * 0.14f, h * 0.64f),
            size = Size(w * 0.72f, h * 0.55f)
        )
        drawRect(
            color = skin,
            topLeft = Offset(w * 0.42f, h * 0.52f),
            size = Size(w * 0.16f, h * 0.18f)
        )
        drawOval(
            color = skin,
            topLeft = Offset(w * 0.30f, h * 0.22f),
            size = Size(w * 0.40f, h * 0.42f)
        )
        drawArc(
            color = hair,
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = true,
            topLeft = Offset(w * 0.28f, h * 0.18f),
            size = Size(w * 0.44f, h * 0.24f)
        )
        if (hasGlasses) {
            val lensColor = Color(0xFF18181B)
            drawRoundRect(
                color = lensColor,
                topLeft = Offset(w * 0.34f, h * 0.38f),
                size = Size(w * 0.13f, h * 0.08f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.04f)
            )
            drawRoundRect(
                color = lensColor,
                topLeft = Offset(w * 0.53f, h * 0.38f),
                size = Size(w * 0.13f, h * 0.08f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.04f)
            )
            drawLine(
                color = lensColor,
                start = Offset(w * 0.47f, h * 0.41f),
                end = Offset(w * 0.53f, h * 0.41f),
                strokeWidth = w * 0.025f
            )
        }
    }
}

/**
 * Overlapping circular avatar stack with "+N" pill badge.
 */
@Composable
fun OverlappingWriterAvatarStack(
    writers: List<FollowedWriterStripItem>,
    maxVisible: Int = 3,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (writers.isEmpty()) return
    val shown = writers.take(maxVisible)
    val overflow = (writers.size - shown.size).coerceAtLeast(0)
    val avatarSize = 32.dp

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .height(avatarSize)
                .padding(end = if (overflow > 0) 4.dp else 0.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                shown.forEachIndexed { index, writer ->
                    Box(
                        modifier = Modifier.offset(x = (-6 * index).dp)
                    ) {
                        WriterAvatar(
                            avatarUrl = writer.avatarUrl,
                            displayName = writer.displayName,
                            size = avatarSize,
                            hasUnread = writer.unreadCount > 0,
                            unreadCount = 0
                        )
                    }
                }
            }
        }
        if (overflow > 0) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+$overflow",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun DiaryPhotoCarousel(
    mediaUrls: List<String>,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp
) {
    if (mediaUrls.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { mediaUrls.size })

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val model = rememberCoilImageModel(mediaUrls[page])
            AsyncImage(
                model = model,
                contentDescription = "Diary photo ${page + 1}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (mediaUrls.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(mediaUrls.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .size(if (active) 7.dp else 5.dp)
                            .clip(CircleShape)
                            .background(if (active) Color.White else Color.White.copy(alpha = 0.45f))
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun DiaryVideoPlayer(
    videoUrl: String,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp
) {
    val context = LocalContext.current
    var isMuted by remember { mutableStateOf(false) }
    var isPausedByUser by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFF0E0E11)),
        contentAlignment = Alignment.Center
    ) {
        if (isActive) {
            val exoPlayer = remember(videoUrl) {
                ExoPlayer.Builder(context).build().apply {
                    setMediaItem(MediaItem.fromUri(Uri.parse(videoUrl)))
                    repeatMode = Player.REPEAT_MODE_ONE
                    prepare()
                }
            }

            LaunchedEffect(isActive, isPausedByUser) {
                exoPlayer.playWhenReady = isActive && !isPausedByUser
            }

            LaunchedEffect(isMuted) {
                exoPlayer.volume = if (isMuted) 0f else 1f
            }

            DisposableEffect(exoPlayer) {
                onDispose {
                    exoPlayer.release()
                }
            }

            AndroidView(
                factory = { ctx ->
                    val view = LayoutInflater.from(ctx).inflate(R.layout.view_diary_player, null, false) as PlayerView
                    view.player = exoPlayer
                    view
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Video ready",
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(48.dp)
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = { isPausedByUser = !isPausedByUser },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            ) {
                Icon(
                    imageVector = if (isPausedByUser || !isActive) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = if (isPausedByUser) "Play video" else "Pause video",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = { isMuted = !isMuted },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted) "Unmute video" else "Mute video",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
