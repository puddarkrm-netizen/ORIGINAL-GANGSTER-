package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.VideoPickResult
import com.example.data.decodeDataUriToBitmap
import com.example.data.processPickedVideo
import com.example.data.writeVideoDataToTempFile
import com.example.model.formatDuration
import com.example.ui.theme.OrbitCoral
import com.example.ui.theme.gradientBrushForKey
import kotlinx.coroutines.launch

@Composable
fun VideoMessagePreview(
    thumbData: String,
    videoUrl: String,
    durationMs: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbBitmap = remember(thumbData) { decodeDataUriToBitmap(thumbData) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clip(RoundedCornerShape(14.dp))
            .background(brush = gradientBrushForKey("twilight_ink"))
            .clickable(onClick = onClick)
            .testTag("video_message_preview"),
        contentAlignment = Alignment.Center
    ) {
        if (thumbBitmap != null) {
            Image(
                bitmap = thumbBitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.video_viewer_title),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.24f),
                modifier = Modifier.size(64.dp)
            )
        }

        // Play Pill
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(OrbitCoral.copy(alpha = 0.92f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.video_play_cd),
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }

        // Badge bottom-left
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = Color.Black.copy(alpha = 0.6f)
            ) {
                Text(
                    text = if (durationMs > 0L) formatDuration(durationMs)
                    else if (videoUrl.isNotBlank()) "Link" else "Clip",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            if (videoUrl.startsWith("https://")) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = Color.Black.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = Uri.parse(videoUrl).host?.removePrefix("www.") ?: "Video",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ShareVideoDialog(
    onDismiss: () -> Unit,
    onSendVideoClip: (videoData: String, thumbData: String, durationMs: Long) -> Unit,
    onSendVideoUrl: (videoUrl: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var urlDraft by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessing = true
            errorMsg = null
            scope.launch {
                when (val result = processPickedVideo(context, uri)) {
                    is VideoPickResult.Ready -> {
                        isProcessing = false
                        onSendVideoClip(result.localFileUri, result.thumbData, result.durationMs)
                        onDismiss()
                    }
                    is VideoPickResult.TooLarge -> {
                        isProcessing = false
                        errorMsg = context.getString(R.string.video_too_large, result.sizeMb)
                    }
                    VideoPickResult.Failed -> {
                        isProcessing = false
                        errorMsg = "Could not read selected video. Try another clip."
                    }
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.video_share_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_video_clip_button")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(stringResource(R.string.video_pick_clip))
                }

                Text(
                    text = stringResource(R.string.video_pick_helper),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()

                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = {
                        urlDraft = it
                        errorMsg = null
                    },
                    label = { Text(stringResource(R.string.video_url_label)) },
                    placeholder = { Text("https://example.com/clip.mp4") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_url_input")
                )

                errorMsg?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isProcessing && urlDraft.isNotBlank(),
                onClick = {
                    val trimmed = urlDraft.trim()
                    if (!trimmed.startsWith("https://")) {
                        errorMsg = context.getString(R.string.video_invalid_url)
                    } else {
                        onSendVideoUrl(trimmed)
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("send_video_url_button")
            ) {
                Text(stringResource(R.string.video_send_link))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.profile_cancel))
            }
        }
    )
}

@Composable
fun VideoPlayerDialog(
    cacheKey: String,
    videoData: String,
    videoUrl: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var resolvedUri by remember(videoData, videoUrl) {
        mutableStateOf(if (videoUrl.isNotBlank() && videoData.isBlank()) Uri.parse(videoUrl) else null)
    }
    var playbackFailed by remember { mutableStateOf(false) }

    LaunchedEffect(videoData, cacheKey) {
        if (videoData.isNotBlank()) {
            val file = writeVideoDataToTempFile(context, cacheKey, videoData)
            if (file != null) {
                resolvedUri = Uri.fromFile(file)
            } else {
                playbackFailed = true
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            when {
                playbackFailed -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Could not play this video inline.",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (videoUrl.startsWith("https://")) {
                            Spacer(Modifier.height(14.dp))
                            Button(onClick = {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(videoUrl)))
                                } catch (_: Exception) {
                                }
                            }) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Open Link")
                            }
                        }
                    }
                }
                resolvedUri != null -> {
                    val uriToPlay = resolvedUri!!
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                val controller = MediaController(ctx)
                                controller.setAnchorView(this)
                                setMediaController(controller)
                                setVideoURI(uriToPlay)
                                setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    start()
                                }
                                setOnErrorListener { _, _, _ ->
                                    playbackFailed = true
                                    true
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                    )
                }
                else -> {
                    CircularProgressIndicator(
                        color = OrbitCoral,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 40.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.video_viewer_title),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
                Row {
                    if (videoUrl.startsWith("https://")) {
                        IconButton(onClick = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(videoUrl)))
                            } catch (_: Exception) {
                            }
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open link",
                                tint = Color.White
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.feed_close_cd),
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ImageViewerDialog(
    imageData: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(onClick = onDismiss)
        ) {
            OrbitMediaDisplay(
                imageData = imageData,
                gradientKey = "twilight_ink",
                headlineText = "",
                contentDescription = stringResource(R.string.image_viewer_title),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center),
                aspectRatio = 4f / 5f
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 16.dp, vertical = 40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.feed_close_cd),
                    tint = Color.White
                )
            }
        }
    }
}
