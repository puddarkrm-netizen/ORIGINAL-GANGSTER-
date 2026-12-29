package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.compressUriToDataUri
import com.example.model.OrbitConstants
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WorldMessage
import com.example.model.countryCodeToFlag
import com.example.model.formatRelativeTime
import com.example.ui.OrbitViewModel
import com.example.ui.components.ImageViewerDialog
import com.example.ui.components.OrbitAvatar
import com.example.ui.components.OrbitErrorCard
import com.example.ui.components.OrbitMediaDisplay
import com.example.ui.components.ShareVideoDialog
import com.example.ui.components.VideoMessagePreview
import com.example.ui.components.VideoPlayerDialog
import com.example.ui.theme.OrbitCoral
import com.example.ui.theme.SoraFontFamily
import kotlinx.coroutines.launch

@Composable
fun WorldChatScreen(
    viewModel: OrbitViewModel,
    onOpenChat: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val worldState by viewModel.worldMessagesState.collectAsStateWithLifecycle()
    val myProfile by viewModel.myProfile.collectAsStateWithLifecycle()

    var draft by remember { mutableStateOf("") }
    var showVideoDialog by remember { mutableStateOf(false) }
    var reactingMsgId by remember { mutableStateOf<String?>(null) }
    var viewingVideo by remember { mutableStateOf<WorldMessage?>(null) }
    var viewingImage by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = compressUriToDataUri(context, uri, maxEdgePx = 560, initialQuality = 62)
                if (compressed != null) {
                    viewModel.sendWorldMessage(text = draft, imageData = compressed)
                    draft = ""
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Header
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(OrbitCoral.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = OrbitCoral,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.world_chat_title),
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "${stringResource(R.string.world_chat_subtitle)} · @${myProfile?.handle ?: "you"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Messages
        when (val state = worldState) {
            is UiState.Loading -> {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            is UiState.Error -> {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    OrbitErrorCard(state.message)
                }
            }
            is UiState.Success -> {
                LaunchedEffect(state.data.size) {
                    if (state.data.isNotEmpty()) {
                        listState.animateScrollToItem(state.data.lastIndex)
                    }
                }
                if (state.data.isEmpty()) {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.world_chat_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.data, key = { it.id }) { msg ->
                            val isMine = msg.senderId == viewModel.currentUserId
                            WorldMessageBubble(
                                msg = msg,
                                isMine = isMine,
                                showReactions = reactingMsgId == msg.id,
                                onToggleReactions = {
                                    reactingMsgId = if (reactingMsgId == msg.id) null else msg.id
                                },
                                onPickEmoji = { emoji ->
                                    viewModel.toggleWorldReaction(msg, emoji)
                                    reactingMsgId = null
                                },
                                onOpenPeerChat = {
                                    if (!isMine) {
                                        val peer = UserProfile(
                                            id = msg.senderId,
                                            userId = msg.senderId,
                                            displayName = msg.senderNickname,
                                            handle = msg.senderNickname,
                                            city = msg.senderCity,
                                            countryCode = msg.senderCountry,
                                            photoData = msg.senderPhoto
                                        )
                                        viewModel.openChatWith(peer, onOpenChat)
                                    }
                                },
                                onDelete = { viewModel.deleteWorldMessage(msg.id) },
                                onOpenImage = { viewingImage = msg.imageData },
                                onOpenVideo = { viewingVideo = msg }
                            )
                        }
                    }
                }
            }
        }

        // Composer with Photo + Video + Text
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("world_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = stringResource(R.string.chat_photo_cd),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = { showVideoDialog = true },
                    modifier = Modifier.testTag("world_video_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = stringResource(R.string.chat_video_cd),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 1000) draft = it },
                    placeholder = { Text(stringResource(R.string.world_chat_hint)) },
                    singleLine = false,
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("world_message_input")
                )
                Spacer(Modifier.width(6.dp))
                val canSend = draft.isNotBlank()
                IconButton(
                    onClick = {
                        if (canSend) {
                            viewModel.sendWorldMessage(text = draft)
                            draft = ""
                        }
                    },
                    enabled = canSend,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (canSend) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainer
                        )
                        .testTag("world_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.feed_send_cd),
                        tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showVideoDialog) {
        ShareVideoDialog(
            onDismiss = { showVideoDialog = false },
            onSendVideoClip = { videoData, thumbData, durationMs ->
                viewModel.sendWorldMessage(
                    text = draft,
                    videoData = videoData,
                    videoThumbData = thumbData,
                    videoDurationMs = durationMs
                )
                draft = ""
            },
            onSendVideoUrl = { url ->
                viewModel.sendWorldMessage(text = draft, videoUrl = url)
                draft = ""
            }
        )
    }

    viewingVideo?.let { msg ->
        VideoPlayerDialog(
            cacheKey = "world_${msg.id}",
            videoData = msg.videoData,
            videoUrl = msg.videoUrl,
            onDismiss = { viewingVideo = null }
        )
    }

    viewingImage?.let { img ->
        ImageViewerDialog(
            imageData = img,
            onDismiss = { viewingImage = null }
        )
    }
}

@Composable
private fun WorldMessageBubble(
    msg: WorldMessage,
    isMine: Boolean,
    showReactions: Boolean,
    onToggleReactions: () -> Unit,
    onPickEmoji: (String) -> Unit,
    onOpenPeerChat: () -> Unit,
    onDelete: () -> Unit,
    onOpenImage: () -> Unit,
    onOpenVideo: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        if (showReactions) {
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 3.dp,
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
                    OrbitConstants.REACTION_EMOJIS.forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { onPickEmoji(emoji) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emoji, fontSize = 18.sp)
                        }
                    }
                    if (isMine) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
        ) {
            if (!isMine) {
                OrbitAvatar(
                    photoData = msg.senderPhoto,
                    displayName = msg.senderNickname,
                    size = 34.dp,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenPeerChat)
                )
                Spacer(Modifier.width(8.dp))
            }

            Column(horizontalAlignment = if (isMine) Alignment.End else Alignment.Start) {
                if (!isMine) {
                    val flag = countryCodeToFlag(msg.senderCountry)
                    Text(
                        text = "@${msg.senderNickname} $flag ${msg.senderCity}".trim(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .clickable(onClick = onOpenPeerChat)
                            .padding(start = 4.dp, bottom = 2.dp)
                    )
                }

                val bubbleColor = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest
                val textColor = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface

                Surface(
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isMine) 20.dp else 6.dp,
                        bottomEnd = if (isMine) 6.dp else 20.dp
                    ),
                    color = bubbleColor,
                    tonalElevation = if (isMine) 0.dp else 1.dp,
                    modifier = Modifier
                        .widthIn(max = 285.dp)
                        .clickable(onClick = onToggleReactions)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        if (msg.imageData.isNotEmpty()) {
                            OrbitMediaDisplay(
                                imageData = msg.imageData,
                                gradientKey = "twilight_ink",
                                headlineText = "",
                                contentDescription = stringResource(R.string.image_viewer_title),
                                aspectRatio = 4f / 3f,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onOpenImage)
                            )
                            if (msg.text.isNotBlank() || msg.videoData.isNotEmpty() || msg.videoUrl.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                        if (msg.videoData.isNotEmpty() || msg.videoUrl.isNotEmpty()) {
                            VideoMessagePreview(
                                thumbData = msg.videoThumbData,
                                videoUrl = msg.videoUrl,
                                durationMs = msg.videoDurationMs,
                                onClick = onOpenVideo
                            )
                            if (msg.text.isNotBlank()) Spacer(Modifier.height(6.dp))
                        }
                        if (msg.text.isNotBlank()) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = textColor
                            )
                        }
                        Row(
                            modifier = Modifier.padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = formatRelativeTime(msg.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = textColor.copy(alpha = 0.72f)
                            )
                            if (msg.reaction.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(100.dp),
                                    color = if (isMine) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainer
                                ) {
                                    Text(
                                        text = msg.reaction,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
