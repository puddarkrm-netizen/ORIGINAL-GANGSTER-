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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.compressUriToDataUri
import com.example.model.ChatMessage
import com.example.model.OrbitConstants
import com.example.model.UiState
import com.example.model.formatRelativeTime
import com.example.ui.OrbitViewModel
import com.example.ui.components.ImageViewerDialog
import com.example.ui.components.OrbitAvatar
import com.example.ui.components.OrbitErrorCard
import com.example.ui.components.OrbitMediaDisplay
import com.example.ui.components.ShareVideoDialog
import com.example.ui.components.VideoMessagePreview
import com.example.ui.components.VideoPlayerDialog
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    chatId: String,
    viewModel: OrbitViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val threadsState by viewModel.threadsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()

    LaunchedEffect(chatId) {
        viewModel.setActiveChat(chatId)
    }

    BackHandler(onBack = onBack)

    val thread = remember(threadsState, chatId) {
        (threadsState as? UiState.Success)?.data?.firstOrNull { it.id == chatId }
    }
    val myUid = viewModel.currentUserId
    val peerUid = remember(thread, chatId, myUid) {
        thread?.peerId(myUid)
            ?: chatId.split("_").firstOrNull { it != myUid }.orEmpty()
    }
    val peerName = thread?.peerHandle(myUid)?.takeIf { it.isNotBlank() }?.let { "@$it" }
        ?: thread?.peerName(myUid)
        ?: "Friend"
    val peerPhoto = thread?.peerPhoto(myUid) ?: ""
    val peerCity = thread?.peerCity(myUid) ?: ""

    var draft by remember { mutableStateOf("") }
    var reactingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var showVideoDialog by remember { mutableStateOf(false) }
    var viewingVideo by remember { mutableStateOf<ChatMessage?>(null) }
    var viewingImage by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && peerUid.isNotBlank()) {
            scope.launch {
                val compressed = compressUriToDataUri(context, uri, maxEdgePx = 560, initialQuality = 62)
                if (compressed != null) {
                    viewModel.sendMessage(chatId, peerUid, draft, imageData = compressed)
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
            .navigationBarsPadding()
    ) {
        // Header
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("chat_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.chat_back_cd)
                    )
                }
                OrbitAvatar(
                    photoData = peerPhoto,
                    displayName = peerName,
                    size = 40.dp,
                    showOnlineDot = true
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = peerName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = peerCity.ifBlank { stringResource(R.string.chat_online) },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Messages Area
        when (val state = messagesState) {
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
                        Text(
                            text = stringResource(R.string.chat_empty_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.data, key = { it.id }) { message ->
                            val isMine = message.senderId == myUid
                            MessageBubble(
                                message = message,
                                isMine = isMine,
                                showReactionBar = reactingMessage?.id == message.id,
                                onToggleReactionBar = {
                                    reactingMessage = if (reactingMessage?.id == message.id) null else message
                                },
                                onPickEmoji = { emoji ->
                                    viewModel.toggleMessageReaction(chatId, message, emoji)
                                    reactingMessage = null
                                },
                                onOpenImage = { viewingImage = message.imageData },
                                onOpenVideo = { viewingVideo = message }
                            )
                        }
                    }
                }
            }
        }

        // Composer Bar with Photo + Video + Text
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
                    modifier = Modifier.testTag("chat_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = stringResource(R.string.chat_photo_cd),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = { showVideoDialog = true },
                    modifier = Modifier.testTag("chat_video_button")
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
                    placeholder = { Text(stringResource(R.string.chat_input_hint)) },
                    singleLine = false,
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                Spacer(Modifier.width(6.dp))
                val canSend = draft.isNotBlank() && peerUid.isNotBlank()
                IconButton(
                    onClick = {
                        if (canSend) {
                            viewModel.sendMessage(chatId, peerUid, draft)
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
                        .testTag("chat_send_button")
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

    if (showVideoDialog && peerUid.isNotBlank()) {
        ShareVideoDialog(
            onDismiss = { showVideoDialog = false },
            onSendVideoClip = { videoData, thumbData, durationMs ->
                viewModel.sendMessage(
                    chatId = chatId,
                    peerUid = peerUid,
                    text = draft,
                    videoData = videoData,
                    videoThumbData = thumbData,
                    videoDurationMs = durationMs
                )
                draft = ""
            },
            onSendVideoUrl = { url ->
                viewModel.sendMessage(
                    chatId = chatId,
                    peerUid = peerUid,
                    text = draft,
                    videoUrl = url
                )
                draft = ""
            }
        )
    }

    viewingVideo?.let { msg ->
        VideoPlayerDialog(
            cacheKey = "${chatId}_${msg.id}",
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
private fun MessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    showReactionBar: Boolean,
    onToggleReactionBar: () -> Unit,
    onPickEmoji: (String) -> Unit,
    onOpenImage: () -> Unit,
    onOpenVideo: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        if (showReactionBar) {
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 3.dp,
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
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
                }
            }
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
                .clickable(onClick = onToggleReactionBar)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                if (message.replyStoryNote.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isMine) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.chat_reply_prefix, message.replyStoryNote),
                            style = MaterialTheme.typography.bodySmall,
                            color = textColor.copy(alpha = 0.9f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (message.imageData.isNotEmpty()) {
                    OrbitMediaDisplay(
                        imageData = message.imageData,
                        gradientKey = "twilight_ink",
                        headlineText = "",
                        contentDescription = stringResource(R.string.image_viewer_title),
                        aspectRatio = 4f / 3f,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenImage)
                    )
                    if (message.text.isNotBlank() || message.videoData.isNotEmpty() || message.videoUrl.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                    }
                }
                if (message.videoData.isNotEmpty() || message.videoUrl.isNotEmpty()) {
                    VideoMessagePreview(
                        thumbData = message.videoThumbData,
                        videoUrl = message.videoUrl,
                        durationMs = message.videoDurationMs,
                        onClick = onOpenVideo
                    )
                    if (message.text.isNotBlank()) Spacer(Modifier.height(6.dp))
                }
                if (message.text.isNotBlank()) {
                    Text(
                        text = message.text,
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
                        text = formatRelativeTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor.copy(alpha = 0.72f)
                    )
                    if (message.reaction.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = if (isMine) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Text(
                                text = message.reaction,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
