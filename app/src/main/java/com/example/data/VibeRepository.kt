package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class VibeRepository(context: Context) {
    private val database: VibeDatabase = androidx.room.Room.databaseBuilder(
        context.applicationContext,
        VibeDatabase::class.java,
        "vibeshort_db"
    ).fallbackToDestructiveMigration().build()

    private val vibeDao = database.vibeDao()

    private val _errorFlow = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 64)
    val errorFlow: kotlinx.coroutines.flow.SharedFlow<String> = _errorFlow.asSharedFlow()

    suspend fun emitError(message: String) {
        _errorFlow.emit(message)
    }

    private suspend fun runFirebaseOperation(fallbackMessage: String, block: suspend () -> Unit) {
        if (isFirebaseAvailable && firestore != null) {
            try {
                block()
            } catch (e: Exception) {
                val friendlyMessage = translateException(e, fallbackMessage)
                Log.e("VibeRepository", "Firebase operation failed: ${e.message}", e)
                _errorFlow.emit(friendlyMessage)
            }
        }
    }

    private fun translateException(e: Exception, fallbackMessage: String): String {
        val message = e.message ?: ""
        return when {
            message.contains("network", ignoreCase = true) ||
            message.contains("connection", ignoreCase = true) ||
            message.contains("unavailable", ignoreCase = true) ||
            message.contains("offline", ignoreCase = true) -> {
                "Koneksi internet bermasalah. Silakan periksa jaringan Anda."
            }
            message.contains("permission", ignoreCase = true) ||
            message.contains("denied", ignoreCase = true) -> {
                "Akses ditolak. Anda tidak memiliki izin untuk melakukan aksi ini."
            }
            message.contains("timeout", ignoreCase = true) -> {
                "Waktu koneksi habis. Silakan coba lagi nanti."
            }
            message.contains("already-in-use", ignoreCase = true) ||
            message.contains("already exists", ignoreCase = true) -> {
                "Data sudah ada atau akun sudah terdaftar."
            }
            message.contains("user-not-found", ignoreCase = true) ||
            message.contains("wrong-password", ignoreCase = true) ||
            message.contains("invalid-credential", ignoreCase = true) -> {
                "Email atau kata sandi salah."
            }
            message.contains("invalid-email", ignoreCase = true) -> {
                "Format email tidak valid."
            }
            else -> fallbackMessage
        }
    }

    var isFirebaseAvailable = false
        private set

    private var firebaseAuth: FirebaseAuth? = null
    private var firestore: FirebaseFirestore? = null
    private var storage: FirebaseStorage? = null

    init {
        try {
            val apps = com.google.firebase.FirebaseApp.getApps(context)
            if (apps.isNotEmpty()) {
                firebaseAuth = FirebaseAuth.getInstance()
                firestore = FirebaseFirestore.getInstance()
                storage = FirebaseStorage.getInstance()
                isFirebaseAvailable = true
                Log.d("VibeRepository", "Firebase initialized successfully.")
            } else {
                try {
                    val app = com.google.firebase.FirebaseApp.initializeApp(context)
                    if (app != null) {
                        firebaseAuth = FirebaseAuth.getInstance()
                        firestore = FirebaseFirestore.getInstance()
                        storage = FirebaseStorage.getInstance()
                        isFirebaseAvailable = true
                        Log.d("VibeRepository", "Firebase initialized successfully on startup.")
                    } else {
                        isFirebaseAvailable = false
                        Log.i("VibeRepository", "Firebase is not configured. Running in offline/local database mode (fully functional SQLite backend).")
                    }
                } catch (e: Exception) {
                    isFirebaseAvailable = false
                    Log.i("VibeRepository", "Firebase is not configured. Running in offline/local database mode (fully functional SQLite backend).")
                }
            }
        } catch (e: Exception) {
            isFirebaseAvailable = false
            Log.i("VibeRepository", "Firebase is not configured. Running in offline/local database mode (fully functional SQLite backend).")
        }

        // Initialize demo data if DB is empty
        CoroutineScope(Dispatchers.IO).launch {
            seedInitialData()
        }
    }

    // --- Authentication ---
    suspend fun registerUser(email: String, username: String, displayName: String, bio: String): Result<UserEntity> = withContext(Dispatchers.IO) {
        try {
            val userId = if (isFirebaseAvailable && firebaseAuth != null) {
                // Real Firebase Auth
                val authResult = firebaseAuth!!.createUserWithEmailAndPassword(email, "TemporaryPassword123!").getOrAwait()
                authResult.user?.uid ?: UUID.randomUUID().toString()
            } else {
                UUID.randomUUID().toString()
            }

            val user = UserEntity(
                id = userId,
                username = username,
                displayName = displayName,
                bio = bio,
                avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=150&q=80",
                followersCount = 0,
                followingCount = 0,
                totalLikes = 0,
                isFollowing = false,
                isOnline = true
            )

            vibeDao.insertUser(user)

            // Sync with Firestore if available
            if (isFirebaseAvailable && firestore != null) {
                firestore!!.collection("users").document(userId).set(user).getOrAwait()
            }

            Result.success(user)
        } catch (e: Exception) {
            val friendlyMsg = translateException(e, "Gagal mendaftarkan akun.")
            _errorFlow.emit(friendlyMsg)
            Result.failure(Exception(friendlyMsg, e))
        }
    }

    suspend fun loginUser(email: String): Result<UserEntity> = withContext(Dispatchers.IO) {
        try {
            val userId: String
            if (isFirebaseAvailable && firebaseAuth != null) {
                val authResult = firebaseAuth!!.signInWithEmailAndPassword(email, "TemporaryPassword123!").getOrAwait()
                userId = authResult.user?.uid ?: throw Exception("Auth failed")
            } else {
                // Offline login: look up user by username or email. For simplicity, match a preset user
                val list = vibeDao.searchUsers(email.substringBefore("@")).firstOrNull()
                if (!list.isNullOrEmpty()) {
                    userId = list.first().id
                } else {
                    // Create dynamic profile
                    userId = UUID.randomUUID().toString()
                    val user = UserEntity(
                        id = userId,
                        username = email.substringBefore("@"),
                        displayName = email.substringBefore("@").capitalize(),
                        bio = "Halo! Saya baru di VibeShort. Semangat berbagi kreasi!",
                        avatarUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?auto=format&fit=crop&w=150&q=80"
                    )
                    vibeDao.insertUser(user)
                }
            }

            // Load user from DB
            var localUser = vibeDao.getUserById(userId)
            if (localUser == null) {
                // Fetch from Firestore
                if (isFirebaseAvailable && firestore != null) {
                    val doc = firestore!!.collection("users").document(userId).get().getOrAwait()
                    val remoteUser = doc.toObject(UserEntity::class.java)
                    if (remoteUser != null) {
                        vibeDao.insertUser(remoteUser)
                        localUser = remoteUser
                    }
                }
            }

            if (localUser != null) {
                vibeDao.insertUser(localUser.copy(isOnline = true))
                Result.success(localUser.copy(isOnline = true))
            } else {
                throw Exception("Pengguna tidak ditemukan")
            }
        } catch (e: Exception) {
            val friendlyMsg = translateException(e, "Gagal masuk ke akun.")
            _errorFlow.emit(friendlyMsg)
            Result.failure(Exception(friendlyMsg, e))
        }
    }

    suspend fun updateProfile(userId: String, username: String, displayName: String, bio: String, avatarUrl: String) = withContext(Dispatchers.IO) {
        val user = vibeDao.getUserById(userId) ?: return@withContext
        val updatedUser = user.copy(
            username = username,
            displayName = displayName,
            bio = bio,
            avatarUrl = avatarUrl
        )
        vibeDao.updateUser(updatedUser)

        runFirebaseOperation("Gagal memperbarui profil di server.") {
            firestore!!.collection("users").document(userId).set(updatedUser).getOrAwait()
        }
    }

    suspend fun topUpCoins(userId: String, amount: Int) = withContext(Dispatchers.IO) {
        val user = vibeDao.getUserById(userId) ?: return@withContext
        val updatedUser = user.copy(coins = user.coins + amount)
        vibeDao.updateUser(updatedUser)

        runFirebaseOperation("Gagal menyinkronkan isi ulang koin di server.") {
            firestore!!.collection("users").document(userId).set(updatedUser).getOrAwait()
        }
    }

    // --- Users ---
    fun getUserFlow(userId: String): Flow<UserEntity?> = vibeDao.getUserByIdFlow(userId)
    fun getAllUsersFlow(): Flow<List<UserEntity>> = vibeDao.getAllUsersFlow()
    fun searchUsers(query: String): Flow<List<UserEntity>> {
        if (isFirebaseAvailable && firestore != null && query.isNotBlank()) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val snapshot = firestore!!.collection("users")
                        .orderBy("username")
                        .startAt(query)
                        .endAt(query + "\uf8ff")
                        .limit(20)
                        .get()
                        .getOrAwait()
                    for (doc in snapshot.documents) {
                        val user = UserEntity(
                            id = doc.id,
                            username = doc.getString("username") ?: "",
                            displayName = doc.getString("displayName") ?: "",
                            bio = doc.getString("bio") ?: "",
                            avatarUrl = doc.getString("avatarUrl") ?: "",
                            followersCount = doc.getLong("followersCount")?.toInt() ?: 0,
                            followingCount = doc.getLong("followingCount")?.toInt() ?: 0,
                            totalLikes = doc.getLong("totalLikes")?.toInt() ?: 0,
                            isFollowing = doc.getBoolean("isFollowing") ?: false,
                            isOnline = doc.getBoolean("isOnline") ?: false,
                            isTyping = doc.getBoolean("isTyping") ?: false,
                            coins = doc.getLong("coins")?.toInt() ?: 1000,
                            earnings = doc.getLong("earnings")?.toInt() ?: 0
                        )
                        vibeDao.insertUser(user)
                    }
                } catch (e: Exception) {
                    Log.e("VibeRepository", "Failed online search users: ${e.message}")
                }
            }
        }
        return vibeDao.searchUsers(query)
    }

    suspend fun toggleFollow(currentUserId: String, targetUserId: String) = withContext(Dispatchers.IO) {
        val currentUser = vibeDao.getUserById(currentUserId)
        val targetUser = vibeDao.getUserById(targetUserId)

        if (currentUser != null && targetUser != null) {
            val isFollowingNew = !targetUser.isFollowing
            val newFollowersCount = if (isFollowingNew) targetUser.followersCount + 1 else maxOf(0, targetUser.followersCount - 1)
            val newFollowingCount = if (isFollowingNew) currentUser.followingCount + 1 else maxOf(0, currentUser.followingCount - 1)

            vibeDao.updateUser(targetUser.copy(isFollowing = isFollowingNew, followersCount = newFollowersCount))
            vibeDao.updateUser(currentUser.copy(followingCount = newFollowingCount))

            // Create notification if followed
            if (isFollowingNew) {
                vibeDao.insertNotification(NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    title = "Pengikut Baru!",
                    description = "@${currentUser.username} mulai mengikuti Anda.",
                    type = "FOLLOW"
                ))
            }

            // Sync with Firestore if available
            runFirebaseOperation("Gagal menyinkronkan status mengikuti di server.") {
                firestore!!.collection("users").document(targetUserId).update("isFollowing", isFollowingNew, "followersCount", newFollowersCount).getOrAwait()
                firestore!!.collection("users").document(currentUserId).update("followingCount", newFollowingCount).getOrAwait()
            }
        }
    }

    // --- Videos ---
    fun getVideosFeed(): Flow<List<VideoEntity>> = vibeDao.getVideosFeed()
    fun getVideosByUserId(userId: String): Flow<List<VideoEntity>> = vibeDao.getVideosByUserId(userId)
    fun searchVideos(query: String): Flow<List<VideoEntity>> {
        if (isFirebaseAvailable && firestore != null && query.isNotBlank()) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val snapshot = firestore!!.collection("videos")
                        .orderBy("title")
                        .startAt(query)
                        .endAt(query + "\uf8ff")
                        .limit(20)
                        .get()
                        .getOrAwait()
                    for (doc in snapshot.documents) {
                        val video = VideoEntity(
                            id = doc.id,
                            userId = doc.getString("userId") ?: "",
                            username = doc.getString("username") ?: "",
                            userAvatarUrl = doc.getString("userAvatarUrl") ?: "",
                            title = doc.getString("title") ?: "",
                            musicTitle = doc.getString("musicTitle") ?: "",
                            videoUrl = doc.getString("videoUrl") ?: "",
                            thumbnailUrl = doc.getString("thumbnailUrl") ?: "",
                            likesCount = doc.getLong("likesCount")?.toInt() ?: 0,
                            commentsCount = doc.getLong("commentsCount")?.toInt() ?: 0,
                            sharesCount = doc.getLong("sharesCount")?.toInt() ?: 0,
                            isLiked = doc.getBoolean("isLiked") ?: false,
                            isSaved = doc.getBoolean("isSaved") ?: false,
                            hashtags = doc.getString("hashtags") ?: "",
                            timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                        )
                        vibeDao.insertVideo(video)
                    }
                } catch (e: Exception) {
                    Log.e("VibeRepository", "Failed online search videos: ${e.message}")
                }
            }
        }
        return vibeDao.searchVideos(query)
    }

    suspend fun refreshVideos() = withContext(Dispatchers.IO) {
        if (isFirebaseAvailable && firestore != null) {
            try {
                val snapshot = firestore!!.collection("videos")
                    .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .limit(50)
                    .get()
                    .getOrAwait()
                
                for (doc in snapshot.documents) {
                    val video = VideoEntity(
                        id = doc.id,
                        userId = doc.getString("userId") ?: "",
                        username = doc.getString("username") ?: "",
                        userAvatarUrl = doc.getString("userAvatarUrl") ?: "",
                        title = doc.getString("title") ?: "",
                        musicTitle = doc.getString("musicTitle") ?: "",
                        videoUrl = doc.getString("videoUrl") ?: "",
                        thumbnailUrl = doc.getString("thumbnailUrl") ?: "",
                        likesCount = doc.getLong("likesCount")?.toInt() ?: 0,
                        commentsCount = doc.getLong("commentsCount")?.toInt() ?: 0,
                        sharesCount = doc.getLong("sharesCount")?.toInt() ?: 0,
                        isLiked = doc.getBoolean("isLiked") ?: false,
                        isSaved = doc.getBoolean("isSaved") ?: false,
                        hashtags = doc.getString("hashtags") ?: "",
                        timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                    )
                    vibeDao.insertVideo(video)
                }
            } catch (e: java.lang.Exception) {
                val friendlyMsg = translateException(e, "Gagal memuat video terbaru dari server.")
                _errorFlow.emit(friendlyMsg)
                throw e
            }
        } else {
            // For offline fallback, simulate network delay for real look and feel
            kotlinx.coroutines.delay(1000)
        }
    }

    suspend fun insertVideo(video: VideoEntity) = withContext(Dispatchers.IO) {
        vibeDao.insertVideo(video)
        runFirebaseOperation("Gagal mengunggah video ke server.") {
            firestore!!.collection("videos").document(video.id).set(video).getOrAwait()
        }
    }

    suspend fun toggleLikeVideo(currentUserId: String, videoId: String) = withContext(Dispatchers.IO) {
        // Read video from local DB
        // Find if user already liked
        val videoFeed = getVideosFeed().firstOrNull() ?: return@withContext
        val video = videoFeed.find { it.id == videoId } ?: return@withContext

        val newIsLiked = !video.isLiked
        val newLikesCount = if (newIsLiked) video.likesCount + 1 else maxOf(0, video.likesCount - 1)

        val updatedVideo = video.copy(isLiked = newIsLiked, likesCount = newLikesCount)
        vibeDao.updateVideo(updatedVideo)

        // Adjust target user total likes
        val targetUser = vibeDao.getUserById(video.userId)
        if (targetUser != null) {
            val totalLikesNew = if (newIsLiked) targetUser.totalLikes + 1 else maxOf(0, targetUser.totalLikes - 1)
            vibeDao.updateUser(targetUser.copy(totalLikes = totalLikesNew))
        }

        // Add like notification
        if (newIsLiked && video.userId != currentUserId) {
            val currentUser = vibeDao.getUserById(currentUserId)
            vibeDao.insertNotification(NotificationEntity(
                id = UUID.randomUUID().toString(),
                title = "Video disukai",
                description = "@${currentUser?.username ?: "Seseorang"} menyukai video Anda: \"${video.title}\"",
                type = "LIKE"
            ))
        }

        runFirebaseOperation("Gagal menyukai video di server.") {
            firestore!!.collection("videos").document(videoId).set(updatedVideo).getOrAwait()
        }
    }

    suspend fun toggleSaveVideo(videoId: String) = withContext(Dispatchers.IO) {
        val videoFeed = getVideosFeed().firstOrNull() ?: return@withContext
        val video = videoFeed.find { it.id == videoId } ?: return@withContext
        vibeDao.updateVideo(video.copy(isSaved = !video.isSaved))
    }

    suspend fun deleteVideo(videoId: String) = withContext(Dispatchers.IO) {
        vibeDao.deleteVideoById(videoId)
        runFirebaseOperation("Gagal menghapus video dari server.") {
            firestore!!.collection("videos").document(videoId).delete().getOrAwait()
        }
    }

    // --- Comments ---
    fun getComments(videoId: String): Flow<List<CommentEntity>> = vibeDao.getCommentsByVideoId(videoId)
    fun getReplies(commentId: String): Flow<List<CommentEntity>> = vibeDao.getRepliesForComment(commentId)

    suspend fun addComment(videoId: String, userId: String, text: String, parentId: String? = null) = withContext(Dispatchers.IO) {
        val user = vibeDao.getUserById(userId) ?: return@withContext
        val comment = CommentEntity(
            id = UUID.randomUUID().toString(),
            videoId = videoId,
            userId = userId,
            username = user.username,
            userAvatarUrl = user.avatarUrl,
            text = text,
            parentId = parentId
        )
        vibeDao.insertComment(comment)

        // Increment comments count on Video
        val videoFeed = getVideosFeed().firstOrNull()
        val video = videoFeed?.find { it.id == videoId }
        if (video != null) {
            vibeDao.updateVideo(video.copy(commentsCount = video.commentsCount + 1))
        }

        // Add Notification
        if (video != null && video.userId != userId) {
            vibeDao.insertNotification(NotificationEntity(
                id = UUID.randomUUID().toString(),
                title = "Komentar Baru",
                description = "@${user.username} mengomentari video Anda: \"$text\"",
                type = "COMMENT"
            ))
        }

        runFirebaseOperation("Gagal mengirim komentar ke server.") {
            firestore!!.collection("comments").document(comment.id).set(comment).getOrAwait()
            if (video != null) {
                firestore!!.collection("videos").document(videoId).update("commentsCount", video.commentsCount + 1).getOrAwait()
            }
        }
    }

    suspend fun toggleLikeComment(commentId: String) = withContext(Dispatchers.IO) {
        val comment = vibeDao.getCommentById(commentId) ?: return@withContext
        val newIsLiked = !comment.isLiked
        val newLikesCount = if (newIsLiked) comment.likesCount + 1 else maxOf(0, comment.likesCount - 1)
        val updatedComment = comment.copy(isLiked = newIsLiked, likesCount = newLikesCount)
        vibeDao.updateComment(updatedComment)

        runFirebaseOperation("Gagal menyukai komentar di server.") {
            firestore!!.collection("comments").document(commentId).set(updatedComment).getOrAwait()
        }
    }

    // --- Chat ---
    fun getConversation(userA: String, userB: String): Flow<List<ChatMessageEntity>> = vibeDao.getConversationFlow(userA, userB)
    fun getRecentChats(userId: String): Flow<List<ChatMessageEntity>> = vibeDao.getRecentChatsFlow(userId)

    suspend fun sendChatMessage(senderId: String, receiverId: String, text: String, mediaUrl: String? = null, mediaType: String? = null) = withContext(Dispatchers.IO) {
        val message = ChatMessageEntity(
            id = UUID.randomUUID().toString(),
            senderId = senderId,
            receiverId = receiverId,
            text = text,
            mediaUrl = mediaUrl,
            mediaType = mediaType
        )
        vibeDao.insertChatMessage(message)

        runFirebaseOperation("Gagal mengirim pesan ke server.") {
            firestore!!.collection("chats").document(message.id).set(message).getOrAwait()
        }
    }

    suspend fun markChatsAsRead(userId: String, senderId: String) = withContext(Dispatchers.IO) {
        vibeDao.markChatAsRead(userId, senderId)
    }

    // --- Notifications ---
    fun getNotifications(): Flow<List<NotificationEntity>> = vibeDao.getNotificationsFlow()
    suspend fun markNotificationRead(id: String) = withContext(Dispatchers.IO) {
        vibeDao.markNotificationAsRead(id)
    }

    // --- Admin panel ---
    fun getAllReports(): Flow<List<ReportEntity>> = vibeDao.getAllReportsFlow()
    suspend fun createReport(contentId: String, contentType: String, titleOrUsername: String, reason: String) = withContext(Dispatchers.IO) {
        vibeDao.insertReport(ReportEntity(
            id = UUID.randomUUID().toString(),
            contentId = contentId,
            contentType = contentType,
            contentTitleOrUsername = titleOrUsername,
            reason = reason
        ))
    }

    suspend fun updateReportStatus(reportId: String, status: String) = withContext(Dispatchers.IO) {
        vibeDao.updateReportStatus(reportId, status)
    }

    suspend fun deleteReport(reportId: String) = withContext(Dispatchers.IO) {
        vibeDao.deleteReportById(reportId)
    }

    // --- Initial Seed ---
    private suspend fun seedInitialData() {
        // Check if database is already populated
        val existingUsers = vibeDao.getAllUsersFlow().firstOrNull()
        if (!existingUsers.isNullOrEmpty()) return

        Log.d("VibeRepository", "Seeding initial database content with TikTok-like premium templates.")

        // 1. Create demo users
        val user1 = UserEntity(
            id = "user_aura",
            username = "aurakartika",
            displayName = "Aura Kartika 🌸",
            bio = "Creative Director | Travel & lifestyle creator. Love making aesthetics short-form videos ✨",
            avatarUrl = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?auto=format&fit=crop&w=150&q=80",
            followersCount = 14200,
            followingCount = 198,
            totalLikes = 239000,
            isOnline = true
        )
        val user2 = UserEntity(
            id = "user_bobi",
            username = "bobisadventure",
            displayName = "Bobi Jajaki 🎒",
            bio = "Menjelajahi keindahan Indonesia satu kota dalam satu waktu 🏔️. Join my adventure!",
            avatarUrl = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?auto=format&fit=crop&w=150&q=80",
            followersCount = 8900,
            followingCount = 450,
            totalLikes = 94500,
            isOnline = false
        )
        val user3 = UserEntity(
            id = "user_cheffy",
            username = "cheffy_kurniawan",
            displayName = "Chef Kurniawan 🍳",
            bio = "Resep praktis bintang 5, dibuat sederhana untuk rumah Anda! Baru upload setiap hari Selasa & Jumat.",
            avatarUrl = "https://images.unsplash.com/photo-1539571696357-5a69c17a67c6?auto=format&fit=crop&w=150&q=80",
            followersCount = 45000,
            followingCount = 89,
            totalLikes = 712000,
            isOnline = true
        )

        vibeDao.insertUser(user1)
        vibeDao.insertUser(user2)
        vibeDao.insertUser(user3)

        // Current default user profile
        val defaultUser = UserEntity(
            id = "user_me",
            username = "vibes_creator",
            displayName = "VibeShort Creator ✨",
            bio = "Akun resmi saya di VibeShort. Suka konten estetik dan musik santai 🎧",
            avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=150&q=80",
            followersCount = 120,
            followingCount = 56,
            totalLikes = 840,
            isOnline = true
        )
        vibeDao.insertUser(defaultUser)

        // 2. Add short videos (TikTok-like covers with full screen landscape/portrait images simulating video playback elegantly)
        val video1 = VideoEntity(
            id = "vid_1",
            userId = "user_aura",
            username = "aurakartika",
            userAvatarUrl = user1.avatarUrl,
            title = "Pagi yang tenang di Ubud, Bali. Udara segar, hamparan sawah hijau, bener-bener tempat healing terbaik! 🌴💚 #healing #bali #travelvlog #ubud",
            musicTitle = "Aura Kartika - Chill Morning Beats",
            videoUrl = "https://assets.mixkit.co/videos/preview/mixkit-morning-fog-over-the-mountains-and-trees-42614-large.mp4",
            thumbnailUrl = "https://images.unsplash.com/photo-1537996194471-e657df975ab4?auto=format&fit=crop&w=800&q=80",
            likesCount = 3520,
            commentsCount = 42,
            sharesCount = 120,
            hashtags = "healing,bali,travelvlog,ubud"
        )

        val video2 = VideoEntity(
            id = "vid_2",
            userId = "user_bobi",
            username = "bobisadventure",
            userAvatarUrl = user2.avatarUrl,
            title = "Mendaki Gunung Prau pas golden hour! Anginnya dingin bgt tapi pemandangannya ga ada tandingannya! 🌅🏔️ Siapa yg mau kesini? #gunungprau #pendaki #indonesia #goldenhour",
            musicTitle = "Bobi Jajaki - Adventure awaits us",
            videoUrl = "https://assets.mixkit.co/videos/preview/mixkit-hands-holding-smartphone-taking-video-of-sunlight-on-mountains-43093-large.mp4",
            thumbnailUrl = "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?auto=format&fit=crop&w=800&q=80",
            likesCount = 1890,
            commentsCount = 19,
            sharesCount = 45,
            hashtags = "gunungprau,pendaki,indonesia,goldenhour"
        )

        val video3 = VideoEntity(
            id = "vid_3",
            userId = "user_cheffy",
            username = "cheffy_kurniawan",
            userAvatarUrl = user3.avatarUrl,
            title = "Resep Nasi Goreng Gila Level 10 ala Rumahan! Pedesnya nagih, bikinnya ga sampe 10 menit! Simpan resep ini guys 😋🔥 #resep #nasigoreng #kuliner #gila",
            musicTitle = "Chef Kurniawan - ASMR Cooking Vibes",
            videoUrl = "https://assets.mixkit.co/videos/preview/mixkit-vegetables-and-meat-sizzling-in-a-pan-40544-large.mp4",
            thumbnailUrl = "https://images.unsplash.com/photo-1512058564366-18510be2db19?auto=format&fit=crop&w=800&q=80",
            likesCount = 8900,
            commentsCount = 132,
            sharesCount = 650,
            hashtags = "resep,nasigoreng,kuliner,gila"
        )

        vibeDao.insertVideo(video1)
        vibeDao.insertVideo(video2)
        vibeDao.insertVideo(video3)

        // 3. Add initial comments
        vibeDao.insertComment(CommentEntity(
            id = "comm_1",
            videoId = "vid_1",
            userId = "user_bobi",
            username = "bobisadventure",
            userAvatarUrl = user2.avatarUrl,
            text = "Keren bgt kak! Spill villa tempat nginepnya dong 🙌",
            likesCount = 24
        ))
        vibeDao.insertComment(CommentEntity(
            id = "comm_2",
            videoId = "vid_1",
            userId = "user_cheffy",
            username = "cheffy_kurniawan",
            userAvatarUrl = user3.avatarUrl,
            text = "Jadi kangen Ubud, suasana paginya ga ada duanya.",
            likesCount = 15
        ))

        vibeDao.insertComment(CommentEntity(
            id = "comm_3",
            videoId = "vid_2",
            userId = "user_aura",
            username = "aurakartika",
            userAvatarUrl = user1.avatarUrl,
            text = "Bagus bgt dapet lautan awannya kak! Cuaca di atas bersahabat ya?",
            likesCount = 8
        ))

        // 4. Seed direct messages
        vibeDao.insertChatMessage(ChatMessageEntity(
            id = "msg_1",
            senderId = "user_aura",
            receiverId = "user_me",
            text = "Hai! Suka banget sama video transisi editan kamu. Kapan-kapan kolaborasi yuk!"
        ))
        vibeDao.insertChatMessage(ChatMessageEntity(
            id = "msg_2",
            senderId = "user_me",
            receiverId = "user_aura",
            text = "Wah halo kak Aura! Makasih banyak, seneng bgt dapet apresiasi dari kakak. Tentu saja mau banget kolaborasi!"
        ))
        vibeDao.insertChatMessage(ChatMessageEntity(
            id = "msg_3",
            senderId = "user_aura",
            receiverId = "user_me",
            text = "Keren! Nanti aku kabari ya kalau pas lagi di Jakarta. See you!"
        ))

        // 5. Seed notifications
        vibeDao.insertNotification(NotificationEntity(
            id = "not_1",
            title = "Pengikut Baru",
            description = "@aurakartika mulai mengikuti Anda.",
            type = "FOLLOW"
        ))
        vibeDao.insertNotification(NotificationEntity(
            id = "not_2",
            title = "Video disukai",
            description = "@bobisadventure menyukai video Anda: \"Editing cinematic transisi\"",
            type = "LIKE"
        ))

        // 6. Seed reports
        vibeDao.insertReport(ReportEntity(
            id = "rep_1",
            contentId = "vid_3",
            contentType = "VIDEO",
            contentTitleOrUsername = "Resep Nasi Goreng Gila Level 10",
            reason = "Spamming tagging / hashtags berlebihan"
        ))

        // 7. Seed Live Streaming Sessions
        val liveSession1 = LiveSessionEntity(
            id = "live_aura",
            hostId = "user_aura",
            hostUsername = "aurakartika",
            hostDisplayName = "Aura Kartika 🌸",
            hostAvatarUrl = user1.avatarUrl,
            title = "Morning Chit-Chat & Travel Q&A! ☕🌸",
            category = "Sembang",
            thumbnail = "https://images.unsplash.com/photo-1543269865-cbf427effbad?auto=format&fit=crop&w=800&q=80",
            streamUrl = "rtmp://mock-media-server.vibeshort/live/live_aura",
            status = "ACTIVE",
            viewersCount = 45,
            likesCount = 1250,
            isMicEnabled = true,
            isCameraEnabled = true,
            isCommentsEnabled = true,
            isFollowersOnly = false
        )

        val liveSession2 = LiveSessionEntity(
            id = "live_bobi",
            hostId = "user_bobi",
            hostUsername = "bobisadventure",
            hostDisplayName = "Bobi Jajaki 🎒",
            hostAvatarUrl = user2.avatarUrl,
            title = "Live Streaming Camp di Puncak! Dingin bgt guys 🌌🥶",
            category = "Petualangan",
            thumbnail = "https://images.unsplash.com/photo-1504280390367-361c6d9f38f4?auto=format&fit=crop&w=800&q=80",
            streamUrl = "rtmp://mock-media-server.vibeshort/live/live_bobi",
            status = "ACTIVE",
            viewersCount = 28,
            likesCount = 640,
            isMicEnabled = true,
            isCameraEnabled = true,
            isCommentsEnabled = true,
            isFollowersOnly = false
        )

        vibeDao.insertLiveSession(liveSession1)
        vibeDao.insertLiveSession(liveSession2)

        // Seed Live Chat Comments
        vibeDao.insertLiveComment(LiveCommentEntity(
            id = "lcomm_1",
            liveId = "live_aura",
            userId = "user_cheffy",
            username = "cheffy_kurniawan",
            userAvatarUrl = user3.avatarUrl,
            message = "Halo kak Aura! Kuliner favorit di Ubud apa aja nih?",
            isPinned = false
        ))
        vibeDao.insertLiveComment(LiveCommentEntity(
            id = "lcomm_2",
            liveId = "live_aura",
            userId = "user_me",
            username = "vibes_creator",
            userAvatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=150&q=80",
            message = "Suka banget setting tempat live-nya, asri dan estetik! 😍🍃",
            isPinned = true
        ))

        vibeDao.insertLiveComment(LiveCommentEntity(
            id = "lcomm_3",
            liveId = "live_bobi",
            userId = "user_aura",
            username = "aurakartika",
            userAvatarUrl = user1.avatarUrl,
            message = "Wah Bobi hati-hati ya di atas, anginnya kenceng bgt ga?",
            isPinned = false
        ))

        // Seed viewers
        vibeDao.insertLiveViewer(LiveViewerEntity(
            id = "user_cheffy_live_aura",
            liveId = "live_aura",
            userId = "user_cheffy",
            username = "cheffy_kurniawan",
            displayName = "Chef Kurniawan 🍳",
            avatarUrl = user3.avatarUrl
        ))
        vibeDao.insertLiveViewer(LiveViewerEntity(
            id = "user_me_live_aura",
            liveId = "live_aura",
            userId = "user_me",
            username = "vibes_creator",
            displayName = "VibeShort Creator ✨",
            avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=150&q=80"
        ))
    }

    // --- Live Streaming API Implementation ---
    fun getActiveLiveSessions(): Flow<List<LiveSessionEntity>> = vibeDao.getActiveLiveSessions()
    fun getLiveSessionsByHost(hostId: String): Flow<List<LiveSessionEntity>> = vibeDao.getLiveSessionsByHost(hostId)
    suspend fun getLiveSessionById(sessionId: String): LiveSessionEntity? = vibeDao.getLiveSessionById(sessionId)
    fun getLiveComments(liveId: String): Flow<List<LiveCommentEntity>> = vibeDao.getLiveComments(liveId)
    fun getLiveViewers(liveId: String): Flow<List<LiveViewerEntity>> = vibeDao.getLiveViewers(liveId)
    fun getLiveViewerCount(liveId: String): Flow<Int> = vibeDao.getLiveViewerCount(liveId)

    suspend fun createLiveSession(
        hostId: String,
        title: String,
        category: String,
        thumbnail: String,
        streamUrl: String,
        isCommentsEnabled: Boolean,
        isFollowersOnly: Boolean
    ): LiveSessionEntity = withContext(Dispatchers.IO) {
        val host = vibeDao.getUserById(hostId)
        val session = LiveSessionEntity(
            id = UUID.randomUUID().toString(),
            hostId = hostId,
            hostUsername = host?.username ?: "user_host",
            hostDisplayName = host?.displayName ?: "Host Live",
            hostAvatarUrl = host?.avatarUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=150&q=80",
            title = title,
            category = category,
            thumbnail = thumbnail.ifBlank { "https://images.unsplash.com/photo-1543269865-cbf427effbad?auto=format&fit=crop&w=800&q=80" },
            streamUrl = streamUrl.ifBlank { "rtmp://mock-media-server.vibeshort/live/${UUID.randomUUID().toString().take(6)}" },
            isCommentsEnabled = isCommentsEnabled,
            isFollowersOnly = isFollowersOnly,
            viewersCount = 1,
            likesCount = 0
        )
        vibeDao.insertLiveSession(session)
        joinLiveSession(session.id, hostId)
        session
    }

    suspend fun updateLiveSession(session: LiveSessionEntity) = withContext(Dispatchers.IO) {
        vibeDao.updateLiveSession(session)
    }

    suspend fun endLiveSession(sessionId: String) = withContext(Dispatchers.IO) {
        val session = vibeDao.getLiveSessionById(sessionId)
        if (session != null) {
            vibeDao.updateLiveSession(session.copy(status = "ENDED", endedAt = System.currentTimeMillis()))
            vibeDao.deleteLiveViewersForSession(sessionId)
        }
    }

    suspend fun addLiveComment(liveId: String, userId: String, message: String, isModerator: Boolean = false) = withContext(Dispatchers.IO) {
        val user = vibeDao.getUserById(userId)
        val comment = LiveCommentEntity(
            id = UUID.randomUUID().toString(),
            liveId = liveId,
            userId = userId,
            username = user?.username ?: "user_${userId.take(5)}",
            userAvatarUrl = user?.avatarUrl ?: "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?auto=format&fit=crop&w=150&q=80",
            message = message,
            isModerator = isModerator
        )
        vibeDao.insertLiveComment(comment)
    }

    suspend fun deleteLiveComment(commentId: String) = withContext(Dispatchers.IO) {
        vibeDao.deleteLiveCommentById(commentId)
    }

    suspend fun pinLiveComment(comment: LiveCommentEntity, isPinned: Boolean) = withContext(Dispatchers.IO) {
        vibeDao.updateLiveComment(comment.copy(isPinned = isPinned))
    }

    suspend fun sendLiveGift(liveId: String, senderId: String, receiverId: String, giftType: String, value: Int): Boolean = withContext(Dispatchers.IO) {
        val sender = vibeDao.getUserById(senderId) ?: return@withContext false
        val receiver = vibeDao.getUserById(receiverId) ?: return@withContext false

        if (sender.coins < value) {
            return@withContext false
        }

        // Deduct from sender, add to receiver
        vibeDao.updateUser(sender.copy(coins = sender.coins - value))
        vibeDao.updateUser(receiver.copy(earnings = receiver.earnings + value))

        val gift = LiveGiftEntity(
            id = UUID.randomUUID().toString(),
            senderId = senderId,
            senderUsername = sender.username,
            receiverId = receiverId,
            giftType = giftType,
            value = value
        )
        vibeDao.insertLiveGift(gift)

        // System comment in chat
        addLiveComment(liveId, senderId, "mengirim hadiah ${giftType.replace("_", " ")}! 🎁")

        // Boost live session likes
        vibeDao.getLiveSessionById(liveId)?.let { session ->
            vibeDao.updateLiveSession(session.copy(likesCount = session.likesCount + value * 10))
        }

        true
    }

    suspend fun joinLiveSession(liveId: String, userId: String) = withContext(Dispatchers.IO) {
        val user = vibeDao.getUserById(userId)
        val viewer = LiveViewerEntity(
            id = "${userId}_${liveId}",
            liveId = liveId,
            userId = userId,
            username = user?.username ?: "user_${userId.take(5)}",
            displayName = user?.displayName ?: "Penonton",
            avatarUrl = user?.avatarUrl ?: "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?auto=format&fit=crop&w=150&q=80",
            isModerator = userId == "user_me_mod"
        )
        vibeDao.insertLiveViewer(viewer)

        vibeDao.getLiveSessionById(liveId)?.let { session ->
            vibeDao.updateLiveSession(session.copy(viewersCount = session.viewersCount + 1))
        }

        addLiveComment(liveId, userId, "bergabung ke siaran langsung. 👋")
    }

    suspend fun leaveLiveSession(liveId: String, userId: String) = withContext(Dispatchers.IO) {
        vibeDao.deleteLiveViewerById("${userId}_${liveId}")

        vibeDao.getLiveSessionById(liveId)?.let { session ->
            vibeDao.updateLiveSession(session.copy(viewersCount = maxOf(0, session.viewersCount - 1)))
        }
    }
}

// Simple extension helper to mimic firebase await syntax for cleaner async code
suspend fun <T> com.google.android.gms.tasks.Task<T>.getOrAwait(): T = kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (task.isSuccessful) {
            continuation.resume(task.result, null)
        } else {
            continuation.resumeWith(Result.failure(task.exception ?: Exception("Firebase Task Failed")))
        }
    }
}
