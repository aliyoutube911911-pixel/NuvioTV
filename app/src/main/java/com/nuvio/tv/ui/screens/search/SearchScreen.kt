package com.nuvio.tv.ui.screens.search

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.LocalContentFocusRequester
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.components.WatchedMarker
import com.nuvio.tv.ui.theme.NuvioMotion
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.flow.distinctUntilChanged

private val KeyboardRows = listOf(
    listOf("a", "b", "c", "d", "e", "f"),
    listOf("g", "h", "i", "j", "k", "l"),
    listOf("m", "n", "o", "p", "q", "r"),
    listOf("s", "t", "u", "v", "w", "x"),
    listOf("y", "z", "1", "2", "3", "4"),
    listOf("5", "6", "7", "8", "9", "0")
)

private val DefaultNetflixGenres = listOf(
    "Action",
    "Comedies",
    "Drama",
    "Horror",
    "Sci-Fi",
    "Kids & Family",
    "Documentaries",
    "Anime"
)

private val NetflixRed = Color(0xFFE50914)
private val NetflixSurface = Color(0xFF141414)
private val NetflixKeyBg = Color(0xFF1F1F1F)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel = hiltViewModel(),
    onNavigateToDetail: (String, String, String) -> Unit,
    onNavigateToSeeAll: (catalogId: String, addonId: String, type: String) -> Unit = { _, _, _ -> },
    onOpenDiscover: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val watchedMovieIds by viewModel.watchedMovieIds.collectAsState()
    val watchedSeriesIds by viewModel.watchedSeriesIds.collectAsState()
    val context = LocalContext.current
    val contentFocusRequester = LocalContentFocusRequester.current

    val strVoiceNoSpeech = stringResource(R.string.search_voice_no_speech)
    val strVoiceMicPermission = stringResource(R.string.search_voice_mic_permission)
    val strVoiceFailed = stringResource(R.string.search_voice_failed)
    val strVoiceUnavailable = stringResource(R.string.search_voice_unavailable)

    var isVoiceListening by remember { mutableStateOf(false) }
    val onVoiceQueryResultState = rememberUpdatedState<(String) -> Unit> { recognized ->
        if (recognized.isNotBlank()) {
            viewModel.onEvent(SearchEvent.QueryChanged(recognized))
            viewModel.onEvent(SearchEvent.SubmitSearch)
        } else {
            Toast.makeText(context, strVoiceNoSpeech, Toast.LENGTH_SHORT).show()
        }
    }

    val isVoiceSearchAvailable = remember(context) { SpeechRecognizer.isRecognitionAvailable(context) }
    val speechRecognizer = remember(context, isVoiceSearchAvailable) {
        if (isVoiceSearchAvailable) {
            runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        } else {
            null
        }
    }
    val buildRecognizeIntent: () -> Intent = {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
    }
    var recordAudioPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val requestAudioPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        recordAudioPermissionGranted = granted
        if (granted) {
            isVoiceListening = true
            runCatching {
                speechRecognizer?.cancel()
                speechRecognizer?.startListening(buildRecognizeIntent())
            }.onFailure {
                isVoiceListening = false
                Toast.makeText(context, strVoiceUnavailable, Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, strVoiceMicPermission, Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(speechRecognizer) {
        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isVoiceListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isVoiceListening = false }
            override fun onError(error: Int) {
                isVoiceListening = false
                if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    Toast.makeText(context, strVoiceNoSpeech, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, strVoiceFailed, Toast.LENGTH_SHORT).show()
                }
            }
            override fun onResults(results: Bundle?) {
                isVoiceListening = false
                val recognized = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                onVoiceQueryResultState.value(recognized)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
        speechRecognizer?.setRecognitionListener(listener)
        onDispose {
            runCatching {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            }
        }
    }

    // Request focus on the first key when SearchScreen opens
    val firstKeyFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        repeat(2) { withFrameNanos { } }
        runCatching { firstKeyFocusRequester.requestFocus() }
    }

    BackHandler(enabled = uiState.query.isNotEmpty()) {
        viewModel.onEvent(SearchEvent.QueryChanged(""))
    }

    val isQuerySearchActive = uiState.query.trim().length >= MIN_SEARCH_QUERY_LENGTH
    val searchResultItems by remember(uiState.catalogRows) {
        derivedStateOf {
            uiState.catalogRows
                .asSequence()
                .flatMap { row -> row.items.asSequence().map { it to row.addonBaseUrl } }
                .distinctBy { it.first.id }
                .toList()
        }
    }
    val recommendationItems by remember(uiState.discoverResults) {
        derivedStateOf {
            uiState.discoverResults.map { it to "" }
        }
    }
    val displayedItems = if (isQuerySearchActive) searchResultItems else recommendationItems

    val availableGenres = remember(uiState.discoverCatalogs, uiState.selectedDiscoverCatalogKey) {
        val catalogGenres = uiState.discoverCatalogs
            .firstOrNull { it.key == uiState.selectedDiscoverCatalogKey }
            ?.genres
            ?.filter { it.isNotBlank() }
            .orEmpty()
        if (catalogGenres.isNotEmpty()) catalogGenres else DefaultNetflixGenres
    }

    val gridState = rememberLazyGridState()
    LaunchedEffect(gridState, isQuerySearchActive, uiState.discoverHasMore, uiState.discoverLoadingMore) {
        if (isQuerySearchActive) return@LaunchedEffect
        snapshotFlow {
            val layoutInfo = gridState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 8
        }
            .distinctUntilChanged()
            .collect { nearEnd ->
                if (nearEnd && uiState.discoverHasMore && !uiState.discoverLoadingMore) {
                    viewModel.onEvent(SearchEvent.LoadNextDiscoverResults)
                }
            }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 36.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        // LEFT PANE: Query bar + Compact 6-column Netflix keyboard + Genre categories
        Column(
            modifier = Modifier
                .width(260.dp)
                .fillMaxHeight()
                .focusGroup()
        ) {
            // Search Query Display Box
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(NetflixSurface)
                    .border(
                        width = if (uiState.query.isNotEmpty() || isVoiceListening) 1.5.dp else 1.dp,
                        color = when {
                            isVoiceListening -> NetflixRed
                            uiState.query.isNotEmpty() -> NetflixRed.copy(alpha = 0.85f)
                            else -> Color.White.copy(alpha = 0.18f)
                        },
                        shape = RoundedCornerShape(4.dp)
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = if (uiState.query.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = uiState.query.ifEmpty { stringResource(R.string.search_placeholder) },
                    color = if (uiState.query.isEmpty()) Color.White.copy(alpha = 0.45f) else Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (uiState.query.isNotEmpty()) {
                    NetflixKeyboardIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        onClick = { viewModel.onEvent(SearchEvent.QueryChanged("")) }
                    )
                } else if (isVoiceSearchAvailable) {
                    NetflixKeyboardIconButton(
                        icon = Icons.Default.Mic,
                        contentDescription = stringResource(R.string.cd_voice_search),
                        tint = if (isVoiceListening) NetflixRed else Color.White.copy(alpha = 0.85f),
                        onClick = {
                            if (recordAudioPermissionGranted) {
                                isVoiceListening = true
                                runCatching {
                                    speechRecognizer?.cancel()
                                    speechRecognizer?.startListening(buildRecognizeIntent())
                                }.onFailure {
                                    isVoiceListening = false
                                    Toast.makeText(context, strVoiceUnavailable, Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                requestAudioPermission.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Space & Backspace Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NetflixKeyboardWideKey(
                    icon = Icons.Default.SpaceBar,
                    contentDescription = "Space",
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(contentFocusRequester)
                        .focusRequester(firstKeyFocusRequester),
                    onClick = {
                        if (uiState.query.isNotEmpty() && !uiState.query.endsWith(" ")) {
                            viewModel.onEvent(SearchEvent.QueryChanged(uiState.query + " "))
                        }
                    }
                )
                NetflixKeyboardWideKey(
                    icon = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Backspace",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (uiState.query.isNotEmpty()) {
                            viewModel.onEvent(SearchEvent.QueryChanged(uiState.query.dropLast(1)))
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 6x6 Character Grid
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                KeyboardRows.forEach { rowChars ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        rowChars.forEach { char ->
                            NetflixKeyboardCharKey(
                                label = char,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    viewModel.onEvent(SearchEvent.QueryChanged(uiState.query + char))
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Genre / Category List (below keyboard, matching Netflix screenshot)
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                item(key = "genre_all") {
                    NetflixGenreRow(
                        label = "All Recommendations",
                        isSelected = uiState.selectedDiscoverGenre == null && !isQuerySearchActive,
                        onClick = {
                            viewModel.onEvent(SearchEvent.QueryChanged(""))
                            viewModel.onEvent(SearchEvent.SelectDiscoverGenre(null))
                        }
                    )
                }
                items(availableGenres, key = { it }) { genre ->
                    NetflixGenreRow(
                        label = genre,
                        isSelected = uiState.selectedDiscoverGenre.equals(genre, ignoreCase = true) && !isQuerySearchActive,
                        onClick = {
                            viewModel.onEvent(SearchEvent.QueryChanged(""))
                            viewModel.onEvent(SearchEvent.SelectDiscoverGenre(genre))
                        }
                    )
                }
            }
        }

        // RIGHT PANE: Header + 4-column poster grid
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            val headerTitle = when {
                isQuerySearchActive -> "Results for \"${uiState.query.trim()}\""
                !uiState.selectedDiscoverGenre.isNullOrBlank() -> uiState.selectedDiscoverGenre!!
                else -> "Your Search Recommendations"
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(20.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(NetflixRed)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = headerTitle,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val isLoading = if (isQuerySearchActive) {
                uiState.isSearching && displayedItems.isEmpty()
            } else {
                uiState.discoverLoading && displayedItems.isEmpty()
            }

            when {
                isLoading -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        userScrollEnabled = false,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(8) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF232323))
                            )
                        }
                    }
                }
                displayedItems.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isQuerySearchActive) {
                                "No results found"
                            } else {
                                "No recommendations available"
                            },
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(4),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(
                            items = displayedItems,
                            key = { index, (item, _) -> "${item.id}_$index" }
                        ) { _, (item, addonBaseUrl) ->
                            val isWatched = item.id in watchedMovieIds || item.id in watchedSeriesIds
                            NetflixSearchPosterCard(
                                item = item,
                                isWatched = isWatched,
                                onClick = {
                                    onNavigateToDetail(item.id, item.apiType, addonBaseUrl)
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
private fun NetflixKeyboardWideKey(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1.0f,
        animationSpec = NuvioMotion.focusSpring(),
        label = "wideKeyScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else NetflixKeyBg,
        animationSpec = NuvioMotion.quickTween(),
        label = "wideKeyBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isFocused) Color.Black else Color.White,
        animationSpec = NuvioMotion.quickTween(),
        label = "wideKeyTint"
    )
    Box(
        modifier = modifier
            .height(36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .then(
                if (isFocused) {
                    Modifier.border(2.dp, Color.White, RoundedCornerShape(6.dp))
                } else {
                    Modifier
                }
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun NetflixKeyboardCharKey(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1.0f,
        animationSpec = NuvioMotion.focusSpring(),
        label = "charKeyScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else NetflixKeyBg,
        animationSpec = NuvioMotion.quickTween(),
        label = "charKeyBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (isFocused) Color.Black else Color.White,
        animationSpec = NuvioMotion.quickTween(),
        label = "charKeyTint"
    )
    Box(
        modifier = modifier
            .height(36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .then(
                if (isFocused) {
                    Modifier.border(2.dp, Color.White, RoundedCornerShape(6.dp))
                } else {
                    Modifier
                }
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun NetflixKeyboardIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color = Color.White.copy(alpha = 0.8f),
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1.0f,
        animationSpec = NuvioMotion.focusSpring(),
        label = "iconBtnScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.Transparent,
        animationSpec = NuvioMotion.quickTween(),
        label = "iconBtnBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isFocused) Color.Black else tint,
        animationSpec = NuvioMotion.quickTween(),
        label = "iconBtnTint"
    )
    Box(
        modifier = Modifier
            .size(28.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun NetflixGenreRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1.0f,
        animationSpec = NuvioMotion.focusSpring(),
        label = "genreRowScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isSelected -> Color.White.copy(alpha = 0.28f)
            else -> Color.Transparent
        },
        animationSpec = NuvioMotion.quickTween(),
        label = "genreRowBg"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.Black
            isSelected -> Color.White
            else -> Color.White.copy(alpha = 0.78f)
        },
        animationSpec = NuvioMotion.quickTween(),
        label = "genreRowText"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NetflixSearchPosterCard(
    item: MetaPreview,
    isWatched: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1.0f,
        animationSpec = NuvioMotion.focusSpring(),
        label = "searchCardScale"
    )
    val imageUrl = item.poster ?: item.background

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(6.dp))
            .background(NetflixSurface)
            .then(
                if (isFocused) {
                    Modifier.border(2.5.dp, Color.White, RoundedCornerShape(6.dp))
                } else {
                    Modifier
                }
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
    ) {
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = remember(context, imageUrl) {
                    ImageRequest.Builder(context)
                        .data(imageUrl)
                        .size(300, 450)
                        .crossfade(true)
                        .build()
                },
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isWatched) {
            WatchedMarker(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            )
        }

        if (isFocused || imageUrl.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.90f))
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Text(
                    text = item.name,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
