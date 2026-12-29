package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.compressUriToDataUri
import com.example.model.OrbitConstants
import com.example.model.Post
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.countryCodeToFlag
import com.example.model.isValidNicknameFormat
import com.example.model.sanitizeNickname
import com.example.ui.OrbitViewModel
import com.example.ui.components.InviteFriendDialog
import com.example.ui.components.OrbitAvatar
import com.example.ui.components.OrbitEmptyState
import com.example.ui.components.OrbitMediaDisplay
import com.example.ui.components.RegionChipRow
import com.example.ui.theme.SoraFontFamily
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    targetUserId: String,
    viewModel: OrbitViewModel,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {},
    onOpenChat: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val myProfile by viewModel.myProfile.collectAsStateWithLifecycle()
    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val isOwnProfile = targetUserId == viewModel.currentUserId
    val profile: UserProfile? = remember(isOwnProfile, myProfile, profilesState, targetUserId) {
        if (isOwnProfile) myProfile
        else (profilesState as? UiState.Success)?.data?.firstOrNull { it.userId == targetUserId }
    }
    val userPosts: List<Post> = remember(postsState, targetUserId) {
        (postsState as? UiState.Success)?.data?.filter { it.authorId == targetUserId } ?: emptyList()
    }
    val isFollowing = targetUserId in followingIds

    var showEditDialog by remember { mutableStateOf(false) }
    var showInviteDialog by remember { mutableStateOf(false) }
    var selectedPostPreview by remember { mutableStateOf<Post?>(null) }

    val previewBannerPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_profile_banner)
    } else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item(key = "header") {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Dusk Horizon Banner
                AsyncImage(
                    model = R.drawable.img_profile_banner,
                    contentDescription = stringResource(R.string.cd_profile_banner),
                    placeholder = previewBannerPainter,
                    error = previewBannerPainter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp),
                    contentScale = ContentScale.Crop
                )

                // Top bar buttons over banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.35f))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.chat_back_cd),
                                tint = Color.White
                            )
                        }
                    } else {
                        Spacer(Modifier.size(48.dp))
                    }

                    if (isOwnProfile) {
                        IconButton(
                            onClick = { viewModel.switchNickname() },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.35f))
                                .testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = stringResource(R.string.profile_sign_out),
                                tint = Color.White
                            )
                        }
                    }
                }

                // Overlapping Avatar
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background)
                        .padding(4.dp)
                ) {
                    OrbitAvatar(
                        photoData = profile?.photoData ?: "",
                        displayName = profile?.displayName ?: "Chatbot",
                        size = 86.dp,
                        showStoryRing = true
                    )
                }
            }

            Spacer(Modifier.height(52.dp))

            // Profile Identity Block
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = profile?.displayName ?: "Traveler",
                    fontFamily = SoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                val flag = countryCodeToFlag(profile?.countryCode ?: "")
                val cityLine = listOfNotNull(
                    profile?.handle?.takeIf { it.isNotBlank() }?.let { "@$it" },
                    "$flag ${profile?.city?.takeIf { it.isNotBlank() } ?: profile?.region.orEmpty()}"
                ).joinToString(" · ")
                Text(
                    text = cityLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (!profile?.statusNote.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "“${profile?.statusNote}”",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                if (!profile?.bio.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = profile?.bio.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Stats Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn(label = stringResource(R.string.profile_posts), value = userPosts.size.toLong())
                    StatColumn(label = stringResource(R.string.profile_followers), value = profile?.followersCount ?: 0L)
                    StatColumn(label = stringResource(R.string.profile_following), value = profile?.followingCount ?: 0L)
                }

                Spacer(Modifier.height(16.dp))

                // Action Buttons
                if (isOwnProfile) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showEditDialog = true },
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.profile_edit))
                        }
                        OutlinedButton(
                            onClick = { viewModel.switchNickname() },
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier.weight(0.75f)
                        ) {
                            Text(stringResource(R.string.profile_sign_out))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showInviteDialog = true },
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_invite_button")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.invite_friend_full))
                    }
                } else if (profile != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isFollowing) {
                            OutlinedButton(
                                onClick = { viewModel.toggleFollow(profile.userId) },
                                shape = RoundedCornerShape(100.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.discover_following))
                            }
                        } else {
                            Button(
                                onClick = { viewModel.toggleFollow(profile.userId) },
                                shape = RoundedCornerShape(100.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.discover_follow))
                            }
                        }
                        OutlinedButton(
                            onClick = { viewModel.openChatWith(profile, onOpenChat) },
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.discover_message))
                        }
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(top = 20.dp, bottom = 12.dp)
            )
        }

        if (userPosts.isEmpty()) {
            item(key = "no_posts") {
                OrbitEmptyState(
                    title = stringResource(R.string.profile_posts),
                    subtitle = stringResource(R.string.profile_no_posts)
                )
            }
        } else {
            val rows = userPosts.chunked(3)
            items(rows.indices.toList(), key = { "grid_$it" }) { rowIdx ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    rows[rowIdx].forEach { post ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedPostPreview = post }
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
                    repeat(3 - rows[rowIdx].size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }

    if (showEditDialog && profile != null) {
        EditProfileDialog(
            initial = profile,
            isBusy = isBusy,
            onDismiss = { showEditDialog = false },
            onSave = { name, handle, bio, city, countryCode, region, statusNote, photoData ->
                viewModel.updateProfile(
                    displayName = name,
                    handle = handle,
                    bio = bio,
                    city = city,
                    countryCode = countryCode,
                    region = region,
                    statusNote = statusNote,
                    photoData = photoData,
                    onSuccess = { showEditDialog = false }
                )
            }
        )
    }

    selectedPostPreview?.let { post ->
        AlertDialog(
            onDismissRequest = { selectedPostPreview = null },
            title = { Text("@${post.authorHandle}", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column {
                    OrbitMediaDisplay(
                        imageData = post.imageData,
                        gradientKey = post.gradientKey,
                        headlineText = post.caption,
                        contentDescription = stringResource(R.string.cd_post_image),
                        aspectRatio = 1f,
                        modifier = Modifier.clip(RoundedCornerShape(14.dp))
                    )
                    if (post.imageData.isNotEmpty() && post.caption.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(post.caption, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedPostPreview = null }) {
                    Text(stringResource(R.string.feed_close_cd))
                }
            }
        )
    }

    if (showInviteDialog) {
        InviteFriendDialog(
            nickname = profile?.handle.orEmpty(),
            onDismiss = { showInviteDialog = false }
        )
    }
}

@Composable
private fun StatColumn(label: String, value: Long) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value.toString(),
            fontFamily = SoraFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EditProfileDialog(
    initial: UserProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        displayName: String,
        handle: String,
        bio: String,
        city: String,
        countryCode: String,
        region: String,
        statusNote: String,
        photoData: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var displayName by remember { mutableStateOf(initial.displayName) }
    var handle by remember { mutableStateOf(initial.handle) }
    var bio by remember { mutableStateOf(initial.bio) }
    var city by remember { mutableStateOf(initial.city) }
    var countryCode by remember { mutableStateOf(initial.countryCode) }
    var region by remember { mutableStateOf(initial.region.takeIf { it in OrbitConstants.REGIONS } ?: "Americas") }
    var statusNote by remember { mutableStateOf(initial.statusNote) }
    var photoData by remember { mutableStateOf(initial.photoData) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = compressUriToDataUri(context, uri, maxEdgePx = 320, initialQuality = 65)
                if (compressed != null) photoData = compressed
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_edit_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OrbitAvatar(photoData = photoData, displayName = displayName, size = 68.dp)
                TextButton(
                    onClick = {
                        avatarPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Text(stringResource(R.string.profile_change_photo))
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 60) displayName = it },
                    label = { Text(stringResource(R.string.profile_display_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val sanitizedHandle = sanitizeNickname(handle)
                val handleValid = isValidNicknameFormat(sanitizedHandle)
                OutlinedTextField(
                    value = handle,
                    onValueChange = { if (it.length <= 24) handle = sanitizeNickname(it) },
                    label = { Text(stringResource(R.string.profile_handle)) },
                    prefix = { Text("@") },
                    isError = handle.isNotEmpty() && !handleValid,
                    supportingText = {
                        if (handle.isNotEmpty() && !handleValid) {
                            Text(stringResource(R.string.nickname_invalid))
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 240) bio = it },
                    label = { Text(stringResource(R.string.profile_bio)) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = statusNote,
                    onValueChange = { if (it.length <= 80) statusNote = it },
                    label = { Text(stringResource(R.string.profile_status_note)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { if (it.length <= 60) city = it },
                        label = { Text(stringResource(R.string.profile_city)) },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = countryCode,
                        onValueChange = { if (it.length <= 2) countryCode = it.uppercase() },
                        label = { Text("ISO") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                RegionChipRow(
                    selectedRegion = region,
                    regions = OrbitConstants.REGIONS,
                    onSelect = { region = it }
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && displayName.isNotBlank() && isValidNicknameFormat(sanitizeNickname(handle)),
                onClick = { onSave(displayName, sanitizeNickname(handle), bio, city, countryCode, region, statusNote, photoData) },
                modifier = Modifier.testTag("save_profile_button")
            ) {
                if (isBusy) CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                else Text(stringResource(R.string.profile_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.profile_cancel))
            }
        }
    )
}
