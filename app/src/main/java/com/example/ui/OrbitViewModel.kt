package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LocalChatRepository
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.Post
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WorldMessage
import com.example.model.isValidNicknameFormat
import com.example.model.sanitizeNickname
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class OrbitViewModel(
    private val repo: LocalChatRepository
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _selectedRegion = MutableStateFlow("All")
    val selectedRegion: StateFlow<String> = _selectedRegion.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

    private val _nicknameAvailable = MutableStateFlow<Boolean?>(null)
    val nicknameAvailable: StateFlow<Boolean?> = _nicknameAvailable.asStateFlow()

    private val _profileLoaded = MutableStateFlow(false)
    val profileLoaded: StateFlow<Boolean> = _profileLoaded.asStateFlow()

    val myProfile: StateFlow<UserProfile?> = repo.observeMyProfile()
        .onEach { _profileLoaded.value = true }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

    val currentUserId: String
        get() = myProfile.value?.userId.orEmpty()

    val profilesState: StateFlow<UiState<List<UserProfile>>> = repo.observeAllProfiles()
        .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val postsState: StateFlow<UiState<List<Post>>> = flowOf<UiState<List<Post>>>(UiState.Success(emptyList()))
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Success(emptyList())
        )

    val followingIds: StateFlow<Set<String>> = repo.observeFollowingIds()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptySet()
        )

    val threadsState: StateFlow<UiState<List<ChatThread>>> = repo.observeThreads()
        .map<List<ChatThread>, UiState<List<ChatThread>>> { UiState.Success(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val worldMessagesState: StateFlow<UiState<List<WorldMessage>>> = repo.observeWorldMessages()
        .map<List<WorldMessage>, UiState<List<WorldMessage>>> { UiState.Success(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> = _activeChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repo.observeMessages(chatId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    fun setRegionFilter(region: String) {
        _selectedRegion.value = region
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearActionError() {
        _actionError.value = null
    }

    fun setActiveChat(chatId: String?) {
        _activeChatId.value = chatId
    }

    fun resetNicknameAvailability() {
        _nicknameAvailable.value = null
    }

    fun checkNicknameAvailability(rawHandle: String) {
        val clean = sanitizeNickname(rawHandle)
        if (!isValidNicknameFormat(clean)) {
            _nicknameAvailable.value = null
            return
        }
        viewModelScope.launch {
            _nicknameAvailable.value = repo.isNicknameAvailable(clean, excludeUserId = currentUserId.ifBlank { null })
        }
    }

    fun claimNickname(rawHandle: String, city: String, countryCode: String) {
        val clean = sanitizeNickname(rawHandle)
        if (!isValidNicknameFormat(clean)) {
            _actionError.value = "Use 3–24 lowercase letters, numbers, or underscores."
            return
        }
        _isBusy.value = true
        viewModelScope.launch {
            val result = repo.claimLocalNickname(clean, city, countryCode)
            _isBusy.value = false
            result.onSuccess {
                _statusMessage.value = "Welcome, @${it.handle}!"
            }.onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Could not save nickname."
                _nicknameAvailable.value = false
            }
        }
    }

    fun switchNickname() {
        viewModelScope.launch {
            repo.switchNickname()
        }
    }

    fun updateProfile(
        displayName: String,
        handle: String,
        bio: String,
        city: String,
        countryCode: String,
        region: String,
        statusNote: String,
        photoData: String,
        onSuccess: () -> Unit
    ) {
        _isBusy.value = true
        viewModelScope.launch {
            val result = repo.updateMyProfile(
                displayName = displayName,
                handle = handle,
                bio = bio,
                city = city,
                countryCode = countryCode,
                region = region,
                statusNote = statusNote,
                photoData = photoData
            )
            _isBusy.value = false
            result.onSuccess {
                _statusMessage.value = "Profile updated!"
                onSuccess()
            }.onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Could not update profile."
            }
        }
    }

    fun toggleFollow(targetUid: String) {
        val currentlyFollowing = targetUid in followingIds.value
        viewModelScope.launch {
            repo.toggleFollow(targetUid, currentlyFollowing)
        }
    }

    fun openChatWith(peer: UserProfile, onOpened: (String) -> Unit) {
        val me = myProfile.value ?: return
        if (peer.userId.isBlank() || peer.userId == me.userId) return
        viewModelScope.launch {
            repo.ensureThread(me, peer)
                .onSuccess { chatId ->
                    _activeChatId.value = chatId
                    onOpened(chatId)
                }
                .onFailure { error ->
                    _actionError.value = error.localizedMessage ?: "Couldn't open chat."
                }
        }
    }

    fun startChatByNickname(rawHandle: String, onOpened: (String) -> Unit, onError: (String) -> Unit) {
        val me = myProfile.value ?: run {
            onError("Set your nickname first.")
            return
        }
        _isBusy.value = true
        viewModelScope.launch {
            repo.getOrCreateLocalContact(rawHandle, me.userId)
                .onSuccess { contact ->
                    _isBusy.value = false
                    openChatWith(contact, onOpened)
                }
                .onFailure { error ->
                    _isBusy.value = false
                    onError(error.localizedMessage ?: "Enter a valid nickname.")
                }
        }
    }

    fun sendMessage(
        chatId: String,
        peerUid: String,
        text: String,
        imageData: String = "",
        videoData: String = "",
        videoUrl: String = "",
        videoThumbData: String = "",
        videoDurationMs: Long = 0L
    ) {
        val me = myProfile.value ?: return
        val resolvedVideoUrl = if (videoUrl.isNotBlank()) videoUrl else if (videoData.startsWith("file://")) videoData else ""
        val resolvedVideoData = if (videoData.startsWith("file://")) "" else videoData
        viewModelScope.launch {
            repo.sendDirectMessage(
                chatId = chatId,
                senderId = me.userId,
                text = text,
                imageData = imageData,
                videoData = resolvedVideoData,
                videoUrl = resolvedVideoUrl,
                videoThumbData = videoThumbData,
                videoDurationMs = videoDurationMs
            ).onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Couldn't send message."
            }
        }
    }

    fun sendWorldMessage(
        text: String,
        imageData: String = "",
        videoData: String = "",
        videoUrl: String = "",
        videoThumbData: String = "",
        videoDurationMs: Long = 0L
    ) {
        val sender = myProfile.value ?: return
        val resolvedVideoUrl = if (videoUrl.isNotBlank()) videoUrl else if (videoData.startsWith("file://")) videoData else ""
        val resolvedVideoData = if (videoData.startsWith("file://")) "" else videoData
        viewModelScope.launch {
            repo.sendWorldMessage(
                sender = sender,
                text = text,
                imageData = imageData,
                videoData = resolvedVideoData,
                videoUrl = resolvedVideoUrl,
                videoThumbData = videoThumbData,
                videoDurationMs = videoDurationMs
            ).onFailure { error ->
                _actionError.value = error.localizedMessage ?: "Couldn't send message."
            }
        }
    }

    fun toggleWorldReaction(message: WorldMessage, emoji: String) {
        val next = if (message.reaction == emoji) "" else emoji
        viewModelScope.launch {
            repo.setWorldReaction(message.id, next)
        }
    }

    fun deleteWorldMessage(messageId: String) {
        viewModelScope.launch {
            repo.deleteWorldMessage(messageId)
        }
    }

    fun toggleMessageReaction(chatId: String, message: ChatMessage, emoji: String) {
        val next = if (message.reaction == emoji) "" else emoji
        viewModelScope.launch {
            repo.setChatMessageReaction(message.id, next)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }
}
