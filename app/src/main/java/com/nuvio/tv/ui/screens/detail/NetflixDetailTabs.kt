package com.nuvio.tv.ui.screens.detail

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.ui.graphics.graphicsLayer
import com.nuvio.tv.ui.theme.NuvioMotion
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.MetaCastMember
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.MetaTrailer
import com.nuvio.tv.domain.model.TraktCommentReview
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.domain.model.WatchProgress
import com.nuvio.tv.ui.util.localizedGenreLabel
import com.nuvio.tv.ui.util.rememberLongPressKeyTracker

private val NetflixRed = Color(0xFFE50914)

enum class NetflixDetailTab(val label: String) {
    EPISODES("Episodes"),
    DETAILS("Details"),
    MORE_LIKE_THIS("More Like This"),
    AUDIO_SUBTITLES("Audio & Subtitles"),
    PREVIEWS_EXTRAS("Previews & Extras")
}

private enum class DetailsSubTab(val label: String) {
    MORE_INFO("More Info"),
    CAST_CREDITS("Cast & Credits"),
    REVIEWS("Reviews")
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun NetflixBottomTabBar(
    tabs: List<NetflixDetailTab>,
    firstTabFocusRequester: FocusRequester,
    upFocusRequester: FocusRequester,
    onTabSelected: (NetflixDetailTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                )
            )
            .padding(start = 36.dp, end = 36.dp, top = 8.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = "Expand",
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(18.dp)
        )

        tabs.forEachIndexed { index, tab ->
            var isFocused by remember { mutableStateOf(false) }
            val scale by animateFloatAsState(
                targetValue = if (isFocused) 1.06f else 1f,
                animationSpec = NuvioMotion.focusSpring(),
                label = "detailBottomTabScale"
            )
            val bgColor by animateColorAsState(
                targetValue = if (isFocused) Color.White else Color.Transparent,
                animationSpec = NuvioMotion.quickTween(),
                label = "detailBottomTabBg"
            )
            val textColor by animateColorAsState(
                targetValue = if (isFocused) Color.Black else Color.White.copy(alpha = 0.82f),
                animationSpec = NuvioMotion.quickTween(),
                label = "detailBottomTabText"
            )
            Box(
                modifier = Modifier
                    .then(if (index == 0) Modifier.focusRequester(firstTabFocusRequester) else Modifier)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .focusProperties {
                        up = upFocusRequester
                    }
                    .onFocusChanged { state ->
                        isFocused = state.isFocused
                    }
                    .clip(RoundedCornerShape(50))
                    .background(bgColor)
                    .clickable { onTabSelected(tab) }
                    .focusable()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = textColor,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun NetflixExpandedTabView(
    meta: Meta,
    tabs: List<NetflixDetailTab>,
    selectedTab: NetflixDetailTab,
    onSelectTab: (NetflixDetailTab) -> Unit,
    onCollapseToHero: () -> Unit,
    // Episodes
    isSeries: Boolean,
    seasons: List<Int>,
    selectedSeason: Int,
    episodesForSeason: List<Video>,
    episodeProgressMap: Map<Pair<Int, Int>, WatchProgress>,
    watchedEpisodes: Set<Pair<Int, Int>>,
    episodeImdbRatings: Map<Pair<Int, Int>, Double>,
    onSeasonSelected: (Int) -> Unit,
    onSeasonLongPress: (Int) -> Unit,
    onEpisodeClick: (Video) -> Unit,
    onEpisodeLongPress: (Video) -> Unit,
    // Details & Cast & Comments
    castMembers: List<MetaCastMember>,
    tmdbRating: Float?,
    shouldShowCommentsSection: Boolean,
    comments: List<TraktCommentReview>,
    commentsCurrentPage: Int,
    commentsPageCount: Int,
    isCommentsLoading: Boolean,
    isCommentsLoadingMore: Boolean,
    commentsError: String?,
    commentsMode: CommentsMode,
    commentsEpisodeTarget: Video?,
    onCommentsModeSelected: (CommentsMode) -> Unit,
    onCommentsEpisodeSelected: (Video) -> Unit,
    onRetryComments: () -> Unit,
    onLoadMoreComments: () -> Unit,
    onCommentClick: (TraktCommentReview) -> Unit,
    onNavigateToCastDetail: (Int, String, Boolean) -> Unit,
    // More Like This & Collection
    moreLikeThis: List<MetaPreview>,
    collection: List<MetaPreview>,
    collectionName: String?,
    relatedWatchedStatus: Map<String, Boolean>,
    onNavigateToDetail: (String, String, String?) -> Unit,
    onPosterLongPress: (MetaPreview) -> Unit,
    // Audio & Subtitles -> jump to Sources
    onChooseSourcesClick: () -> Unit,
    // Previews & Extras
    onTrailerSelected: (MetaTrailer) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTabFocusRequester = remember { FocusRequester() }
    val collapseFocusRequester = remember { FocusRequester() }

    LaunchedEffect(selectedTab) {
        runCatching { activeTabFocusRequester.requestFocus() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.84f))
    ) {
        // Top Navigation Bar (Chevron + White Pill Active Tab)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 32.dp, end = 32.dp, top = 20.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            var collapseFocused by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .focusRequester(collapseFocusRequester)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (collapseFocused) Color.White else Color.White.copy(alpha = 0.12f))
                    .onFocusChanged { collapseFocused = it.isFocused }
                    .clickable { onCollapseToHero() }
                    .focusable(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "Back to Overview",
                    tint = if (collapseFocused) Color.Black else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            tabs.forEach { tab ->
                val isSelected = tab == selectedTab
                var isFocused by remember { mutableStateOf(false) }
                val tabScale by animateFloatAsState(
                    targetValue = if (isFocused || isSelected) 1.05f else 1f,
                    animationSpec = NuvioMotion.focusSpring(),
                    label = "detailTopTabScale"
                )
                val tabBg by animateColorAsState(
                    targetValue = when {
                        isSelected -> Color.White
                        isFocused -> Color.White.copy(alpha = 0.25f)
                        else -> Color.Transparent
                    },
                    animationSpec = NuvioMotion.quickTween(),
                    label = "detailTopTabBg"
                )
                val tabTextColor by animateColorAsState(
                    targetValue = if (isSelected) Color.Black else Color.White.copy(alpha = 0.85f),
                    animationSpec = NuvioMotion.quickTween(),
                    label = "detailTopTabText"
                )
                Box(
                    modifier = Modifier
                        .then(if (isSelected) Modifier.focusRequester(activeTabFocusRequester) else Modifier)
                        .graphicsLayer {
                            scaleX = tabScale
                            scaleY = tabScale
                        }
                        .focusProperties {
                            up = collapseFocusRequester
                        }
                        .onFocusChanged { state ->
                            isFocused = state.isFocused
                            if (state.isFocused && tab != selectedTab) {
                                onSelectTab(tab)
                            }
                        }
                        .clip(RoundedCornerShape(50))
                        .background(tabBg)
                        .border(
                            width = if (isFocused && !isSelected) 1.dp else 0.dp,
                            color = if (isFocused && !isSelected) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(50)
                        )
                        .clickable { onSelectTab(tab) }
                        .focusable()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected || isFocused) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = tabTextColor,
                        maxLines = 1
                    )
                }
            }
        }

        // Thin divider line like Netflix TV
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.14f))
        )

        // Tab Body with directional horizontal Netflix-style transition
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                val movingForward = tabs.indexOf(targetState) >= tabs.indexOf(initialState)
                val enter = fadeIn(tween(220, easing = NuvioMotion.tokens.easings.emphasized)) +
                    androidx.compose.animation.slideInHorizontally(
                        animationSpec = tween(240, easing = NuvioMotion.tokens.easings.emphasized),
                        initialOffsetX = { w -> if (movingForward) w / 16 else -w / 16 }
                    )
                val exit = fadeOut(tween(160, easing = NuvioMotion.tokens.easings.standard)) +
                    androidx.compose.animation.slideOutHorizontally(
                        animationSpec = tween(180, easing = NuvioMotion.tokens.easings.standard),
                        targetOffsetX = { w -> if (movingForward) -w / 18 else w / 18 }
                    )
                enter togetherWith exit
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            label = "netflix_tab_content"
        ) { tab ->
            when (tab) {
                NetflixDetailTab.EPISODES -> {
                    NetflixEpisodesTab(
                        meta = meta,
                        seasons = seasons,
                        selectedSeason = selectedSeason,
                        episodes = episodesForSeason,
                        episodeProgressMap = episodeProgressMap,
                        watchedEpisodes = watchedEpisodes,
                        episodeImdbRatings = episodeImdbRatings,
                        upFocusRequester = activeTabFocusRequester,
                        onSeasonSelected = onSeasonSelected,
                        onSeasonLongPress = onSeasonLongPress,
                        onEpisodeClick = onEpisodeClick,
                        onEpisodeLongPress = onEpisodeLongPress
                    )
                }
                NetflixDetailTab.DETAILS -> {
                    NetflixDetailsTab(
                        meta = meta,
                        isSeries = isSeries,
                        seasonsCount = seasons.size,
                        castMembers = castMembers,
                        tmdbRating = tmdbRating,
                        shouldShowCommentsSection = shouldShowCommentsSection,
                        comments = comments,
                        commentsCurrentPage = commentsCurrentPage,
                        commentsPageCount = commentsPageCount,
                        isCommentsLoading = isCommentsLoading,
                        isCommentsLoadingMore = isCommentsLoadingMore,
                        commentsError = commentsError,
                        commentsMode = commentsMode,
                        commentsEpisodeTarget = commentsEpisodeTarget,
                        upFocusRequester = activeTabFocusRequester,
                        onCommentsModeSelected = onCommentsModeSelected,
                        onCommentsEpisodeSelected = onCommentsEpisodeSelected,
                        onRetryComments = onRetryComments,
                        onLoadMoreComments = onLoadMoreComments,
                        onCommentClick = onCommentClick,
                        onNavigateToCastDetail = onNavigateToCastDetail
                    )
                }
                NetflixDetailTab.MORE_LIKE_THIS -> {
                    NetflixMoreLikeThisTab(
                        moreLikeThis = moreLikeThis,
                        collection = collection,
                        collectionName = collectionName,
                        relatedWatchedStatus = relatedWatchedStatus,
                        upFocusRequester = activeTabFocusRequester,
                        onNavigateToDetail = onNavigateToDetail,
                        onPosterLongPress = onPosterLongPress
                    )
                }
                NetflixDetailTab.AUDIO_SUBTITLES -> {
                    NetflixAudioSubtitlesTab(
                        meta = meta,
                        upFocusRequester = activeTabFocusRequester,
                        onChooseSourcesClick = onChooseSourcesClick
                    )
                }
                NetflixDetailTab.PREVIEWS_EXTRAS -> {
                    NetflixPreviewsExtrasTab(
                        meta = meta,
                        upFocusRequester = activeTabFocusRequester,
                        onTrailerSelected = onTrailerSelected
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NetflixEpisodesTab(
    meta: Meta,
    seasons: List<Int>,
    selectedSeason: Int,
    episodes: List<Video>,
    episodeProgressMap: Map<Pair<Int, Int>, WatchProgress>,
    watchedEpisodes: Set<Pair<Int, Int>>,
    episodeImdbRatings: Map<Pair<Int, Int>, Double>,
    upFocusRequester: FocusRequester,
    onSeasonSelected: (Int) -> Unit,
    onSeasonLongPress: (Int) -> Unit,
    onEpisodeClick: (Video) -> Unit,
    onEpisodeLongPress: (Video) -> Unit
) {
    var focusedEpisode by remember(episodes) { mutableStateOf(episodes.firstOrNull()) }
    val avgRuntime = remember(episodes) {
        val runtimes = episodes.mapNotNull { it.runtime }.filter { it > 0 }
        if (runtimes.isNotEmpty()) "${runtimes.average().toInt()}m Avg Ep" else null
    }
    val seasonTabsFocusRequester = remember { FocusRequester() }
    val episodesRowFocusRequester = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 18.dp)
    ) {
        // Title & summary
        Text(
            text = meta.name.uppercase(),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val summaryText = remember(seasons.size, meta.videos.size, avgRuntime) {
            buildList {
                if (seasons.isNotEmpty()) add("${seasons.size} ${if (seasons.size == 1) "Season" else "Seasons"}")
                if (meta.videos.isNotEmpty()) add("${meta.videos.size} Episodes")
                avgRuntime?.let { add(it) }
            }.joinToString("  •  ")
        }
        if (summaryText.isNotBlank()) {
            Text(
                text = summaryText,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Season Selector Pills
        if (seasons.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 14.dp)
            ) {
                items(seasons) { season ->
                    val isSelected = season == selectedSeason
                    var isFocused by remember { mutableStateOf(false) }
                    val longPressTracker = rememberLongPressKeyTracker()
                    var longPressTriggered by remember { mutableStateOf(false) }

                    val pillScale by animateFloatAsState(
                        targetValue = if (isFocused) 1.06f else 1f,
                        animationSpec = NuvioMotion.focusSpring(),
                        label = "seasonPillScale"
                    )
                    val pillBg by animateColorAsState(
                        targetValue = when {
                            isFocused -> Color.White
                            isSelected -> Color.White.copy(alpha = 0.24f)
                            else -> Color.Transparent
                        },
                        animationSpec = NuvioMotion.quickTween(),
                        label = "seasonPillBg"
                    )
                    val pillTextColor by animateColorAsState(
                        targetValue = when {
                            isFocused -> Color.Black
                            isSelected -> Color.White
                            else -> Color.White.copy(alpha = 0.72f)
                        },
                        animationSpec = NuvioMotion.quickTween(),
                        label = "seasonPillText"
                    )

                    Box(
                        modifier = Modifier
                            .then(if (isSelected) Modifier.focusRequester(seasonTabsFocusRequester) else Modifier)
                            .graphicsLayer {
                                scaleX = pillScale
                                scaleY = pillScale
                            }
                            .focusProperties {
                                up = upFocusRequester
                                down = episodesRowFocusRequester
                            }
                            .onFocusChanged { isFocused = it.isFocused }
                            .onPreviewKeyEvent { event ->
                                val native = event.nativeKeyEvent
                                if (native.action == AndroidKeyEvent.ACTION_DOWN && native.repeatCount == 0 &&
                                    (native.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER || native.keyCode == AndroidKeyEvent.KEYCODE_ENTER)
                                ) {
                                    longPressTriggered = false
                                }
                                if (longPressTracker.handle(native, {
                                        it == AndroidKeyEvent.KEYCODE_DPAD_CENTER || it == AndroidKeyEvent.KEYCODE_ENTER
                                    }) {
                                        longPressTriggered = true
                                        onSeasonLongPress(season)
                                    }
                                ) {
                                    return@onPreviewKeyEvent true
                                }
                                if (native.action == AndroidKeyEvent.ACTION_UP && longPressTriggered) {
                                    longPressTriggered = false
                                    return@onPreviewKeyEvent true
                                }
                                false
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .background(pillBg)
                            .clickable { onSeasonSelected(season) }
                            .focusable()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Column {
                            Text(
                                text = "Season $season",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected || isFocused) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = pillTextColor
                            )
                            if (isSelected && episodes.isNotEmpty()) {
                                Text(
                                    text = "${episodes.size} Episodes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isFocused) Color.Black.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.70f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Horizontal 16:9 Episodes Row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(episodesRowFocusRequester)
        ) {
            itemsIndexed(episodes, key = { _, ep -> ep.id }) { index, ep ->
                var isFocused by remember { mutableStateOf(false) }
                val s = ep.season ?: selectedSeason
                val e = ep.episode ?: (index + 1)
                val wp = episodeProgressMap[s to e]
                val isWatched = (s to e) in watchedEpisodes
                val progress = when {
                    wp != null && wp.duration > 0L && wp.position > 0L ->
                        (wp.position.toFloat() / wp.duration.toFloat()).coerceIn(0.03f, 1f)
                    wp != null && wp.progressPercentage > 0f ->
                        wp.progressPercentage.coerceIn(0.03f, 1f)
                    else -> null
                }
                val longPressTracker = rememberLongPressKeyTracker()
                var longPressTriggered by remember { mutableStateOf(false) }

                Card(
                    onClick = {
                        if (longPressTriggered) {
                            longPressTriggered = false
                        } else {
                            onEpisodeClick(ep)
                        }
                    },
                    modifier = Modifier
                        .width(204.dp)
                        .height(115.dp)
                        .focusProperties {
                            up = if (seasons.isNotEmpty()) seasonTabsFocusRequester else upFocusRequester
                        }
                        .onFocusChanged { state ->
                            isFocused = state.isFocused
                            if (state.isFocused) {
                                focusedEpisode = ep
                            }
                        }
                        .onPreviewKeyEvent { event ->
                            val native = event.nativeKeyEvent
                            if (native.action == AndroidKeyEvent.ACTION_DOWN && native.repeatCount == 0 &&
                                (native.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER || native.keyCode == AndroidKeyEvent.KEYCODE_ENTER)
                            ) {
                                longPressTriggered = false
                            }
                            if (native.action == AndroidKeyEvent.ACTION_DOWN && native.keyCode == AndroidKeyEvent.KEYCODE_MENU) {
                                longPressTriggered = true
                                if (native.repeatCount == 0) onEpisodeLongPress(ep)
                                return@onPreviewKeyEvent true
                            }
                            if (longPressTracker.handle(native, {
                                    it == AndroidKeyEvent.KEYCODE_DPAD_CENTER || it == AndroidKeyEvent.KEYCODE_ENTER
                                }) {
                                    longPressTriggered = true
                                    onEpisodeLongPress(ep)
                                }
                            ) {
                                return@onPreviewKeyEvent true
                            }
                            false
                        },
                    shape = CardDefaults.shape(RoundedCornerShape(6.dp)),
                    border = CardDefaults.border(
                        focusedBorder = Border(BorderStroke(2.5.dp, Color.White), shape = RoundedCornerShape(6.dp))
                    ),
                    colors = CardDefaults.colors(containerColor = Color(0xFF1F1F1F))
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val thumb = ep.thumbnail ?: meta.background ?: meta.poster
                        if (!thumb.isNullOrBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(thumb)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = ep.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Top-left episode number badge
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "S$s E$e",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }

                        // Top-right watched badge
                        if (isWatched) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(20.dp)
                                    .background(Color.Black.copy(alpha = 0.7f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Watched",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        // Bottom Netflix Red progress bar
                        if (progress != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(Color.White.copy(alpha = 0.25f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress)
                                        .height(3.dp)
                                        .background(NetflixRed)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Focused Episode Title & Overview underneath (exact Netflix TV style)
        focusedEpisode?.let { ep ->
            Spacer(modifier = Modifier.height(14.dp))
            val epNum = ep.episode ?: 1
            val epTitle = ep.title?.takeIf { it.isNotBlank() } ?: "Episode $epNum"
            val epRuntime = ep.runtime?.takeIf { it > 0 }?.let { "  •  ${it}m" } ?: ""
            val epRating = ep.season?.let { s ->
                ep.episode?.let { e -> episodeImdbRatings[s to e] }
            }?.let { "  •  ★ ${String.format("%.1f", it)}" } ?: ""

            Text(
                text = "Episode $epNum: $epTitle$epRuntime$epRating",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            ep.overview?.takeIf { it.isNotBlank() }?.let { overview ->
                Text(
                    text = overview,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .padding(top = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NetflixDetailsTab(
    meta: Meta,
    isSeries: Boolean,
    seasonsCount: Int,
    castMembers: List<MetaCastMember>,
    tmdbRating: Float?,
    shouldShowCommentsSection: Boolean,
    comments: List<TraktCommentReview>,
    commentsCurrentPage: Int,
    commentsPageCount: Int,
    isCommentsLoading: Boolean,
    isCommentsLoadingMore: Boolean,
    commentsError: String?,
    commentsMode: CommentsMode,
    commentsEpisodeTarget: Video?,
    upFocusRequester: FocusRequester,
    onCommentsModeSelected: (CommentsMode) -> Unit,
    onCommentsEpisodeSelected: (Video) -> Unit,
    onRetryComments: () -> Unit,
    onLoadMoreComments: () -> Unit,
    onCommentClick: (TraktCommentReview) -> Unit,
    onNavigateToCastDetail: (Int, String, Boolean) -> Unit
) {
    var subTab by remember { mutableStateOf(DetailsSubTab.MORE_INFO) }
    val subTabs = remember(shouldShowCommentsSection) {
        buildList {
            add(DetailsSubTab.MORE_INFO)
            add(DetailsSubTab.CAST_CREDITS)
            if (shouldShowCommentsSection) add(DetailsSubTab.REVIEWS)
        }
    }
    val subTabFocusRequester = remember { FocusRequester() }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 18.dp)
    ) {
        Text(
            text = meta.name.uppercase(),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 10.dp)
        )

        // Sub-pills: More Info | Cast & Credits | Reviews
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(bottom = 18.dp)
        ) {
            subTabs.forEachIndexed { idx, tab ->
                val isSelected = tab == subTab
                var isFocused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .then(if (idx == 0) Modifier.focusRequester(subTabFocusRequester) else Modifier)
                        .focusProperties { up = upFocusRequester }
                        .onFocusChanged { isFocused = it.isFocused }
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                isSelected -> Color.White.copy(alpha = 0.28f)
                                isFocused -> Color.White.copy(alpha = 0.16f)
                                else -> Color.White.copy(alpha = 0.08f)
                            }
                        )
                        .border(
                            width = if (isFocused) 1.5.dp else 0.dp,
                            color = if (isFocused) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { subTab = tab }
                        .focusable()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = Color.White
                    )
                }
            }
        }

        when (subTab) {
            DetailsSubTab.MORE_INFO -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.58f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val infoLine = remember(meta, isSeries, seasonsCount) {
                        buildList {
                            add(if (isSeries) "Show" else "Movie")
                            meta.genres.firstOrNull()?.let { add(localizedGenreLabel(context, it)) }
                            meta.releaseInfo?.takeIf { it.isNotBlank() }?.let { add(it) }
                            if (isSeries && seasonsCount > 0) add("$seasonsCount ${if (seasonsCount == 1) "Season" else "Seasons"}")
                            meta.runtime?.takeIf { it.isNotBlank() }?.let { add(it) }
                        }.joinToString("  •  ")
                    }
                    Text(
                        text = infoLine,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.85f)
                    )

                    meta.description?.takeIf { it.isNotBlank() }?.let { desc ->
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }

                    // Starring pill
                    val starring = remember(castMembers) {
                        castMembers.take(3).joinToString(", ") { it.name }
                    }
                    if (starring.isNotBlank()) {
                        DetailInfoPill("Starring $starring")
                    }

                    // Created by / Directed by pill
                    val creators = remember(meta.director, meta.writer) {
                        (meta.director.ifEmpty { meta.writer }).take(3).joinToString(", ")
                    }
                    if (creators.isNotBlank()) {
                        DetailInfoPill("${if (isSeries) "Created by" else "Directed by"} $creators")
                    }

                    // Age rating & genres row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        meta.ageRating?.takeIf { it.isNotBlank() }?.let { age ->
                            Box(
                                modifier = Modifier
                                    .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = age,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                        if (meta.genres.isNotEmpty()) {
                            Text(
                                text = meta.genres.joinToString(", ") { localizedGenreLabel(context, it) },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }

                    // Technical / Rating badges row (HD, HDR, IMDb, TMDB)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("HD", "HDR", "5.1").forEach { badge ->
                            Box(
                                modifier = Modifier
                                    .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                        meta.imdbRating?.let {
                            DetailInfoPill("IMDb ${String.format("%.1f", it)}")
                        }
                        tmdbRating?.let {
                            DetailInfoPill("TMDB ${(it * 10).toInt()}%")
                        }
                    }
                }
            }
            DetailsSubTab.CAST_CREDITS -> {
                if (castMembers.isNotEmpty()) {
                    val castListState = rememberLazyListState()
                    CastSection(
                        cast = castMembers,
                        listState = castListState,
                        onCastMemberClick = { member ->
                            member.tmdbId?.let { id ->
                                onNavigateToCastDetail(id, member.name, false)
                            }
                        },
                        upFocusRequester = subTabFocusRequester
                    )
                } else {
                    Text(
                        text = "No cast information available.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }
            DetailsSubTab.REVIEWS -> {
                val commentsListState = rememberLazyListState()
                CommentsSection(
                    comments = comments,
                    isLoading = isCommentsLoading,
                    isLoadingMore = isCommentsLoadingMore,
                    canLoadMore = commentsCurrentPage in 1 until commentsPageCount,
                    error = commentsError,
                    commentsMode = commentsMode,
                    canToggleEpisodeComments = isSeries && commentsEpisodeTarget != null,
                    selectedEpisode = commentsEpisodeTarget,
                    allEpisodes = meta.videos,
                    selectedSeason = commentsEpisodeTarget?.season,
                    availableSeasons = meta.videos.mapNotNull { it.season }.distinct().sorted(),
                    onCommentsModeSelected = onCommentsModeSelected,
                    onEpisodeSelected = onCommentsEpisodeSelected,
                    onRetry = onRetryComments,
                    onLoadMore = onLoadMoreComments,
                    onCommentClick = onCommentClick,
                    listState = commentsListState,
                    upFocusRequester = subTabFocusRequester
                )
            }
        }
    }
}

@Composable
private fun DetailInfoPill(text: String) {
    Box(
        modifier = Modifier
            .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NetflixMoreLikeThisTab(
    moreLikeThis: List<MetaPreview>,
    collection: List<MetaPreview>,
    collectionName: String?,
    relatedWatchedStatus: Map<String, Boolean>,
    upFocusRequester: FocusRequester,
    onNavigateToDetail: (String, String, String?) -> Unit,
    onPosterLongPress: (MetaPreview) -> Unit
) {
    val combined = remember(collection, moreLikeThis) {
        if (collection.isNotEmpty()) collection + moreLikeThis else moreLikeThis
    }
    var focusedItem by remember(combined) { mutableStateOf(combined.firstOrNull()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 18.dp)
    ) {
        val headerTitle = if (collection.isNotEmpty()) (collectionName ?: "Collection") else "You Might Also Like"
        Text(
            text = headerTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (combined.isEmpty()) {
            Text(
                text = "No similar titles available.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.65f)
            )
            return
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(combined, key = { "${it.type}_${it.id}" }) { item ->
                var isFocused by remember { mutableStateOf(false) }
                val cardWidth by animateDpAsState(
                    targetValue = if (isFocused) 268.dp else 136.dp,
                    animationSpec = tween(durationMillis = NuvioMotion.tokens.durations.fast, easing = NuvioMotion.tokens.easings.emphasized),
                    label = "mltCardWidth"
                )
                val cardScale by animateFloatAsState(
                    targetValue = if (isFocused) 1.03f else 1f,
                    animationSpec = NuvioMotion.focusSpring(),
                    label = "mltCardScale"
                )
                Card(
                    onClick = { onNavigateToDetail(item.id, item.apiType, null) },
                    modifier = Modifier
                        .width(cardWidth)
                        .height(195.dp)
                        .graphicsLayer {
                            scaleX = cardScale
                            scaleY = cardScale
                        }
                        .focusProperties { up = upFocusRequester }
                        .onFocusChanged { state ->
                            isFocused = state.isFocused
                            if (state.isFocused) focusedItem = item
                        },
                    shape = CardDefaults.shape(RoundedCornerShape(6.dp)),
                    border = CardDefaults.border(
                        focusedBorder = Border(BorderStroke(2.5.dp, Color.White), shape = RoundedCornerShape(6.dp))
                    ),
                    colors = CardDefaults.colors(containerColor = Color(0xFF1F1F1F))
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val imageUrl = if (isFocused) (item.background ?: item.poster) else (item.poster ?: item.background)
                        if (!imageUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(imageUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = item.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        // Bottom scrim + title overlay for Netflix Collection/More Like This cards
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                    )
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                maxLines = if (isFocused) 1 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (relatedWatchedStatus[item.id] == true) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(20.dp)
                                    .background(Color.Black.copy(alpha = 0.7f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Watched",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Focused item details underneath (exact Netflix TV style)
        focusedItem?.let { item ->
            Spacer(modifier = Modifier.height(14.dp))
            val metaLine = buildList {
                add(if (item.type == ContentType.SERIES || item.type == ContentType.TV) "Series" else "Movie")
                item.genres.firstOrNull()?.let { add(it) }
                item.releaseInfo?.takeIf { it.isNotBlank() }?.let { add(it) }
                item.imdbRating?.let { add("★ ${String.format("%.1f", it)}") }
            }.joinToString("  •  ")

            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (metaLine.isNotBlank()) {
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            item.description?.takeIf { it.isNotBlank() }?.let { desc ->
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .padding(top = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NetflixAudioSubtitlesTab(
    meta: Meta,
    upFocusRequester: FocusRequester,
    onChooseSourcesClick: () -> Unit
) {
    val audioTracks = remember(meta.language) {
        buildList {
            meta.language?.takeIf { it.isNotBlank() }?.let { add("$it [Original]") }
            add("English")
            add("English (5.1)")
            add("Hindi")
            add("Spanish")
        }.distinct()
    }
    val subtitleTracks = remember(meta.language) {
        listOf(
            "Off",
            "English (CC)",
            "English",
            "Spanish",
            "Arabic",
            "French",
            "German"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 48.dp, vertical = 22.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(64.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Audio",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                audioTracks.forEachIndexed { idx, track ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        if (idx == 0) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Spacer(modifier = Modifier.width(14.dp))
                        }
                        Text(
                            text = track,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = if (idx == 0) 1f else 0.78f)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Subtitles",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                subtitleTracks.forEachIndexed { idx, track ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        if (idx == 1) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Spacer(modifier = Modifier.width(14.dp))
                        }
                        Text(
                            text = track,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = if (idx == 1) 1f else 0.78f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onChooseSourcesClick,
            modifier = Modifier.focusProperties { up = upFocusRequester },
            colors = ButtonDefaults.colors(
                containerColor = Color.White,
                focusedContainerColor = Color.White,
                contentColor = Color.Black,
                focusedContentColor = Color.Black
            ),
            shape = ButtonDefaults.shape(RoundedCornerShape(50)),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Choose Source & Streams",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NetflixPreviewsExtrasTab(
    meta: Meta,
    upFocusRequester: FocusRequester,
    onTrailerSelected: (MetaTrailer) -> Unit
) {
    val trailers = remember(meta.trailers) {
        meta.trailers.filter { !it.ytId.isNullOrBlank() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 22.dp)
    ) {
        if (trailers.isEmpty()) {
            Text(
                text = "No trailers or extras available.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.65f)
            )
            return
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(trailers, key = { it.ytId ?: it.name ?: it.hashCode().toString() }) { trailer ->
                var isCardFocused by remember { mutableStateOf(false) }
                Column(modifier = Modifier.width(308.dp)) {
                    Card(
                        onClick = { onTrailerSelected(trailer) },
                        modifier = Modifier
                            .width(308.dp)
                            .height(173.dp)
                            .onFocusChanged { isCardFocused = it.isFocused }
                            .focusProperties { up = upFocusRequester },
                        shape = CardDefaults.shape(RoundedCornerShape(10.dp)),
                        border = CardDefaults.border(
                            focusedBorder = Border(BorderStroke(2.5.dp, Color.White), shape = RoundedCornerShape(10.dp))
                        ),
                        colors = CardDefaults.colors(containerColor = Color(0xFF1F1F1F))
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            val thumbUrl = trailer.ytId?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }
                                ?: meta.background
                            if (!thumbUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(thumbUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = trailer.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp)
                                    .size(30.dp)
                                    .background(
                                        if (isCardFocused) Color.White else Color.Black.copy(alpha = 0.72f),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Play Trailer",
                                    tint = if (isCardFocused) Color.Black else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = trailer.name?.takeIf { it.isNotBlank() } ?: "Trailer",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isCardFocused) Color.White else Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    trailer.type?.takeIf { it.isNotBlank() }?.let { type ->
                        Text(
                            text = type,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCardFocused) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.55f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
