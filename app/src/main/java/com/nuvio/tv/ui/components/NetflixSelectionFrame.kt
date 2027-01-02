package com.nuvio.tv.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.contentTextDirection

internal const val NETFLIX_FRAME_CROSSFADE_IN_MS = 280
internal const val NETFLIX_FRAME_CROSSFADE_OUT_MS = 220
internal const val NETFLIX_META_CROSSFADE_MS = 240
private val NETFLIX_FRAME_BORDER_WIDTH = 2.5.dp

private val NETFLIX_FRAME_BOTTOM_GRADIENT = Brush.verticalGradient(
    colorStops = arrayOf(
        0.0f to Color.Transparent,
        0.50f to Color.Transparent,
        0.82f to Color.Black.copy(alpha = 0.58f),
        1.0f to Color.Black.copy(alpha = 0.88f)
    )
)

/**
 * Data rendered inside the stationary Netflix-style white selection frame.
 */
data class NetflixSelectionFrameContent(
    val key: String,
    val title: String,
    val imageUrl: String?,
    val logoUrl: String? = null,
    val showLogoOrTitleOverlay: Boolean = false,
    val isWatched: Boolean = false,
    val isPlaceholder: Boolean = false
)

/**
 * Data rendered underneath the row in the stable-height Netflix metadata slot.
 */
data class NetflixSelectionMetaInfo(
    val key: String,
    val title: String,
    val metadataLine: String,
    val description: String?
)

/**
 * Stationary white selection window for Netflix TV-style horizontal carousels.
 *
 * The white border sits on the outer Box at fixed coordinates and dimensions.
 * When the user presses LEFT or RIGHT, only the inner [AnimatedContent] transitions
 * (smooth crossfade + subtle scale settle), keeping the white frame completely still
 * with zero jump, resize, flicker, or recreation.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun NetflixFixedSelectionFrame(
    content: NetflixSelectionFrameContent,
    frameWidth: Dp,
    frameHeight: Dp,
    cornerRadius: Dp,
    modifier: Modifier = Modifier
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val bgColor = NuvioTheme.colors.BackgroundCard
    val backgroundPainter = remember(bgColor) { ColorPainter(bgColor) }
    val context = LocalContext.current
    val density = LocalDensity.current
    val requestWidthPx = remember(frameWidth, density) {
        with(density) { frameWidth.roundToPx() }.coerceAtLeast(1)
    }
    val requestHeightPx = remember(frameHeight, density) {
        with(density) { frameHeight.roundToPx() }.coerceAtLeast(1)
    }
    val logoMaxWidthPx = remember(requestWidthPx) { (requestWidthPx * 0.62f).toInt().coerceAtLeast(1) }
    val logoMaxHeightPx = remember(requestHeightPx) { (requestHeightPx * 0.36f).toInt().coerceAtLeast(1) }

    // Outer container owns the shadow, clip, and stationary white border.
    // It is intentionally OUTSIDE AnimatedContent so the border never animates away or moves.
    Box(
        modifier = modifier
            .size(width = frameWidth, height = frameHeight)
            .shadow(
                elevation = 16.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.72f),
                spotColor = Color.Black.copy(alpha = 0.85f)
            )
            .clip(shape)
            .background(bgColor)
    ) {
        AnimatedContent(
            targetState = content,
            contentKey = { it.key },
            transitionSpec = {
                (fadeIn(
                    animationSpec = tween(
                        durationMillis = NETFLIX_FRAME_CROSSFADE_IN_MS,
                        easing = FastOutSlowInEasing
                    )
                ) + scaleIn(
                    initialScale = 1.035f,
                    animationSpec = tween(
                        durationMillis = NETFLIX_FRAME_CROSSFADE_IN_MS,
                        easing = FastOutSlowInEasing
                    )
                )) togetherWith fadeOut(
                    animationSpec = tween(
                        durationMillis = NETFLIX_FRAME_CROSSFADE_OUT_MS,
                        easing = FastOutSlowInEasing
                    )
                )
            },
            label = "netflixFixedFrameArtwork",
            modifier = Modifier.fillMaxSize()
        ) { target ->
            val imageModel = remember(context, target.imageUrl, requestWidthPx, requestHeightPx) {
                target.imageUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    ImageRequest.Builder(context)
                        .data(url)
                        .crossfade(false)
                        .size(width = requestWidthPx, height = requestHeightPx)
                        .build()
                }
            }
            val logoModel = remember(context, target.logoUrl, logoMaxWidthPx, logoMaxHeightPx) {
                target.logoUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    ImageRequest.Builder(context)
                        .data(url)
                        .crossfade(false)
                        .size(width = logoMaxWidthPx, height = logoMaxHeightPx)
                        .build()
                }
            }
            var logoLoadFailed by remember(target.logoUrl) { mutableStateOf(false) }

            Box(modifier = Modifier.fillMaxSize()) {
                if (target.isPlaceholder || imageModel == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(bgColor)
                    )
                } else {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = target.title,
                        placeholder = backgroundPainter,
                        error = backgroundPainter,
                        fallback = backgroundPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (target.showLogoOrTitleOverlay && !target.isPlaceholder) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(NETFLIX_FRAME_BOTTOM_GRADIENT)
                    )
                    if (logoModel != null && !logoLoadFailed) {
                        AsyncImage(
                            model = logoModel,
                            contentDescription = target.title,
                            onError = { logoLoadFailed = true },
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth(0.62f)
                                .height(frameHeight * 0.36f)
                                .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                        )
                    } else if (target.title.isNotBlank()) {
                        Text(
                            text = target.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                textDirection = target.title.contentTextDirection()
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth(0.72f)
                                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                        )
                    }
                }

                if (target.isWatched) {
                    WatchedMarker(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 8.dp, top = 8.dp)
                    )
                }
            }
        }

        // Fixed crisp white outline rendered on top of the artwork so it is always unclipped,
        // sharp, and never displaced during transitions.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(2f)
                .border(
                    border = BorderStroke(NETFLIX_FRAME_BORDER_WIDTH, Color.White),
                    shape = shape
                )
        )
    }
}

/**
 * Fixed-height expanded metadata area positioned underneath the selected row item.
 * Prevents layout jumps while smoothly crossfading between titles.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun NetflixExpandedSelectionInfo(
    info: NetflixSelectionMetaInfo,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = info,
        contentKey = { it.key },
        transitionSpec = {
            fadeIn(
                animationSpec = tween(
                    durationMillis = NETFLIX_META_CROSSFADE_MS,
                    easing = FastOutSlowInEasing
                )
            ) togetherWith fadeOut(
                animationSpec = tween(
                    durationMillis = NETFLIX_META_CROSSFADE_MS - 60,
                    easing = FastOutSlowInEasing
                )
            )
        },
        label = "netflixExpandedInfoFade",
        modifier = modifier.height(74.dp)
    ) { target ->
        Column(
            modifier = Modifier.fillMaxWidth(0.64f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (target.title.isNotBlank()) {
                Text(
                    text = target.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textDirection = target.title.contentTextDirection()
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (target.metadataLine.isNotBlank()) {
                Text(
                    text = target.metadataLine,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            target.description?.takeIf { it.isNotBlank() }?.let { desc ->
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        textDirection = desc.contentTextDirection()
                    ),
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
