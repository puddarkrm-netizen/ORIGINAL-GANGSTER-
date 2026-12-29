package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.ChatThread
import com.example.model.UiState
import com.example.model.formatRelativeTime
import com.example.ui.OrbitViewModel
import com.example.ui.components.InviteFriendDialog
import com.example.ui.components.OrbitAvatar
import com.example.ui.components.OrbitEmptyState
import com.example.ui.components.OrbitErrorCard
import com.example.ui.theme.SoraFontFamily

@Composable
fun MessagesScreen(
    viewModel: OrbitViewModel,
    onOpenChat: (String) -> Unit,
    onOpenDiscover: () -> Unit,
    modifier: Modifier = Modifier
) {
    val threadsState by viewModel.threadsState.collectAsStateWithLifecycle()
    val myProfile by viewModel.myProfile.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var nicknameQuery by remember { mutableStateOf("") }
    var lookupError by remember { mutableStateOf<String?>(null) }
    var showInviteDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.messages_title),
                fontFamily = SoraFontFamily,
                fontSize = 24.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            OutlinedButton(
                onClick = { showInviteDialog = true },
                shape = RoundedCornerShape(100.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("messages_invite_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonAdd,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 6.dp)
                )
                Text(stringResource(R.string.invite_friend))
            }
        }

        // Direct "Start chat by unique @nickname" bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = nicknameQuery,
                onValueChange = {
                    nicknameQuery = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '@' }.take(25)
                    lookupError = null
                },
                placeholder = { Text(stringResource(R.string.nickname_find_hint)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.AlternateEmail,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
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
                    .weight(1f)
                    .testTag("find_nickname_input")
            )
            Button(
                onClick = {
                    lookupError = null
                    viewModel.startChatByNickname(
                        rawHandle = nicknameQuery,
                        onOpened = { chatId ->
                            nicknameQuery = ""
                            onOpenChat(chatId)
                        },
                        onError = { msg -> lookupError = msg }
                    )
                },
                enabled = !isBusy && nicknameQuery.isNotBlank(),
                shape = RoundedCornerShape(100.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("find_nickname_chat_button")
            ) {
                Text(stringResource(R.string.nickname_find_button))
            }
        }

        lookupError?.let {
            OrbitErrorCard(it, onDismiss = { lookupError = null })
        }

        Spacer(Modifier.height(6.dp))

        when (val state = threadsState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            is UiState.Error -> OrbitErrorCard(state.message)
            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    OrbitEmptyState(
                        title = stringResource(R.string.messages_empty_title),
                        subtitle = stringResource(R.string.messages_empty_subtitle),
                        ctaLabel = stringResource(R.string.messages_empty_cta),
                        onCtaClick = onOpenDiscover,
                        illustrationResId = R.drawable.img_empty_messages
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp)
                            .align(Alignment.CenterHorizontally),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.data, key = { it.id }) { thread ->
                            ThreadRow(
                                thread = thread,
                                myUid = viewModel.currentUserId,
                                onClick = {
                                    viewModel.setActiveChat(thread.id)
                                    onOpenChat(thread.id)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showInviteDialog) {
        InviteFriendDialog(
            nickname = myProfile?.handle.orEmpty(),
            onDismiss = { showInviteDialog = false }
        )
    }
}

@Composable
private fun ThreadRow(
    thread: ChatThread,
    myUid: String,
    onClick: () -> Unit
) {
    val peerLabel = thread.peerHandle(myUid).takeIf { it.isNotBlank() }?.let { "@$it" }
        ?: thread.peerName(myUid)
    val peerPhoto = thread.peerPhoto(myUid)
    val peerCity = thread.peerCity(myUid)
    val preview = thread.lastMessageText.ifBlank { stringResource(R.string.chat_empty_hint) }
    val sentByMe = thread.lastMessageSenderId == myUid && thread.lastMessageText.isNotBlank()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("chat_thread_${thread.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OrbitAvatar(
                photoData = peerPhoto,
                displayName = peerLabel,
                size = 52.dp,
                showOnlineDot = true
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = peerLabel,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatRelativeTime(thread.lastMessageAt ?: thread.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (peerCity.isNotBlank()) {
                    Text(
                        text = peerCity,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Text(
                    text = if (sentByMe) "You: $preview" else preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
