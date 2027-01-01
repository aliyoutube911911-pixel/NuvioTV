package com.nuvio.tv.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import com.nuvio.tv.ui.theme.NuvioMotion
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.DrawerItem
import com.nuvio.tv.ui.navigation.Screen

private val NetflixRed = Color(0xFFE50914)
private val PillSelectedBg = Color(0xFFE8E8E8)
private val PillFocusedBg = Color.White
private val PillSelectedText = Color(0xFF111111)
private val PillUnselectedText = Color(0xFFE0E0E0)

@Composable
fun NetflixTopNavigationBar(
    drawerItems: List<DrawerItem>,
    selectedRoute: String?,
    activeProfileName: String,
    activeProfileColorHex: String,
    activeProfileAvatarImageUrl: String?,
    showProfileSelector: Boolean,
    itemFocusRequesters: Map<String, FocusRequester>,
    onProfileClick: () -> Unit,
    onNavigate: (String) -> Unit,
    onMoveDownToContent: () -> Boolean,
    modifier: Modifier = Modifier
) {
    val searchItem = remember(drawerItems) {
        drawerItems.firstOrNull { it.route == Screen.Search.route }
    }
    val navTabs = remember(drawerItems) {
        drawerItems.filter { it.route != Screen.Search.route }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.85f),
                        Color.Black.copy(alpha = 0.45f),
                        Color.Transparent
                    )
                )
            )
            .padding(horizontal = 44.dp, vertical = 14.dp)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                    onMoveDownToContent()
                } else {
                    false
                }
            }
    ) {
        // Left: User profile avatar + tiny dropdown indicator
        TopNavProfileAvatar(
            name = activeProfileName,
            colorHex = activeProfileColorHex,
            avatarImageUrl = activeProfileAvatarImageUrl,
            enabled = showProfileSelector,
            onClick = onProfileClick,
            modifier = Modifier.align(Alignment.CenterStart)
        )

        // Center: Search icon + Netflix-style pill tabs
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (searchItem != null) {
                TopNavSearchButton(
                    isSelected = selectedRoute == searchItem.route,
                    label = searchItem.label,
                    focusRequester = itemFocusRequesters[searchItem.route],
                    onClick = { onNavigate(searchItem.route) }
                )
            }

            navTabs.forEach { item ->
                TopNavPillTab(
                    label = item.label,
                    isSelected = selectedRoute == item.route,
                    focusRequester = itemFocusRequesters[item.route],
                    onClick = { onNavigate(item.route) }
                )
            }
        }

        // Right: Red N emblem (Netflix-style)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "N",
                color = NetflixRed,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-1).sp
            )
        }
    }
}

@Composable
private fun TopNavProfileAvatar(
    name: String,
    colorHex: String,
    avatarImageUrl: String?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1f,
        animationSpec = NuvioMotion.focusSpring(),
        label = "profileAvatarScale"
    )
    val avatarBg = remember(colorHex) {
        runCatching { Color(android.graphics.Color.parseColor(colorHex)) }
            .getOrDefault(Color(0xFF1E88E5))
    }
    val initial = remember(name) {
        name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "N"
    }
    val context = LocalContext.current

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(8.dp))
            .then(
                if (enabled) {
                    Modifier
                        .onFocusChanged { isFocused = it.isFocused }
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .then(
                if (isFocused) {
                    Modifier.border(2.dp, Color.White, RoundedCornerShape(8.dp))
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(avatarBg),
            contentAlignment = Alignment.Center
        ) {
            if (!avatarImageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(avatarImageUrl)
                        .size(128, 128)
                        .crossfade(true)
                        .build(),
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = initial,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.width(2.dp))
        Icon(
            imageVector = Icons.Default.ArrowDropDown,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun TopNavSearchButton(
    isSelected: Boolean,
    label: String,
    focusRequester: FocusRequester?,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1f,
        animationSpec = NuvioMotion.focusSpring(),
        label = "searchTabScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> PillFocusedBg
            isSelected -> PillSelectedBg
            else -> Color.Transparent
        },
        animationSpec = NuvioMotion.quickTween(),
        label = "searchTabBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isFocused || isSelected) PillSelectedText else PillUnselectedText,
        animationSpec = NuvioMotion.quickTween(),
        label = "searchTabIcon"
    )

    Box(
        modifier = Modifier
            .size(36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bgColor)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .semantics {
                contentDescription = label
                role = Role.Tab
                selected = isSelected
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun TopNavPillTab(
    label: String,
    isSelected: Boolean,
    focusRequester: FocusRequester?,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1f,
        animationSpec = NuvioMotion.focusSpring(),
        label = "pillTabScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> PillFocusedBg
            isSelected -> PillSelectedBg
            else -> Color.Transparent
        },
        animationSpec = NuvioMotion.quickTween(),
        label = "pillTabBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (isFocused || isSelected) PillSelectedText else PillUnselectedText,
        animationSpec = NuvioMotion.quickTween(),
        label = "pillTabText"
    )

    Box(
        modifier = Modifier
            .height(34.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .semantics {
                contentDescription = label
                role = Role.Tab
                selected = isSelected
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = if (isSelected || isFocused) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
