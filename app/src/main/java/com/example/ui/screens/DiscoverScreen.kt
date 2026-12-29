package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.model.OrbitConstants
import com.example.model.Post
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.countryCodeToFlag
import com.example.ui.OrbitViewModel
import com.example.ui.components.OrbitAvatar
import com.example.ui.components.OrbitEmptyState
import com.example.ui.components.OrbitErrorCard
import com.example.ui.components.OrbitMediaDisplay
import com.example.ui.components.RegionChipRow
import com.example.ui.theme.SoraFontFamily

@Composable
fun DiscoverScreen(
    viewModel: OrbitViewModel,
    onOpenChat: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val selectedRegion by viewModel.selectedRegion.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = People, 1 = Moments
    val regionsWithAll = remember { listOf("All") + OrbitConstants.REGIONS }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Text(
            text = stringResource(R.string.discover_title),
            fontFamily = SoraFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Editorial Worldwide Banner
            item(key = "banner") {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_globe_discovery)
                } else null
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(148.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_globe_discovery,
                        contentDescription = stringResource(R.string.cd_discover_banner),
                        placeholder = previewPainter,
                        error = previewPainter,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF0E0D1A).copy(alpha = 0.85f),
                                        Color(0xFF0E0D1A).copy(alpha = 0.28f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(20.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.discover_banner_title),
                            fontFamily = SoraFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.discover_banner_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Search Bar
            item(key = "search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = { Text(stringResource(R.string.discover_search_hint)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.feed_close_cd))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(100.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("discover_search_input")
                )
            }

            // Region Chips
            item(key = "regions") {
                RegionChipRow(
                    selectedRegion = selectedRegion,
                    regions = regionsWithAll,
                    onSelect = { viewModel.setRegionFilter(it) }
                )
            }

            // People / Moments Segmented Switch
            item(key = "tabs") {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    val options = listOf(
                        stringResource(R.string.discover_tab_people),
                        stringResource(R.string.discover_tab_moments)
                    )
                    options.forEachIndexed { index, label ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            modifier = Modifier.testTag("discover_tab_$index")
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                when (val state = profilesState) {
                    is UiState.Loading -> item(key = "p_loading") {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    is UiState.Error -> item(key = "p_error") { OrbitErrorCard(state.message) }
                    is UiState.Success -> {
                        val query = searchQuery.trim().lowercase()
                        val filtered = state.data.filter { profile ->
                            profile.userId != viewModel.currentUserId &&
                                (selectedRegion == "All" || profile.region == selectedRegion) &&
                                (query.isEmpty() ||
                                    profile.displayName.lowercase().contains(query) ||
                                    profile.handle.lowercase().contains(query) ||
                                    profile.city.lowercase().contains(query) ||
                                    profile.countryCode.lowercase().contains(query))
                        }
                        if (filtered.isEmpty()) {
                            item(key = "p_empty") {
                                OrbitEmptyState(
                                    title = stringResource(R.string.discover_tab_people),
                                    subtitle = stringResource(R.string.discover_empty_people)
                                )
                            }
                        } else {
                            items(filtered, key = { it.userId }) { profile ->
                                val isFollowing = profile.userId in followingIds
                                GlobalFriendCard(
                                    profile = profile,
                                    following = isFollowing,
                                    onToggleFollow = { viewModel.toggleFollow(profile.userId) },
                                    onMessage = { viewModel.openChatWith(profile, onOpenChat) },
                                    onOpen = { onOpenProfile(profile.userId) }
                                )
                            }
                        }
                    }
                }
            } else {
                when (val state = postsState) {
                    is UiState.Loading -> item(key = "m_loading") {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    is UiState.Error -> item(key = "m_error") { OrbitErrorCard(state.message) }
                    is UiState.Success -> {
                        val query = searchQuery.trim().lowercase()
                        val filtered = state.data.filter { post ->
                            (selectedRegion == "All" || post.region == selectedRegion) &&
                                (query.isEmpty() ||
                                    post.caption.lowercase().contains(query) ||
                                    post.authorCity.lowercase().contains(query) ||
                                    post.authorName.lowercase().contains(query))
                        }
                        if (filtered.isEmpty()) {
                            item(key = "m_empty") {
                                OrbitEmptyState(
                                    title = stringResource(R.string.discover_tab_moments),
                                    subtitle = stringResource(R.string.discover_empty_moments)
                                )
                            }
                        } else {
                            val rows = filtered.chunked(3)
                            items(rows.indices.toList(), key = { "row_$it" }) { rowIdx ->
                                ExploreMomentRow(
                                    posts = rows[rowIdx],
                                    onPostClick = { onOpenProfile(it.authorId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalFriendCard(
    profile: UserProfile,
    following: Boolean,
    onToggleFollow: () -> Unit,
    onMessage: () -> Unit,
    onOpen: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen)
            .testTag("friend_card_${profile.userId}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OrbitAvatar(
                    photoData = profile.photoData,
                    displayName = profile.displayName,
                    size = 52.dp,
                    showOnlineDot = profile.online
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${profile.handle} · ${countryCodeToFlag(profile.countryCode)} ${profile.city.ifBlank { profile.region }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (profile.bio.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (following) {
                    OutlinedButton(
                        onClick = onToggleFollow,
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("unfollow_btn_${profile.userId}")
                    ) {
                        Text(stringResource(R.string.discover_following))
                    }
                } else {
                    Button(
                        onClick = onToggleFollow,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("follow_btn_${profile.userId}")
                    ) {
                        Text(stringResource(R.string.discover_follow))
                    }
                }
                OutlinedButton(
                    onClick = onMessage,
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("message_btn_${profile.userId}")
                ) {
                    Text(stringResource(R.string.discover_message))
                }
            }
        }
    }
}

@Composable
private fun ExploreMomentRow(
    posts: List<Post>,
    onPostClick: (Post) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        posts.forEach { post ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPostClick(post) }
            ) {
                OrbitMediaDisplay(
                    imageData = post.imageData,
                    gradientKey = post.gradientKey,
                    headlineText = post.caption.take(40),
                    contentDescription = stringResource(R.string.cd_post_image),
                    aspectRatio = 1f
                )
            }
        }
        repeat(3 - posts.size) {
            Spacer(Modifier.weight(1f))
        }
    }
}
