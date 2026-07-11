package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class VibeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = VibeRepository(application)

    // Current logged in user StateFlow
    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    // Auth states
    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    // Centralized error flow for snackbar alerts
    val snackbarErrorFlow: SharedFlow<String> = repository.errorFlow

    // Active video for comments
    private val _activeVideoId = MutableStateFlow<String>("")
    val activeVideoId: StateFlow<String> = _activeVideoId.asStateFlow()

    // Active chat user
    private val _activeChatUserId = MutableStateFlow<String>("")
    val activeChatUserId: StateFlow<String> = _activeChatUserId.asStateFlow()

    // Flow lists
    val videosFeed: StateFlow<List<VideoEntity>> = repository.getVideosFeed()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<UserEntity>> = repository.getAllUsersFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = repository.getNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reports: StateFlow<List<ReportEntity>> = repository.getAllReports()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Comments for active video
    val activeComments: StateFlow<List<CommentEntity>> = _activeVideoId
        .flatMapLatest { videoId ->
            if (videoId.isEmpty()) flowOf(emptyList())
            else repository.getComments(videoId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Chat messages for active chat
    val activeConversation: StateFlow<List<ChatMessageEntity>> = combine(_currentUser.filterNotNull(), _activeChatUserId) { user, otherId ->
        user.id to otherId
    }.flatMapLatest { (myId, otherId) ->
        if (otherId.isEmpty()) flowOf(emptyList())
        else repository.getConversation(myId, otherId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Recent chats list
    val recentChats: StateFlow<List<ChatMessageEntity>> = _currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList())
            else repository.getRecentChats(user.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search query states
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchUsersResults: StateFlow<List<UserEntity>> = _searchQuery
        .debounce(400)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            if (query.trim().isEmpty()) flowOf(emptyList())
            else repository.searchUsers(query.trim())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchVideosResults: StateFlow<List<VideoEntity>> = _searchQuery
        .debounce(400)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            if (query.trim().isEmpty()) flowOf(emptyList())
            else repository.searchVideos(query.trim())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Refresh state for PullToRefresh
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    fun refreshVideosFeed() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                repository.refreshVideos()
            } catch (e: Exception) {
                // Friendly error is already handled and emitted inside repository.refreshVideos()
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    // --- Live Streaming States ---
    val activeLiveSessions: StateFlow<List<LiveSessionEntity>> = repository.getActiveLiveSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedLiveSessionId = MutableStateFlow("")
    val selectedLiveSessionId: StateFlow<String> = _selectedLiveSessionId.asStateFlow()

    val activeLiveSession: StateFlow<LiveSessionEntity?> = _selectedLiveSessionId
        .flatMapLatest { id ->
            if (id.isEmpty()) flowOf<LiveSessionEntity?>(null)
            else flow {
                emit(repository.getLiveSessionById(id))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val liveComments: StateFlow<List<LiveCommentEntity>> = _selectedLiveSessionId
        .flatMapLatest { liveId ->
            if (liveId.isEmpty()) flowOf(emptyList())
            else repository.getLiveComments(liveId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveViewers: StateFlow<List<LiveViewerEntity>> = _selectedLiveSessionId
        .flatMapLatest { liveId ->
            if (liveId.isEmpty()) flowOf(emptyList())
            else repository.getLiveViewers(liveId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveViewerCount: StateFlow<Int> = _selectedLiveSessionId
        .flatMapLatest { liveId ->
            if (liveId.isEmpty()) flowOf(0)
            else repository.getLiveViewerCount(liveId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        // Automatically log in as default offline creator profile on startup
        viewModelScope.launch {
            val defaultMe = repository.getAllUsersFlow().map { list ->
                list.find { it.id == "user_me" }
            }.filterNotNull().firstOrNull()

            _currentUser.value = defaultMe
        }

        // Keep _currentUser synchronized with its database row
        viewModelScope.launch {
            _currentUser
                .map { it?.id }
                .distinctUntilChanged()
                .flatMapLatest { userId ->
                    if (userId == null) flowOf(null)
                    else repository.getUserFlow(userId)
                }
                .collect { dbUser ->
                    if (dbUser != null && dbUser != _currentUser.value) {
                        _currentUser.value = dbUser
                    }
                }
        }
    }

    // --- Authentication Actions ---
    fun login(email: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authError.value = null
            val result = repository.loginUser(email)
            if (result.isSuccess) {
                _currentUser.value = result.getOrNull()
                onSuccess()
            } else {
                _authError.value = result.exceptionOrNull()?.message ?: "Login gagal"
            }
        }
    }

    fun register(email: String, username: String, displayName: String, bio: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authError.value = null
            val result = repository.registerUser(email, username, displayName, bio)
            if (result.isSuccess) {
                _currentUser.value = result.getOrNull()
                onSuccess()
            } else {
                _authError.value = result.exceptionOrNull()?.message ?: "Registrasi gagal"
            }
        }
    }

    fun logout() {
        _currentUser.value = null
    }

    fun updateProfile(username: String, displayName: String, bio: String, avatarUrl: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.updateProfile(user.id, username, displayName, bio, avatarUrl)
            // Refresh current user
            _currentUser.value = user.copy(username = username, displayName = displayName, bio = bio, avatarUrl = avatarUrl)
        }
    }

    // --- Feed / Video Actions ---
    fun toggleLikeVideo(videoId: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.toggleLikeVideo(user.id, videoId)
        }
    }

    fun toggleSaveVideo(videoId: String) {
        viewModelScope.launch {
            repository.toggleSaveVideo(videoId)
        }
    }

    fun uploadVideo(title: String, musicTitle: String, tags: String, filterName: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val video = VideoEntity(
                id = "vid_${System.currentTimeMillis()}",
                userId = user.id,
                username = user.username,
                userAvatarUrl = user.avatarUrl,
                title = "$title $tags #$filterName",
                musicTitle = if (musicTitle.isEmpty()) "Suara Asli - @${user.username}" else musicTitle,
                videoUrl = "https://assets.mixkit.co/videos/preview/mixkit-vegetables-and-meat-sizzling-in-a-pan-40544-large.mp4",
                thumbnailUrl = "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&w=800&q=80",
                likesCount = 0,
                commentsCount = 0,
                sharesCount = 0,
                hashtags = tags.replace("#", "").replace(" ", ",")
            )
            repository.insertVideo(video)
        }
    }

    fun insertVideo(video: VideoEntity) {
        viewModelScope.launch {
            repository.insertVideo(video)
        }
    }

    fun deleteVideo(videoId: String) {
        viewModelScope.launch {
            repository.deleteVideo(videoId)
        }
    }

    // --- Comments Actions ---
    fun setActiveVideoForComments(videoId: String) {
        _activeVideoId.value = videoId
    }

    fun postComment(text: String, parentId: String? = null) {
        val user = _currentUser.value ?: return
        val videoId = _activeVideoId.value
        if (videoId.isEmpty() || text.isEmpty()) return
        viewModelScope.launch {
            repository.addComment(videoId, user.id, text, parentId)
        }
    }

    fun toggleLikeComment(commentId: String) {
        viewModelScope.launch {
            repository.toggleLikeComment(commentId)
        }
    }

    fun topUpCoins(amount: Int) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.topUpCoins(user.id, amount)
            // Refresh local user to update coin balance
            val updatedUser = repository.getUserFlow(user.id).firstOrNull()
            if (updatedUser != null) {
                _currentUser.value = updatedUser
            }
        }
    }

    // --- Follow Actions ---
    fun toggleFollow(targetUserId: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.toggleFollow(user.id, targetUserId)
        }
    }

    // --- Search Actions ---
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // --- Chat Actions ---
    fun setActiveChatUser(otherUserId: String) {
        _activeChatUserId.value = otherUserId
        val user = _currentUser.value
        if (user != null && otherUserId.isNotEmpty()) {
            viewModelScope.launch {
                repository.markChatsAsRead(user.id, otherUserId)
            }
        }
    }

    fun sendChatMessage(text: String, mediaUrl: String? = null, mediaType: String? = null) {
        val user = _currentUser.value ?: return
        val otherId = _activeChatUserId.value
        if (otherId.isEmpty() || (text.isEmpty() && mediaUrl == null)) return
        viewModelScope.launch {
            repository.sendChatMessage(user.id, otherId, text, mediaUrl, mediaType)
        }
    }

    // --- Notifications ---
    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    // --- Admin Dashboard Actions ---
    fun reportVideo(videoId: String, title: String, reason: String) {
        viewModelScope.launch {
            repository.createReport(videoId, "VIDEO", title, reason)
        }
    }

    fun resolveReport(reportId: String, status: String) {
        viewModelScope.launch {
            repository.updateReportStatus(reportId, status)
        }
    }

    fun deleteReportedContent(reportId: String, videoId: String) {
        viewModelScope.launch {
            repository.deleteVideo(videoId)
            repository.updateReportStatus(reportId, "RESOLVED")
        }
    }

    // --- Live Streaming Actions ---
    fun selectLiveSession(sessionId: String) {
        _selectedLiveSessionId.value = sessionId
    }

    fun startLive(
        title: String,
        category: String,
        thumbnail: String,
        streamUrl: String,
        isCommentsEnabled: Boolean,
        isFollowersOnly: Boolean,
        onComplete: (LiveSessionEntity) -> Unit
    ) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val session = repository.createLiveSession(
                hostId = user.id,
                title = title,
                category = category,
                thumbnail = thumbnail,
                streamUrl = streamUrl,
                isCommentsEnabled = isCommentsEnabled,
                isFollowersOnly = isFollowersOnly
            )
            _selectedLiveSessionId.value = session.id
            onComplete(session)
        }
    }

    fun endLive(sessionId: String) {
        viewModelScope.launch {
            repository.endLiveSession(sessionId)
            if (_selectedLiveSessionId.value == sessionId) {
                _selectedLiveSessionId.value = ""
            }
        }
    }

    fun postLiveComment(liveId: String, text: String) {
        val user = _currentUser.value ?: return
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.addLiveComment(liveId, user.id, text)
        }
    }

    fun deleteLiveComment(commentId: String) {
        viewModelScope.launch {
            repository.deleteLiveComment(commentId)
        }
    }

    fun pinLiveComment(comment: LiveCommentEntity, isPinned: Boolean) {
        viewModelScope.launch {
            repository.pinLiveComment(comment, isPinned)
        }
    }

    fun sendLiveGift(
        liveId: String,
        receiverId: String,
        giftType: String,
        value: Int,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val success = repository.sendLiveGift(liveId, user.id, receiverId, giftType, value)
            if (success) {
                // Refresh local user to update coin balance
                val updatedUser = repository.getUserFlow(user.id).firstOrNull()
                if (updatedUser != null) {
                    _currentUser.value = updatedUser
                }
                onSuccess()
            } else {
                onError("Koin Anda tidak cukup untuk mengirim hadiah ini.")
            }
        }
    }

    fun joinLive(liveId: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.joinLiveSession(liveId, user.id)
        }
    }

    fun leaveLive(liveId: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.leaveLiveSession(liveId, user.id)
        }
    }

    fun toggleMic(sessionId: String) {
        viewModelScope.launch {
            val session = repository.getLiveSessionById(sessionId)
            if (session != null) {
                repository.updateLiveSession(session.copy(isMicEnabled = !session.isMicEnabled))
            }
        }
    }

    fun toggleCamera(sessionId: String) {
        viewModelScope.launch {
            val session = repository.getLiveSessionById(sessionId)
            if (session != null) {
                repository.updateLiveSession(session.copy(isCameraEnabled = !session.isCameraEnabled))
            }
        }
    }

    fun updateLiveFilters(sessionId: String, filter: String) {
        viewModelScope.launch {
            val session = repository.getLiveSessionById(sessionId)
            if (session != null) {
                repository.updateLiveSession(session.copy(activeFilters = filter))
            }
        }
    }
}
