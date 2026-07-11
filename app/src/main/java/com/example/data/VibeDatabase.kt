package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface VibeDao {
    // Users
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("SELECT * FROM users WHERE id = :userId")
    suspend fun getUserById(userId: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId")
    fun getUserByIdFlow(userId: String): Flow<UserEntity?>

    @Query("SELECT * FROM users")
    fun getAllUsersFlow(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE username LIKE '%' || :query || '%' OR displayName LIKE '%' || :query || '%'")
    fun searchUsers(query: String): Flow<List<UserEntity>>

    // Videos
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideo(video: VideoEntity)

    @Update
    suspend fun updateVideo(video: VideoEntity)

    @Query("SELECT * FROM videos ORDER BY timestamp DESC")
    fun getVideosFeed(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE userId = :userId ORDER BY timestamp DESC")
    fun getVideosByUserId(userId: String): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE hashtags LIKE '%' || :query || '%' OR title LIKE '%' || :query || '%'")
    fun searchVideos(query: String): Flow<List<VideoEntity>>

    @Query("DELETE FROM videos WHERE id = :videoId")
    suspend fun deleteVideoById(videoId: String)

    // Comments
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: CommentEntity)

    @Update
    suspend fun updateComment(comment: CommentEntity)

    @Query("SELECT * FROM comments WHERE videoId = :videoId AND parentId IS NULL ORDER BY timestamp ASC")
    fun getCommentsByVideoId(videoId: String): Flow<List<CommentEntity>>

    @Query("SELECT * FROM comments WHERE parentId = :parentId ORDER BY timestamp ASC")
    fun getRepliesForComment(parentId: String): Flow<List<CommentEntity>>

    @Query("SELECT * FROM comments WHERE id = :commentId")
    suspend fun getCommentById(commentId: String): CommentEntity?

    @Query("DELETE FROM comments WHERE id = :commentId")
    suspend fun deleteCommentById(commentId: String)

    // Chat
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity)

    @Query("""
        SELECT * FROM chat_messages 
        WHERE (senderId = :userA AND receiverId = :userB) 
           OR (senderId = :userB AND receiverId = :userA) 
        ORDER BY timestamp ASC
    """)
    fun getConversationFlow(userA: String, userB: String): Flow<List<ChatMessageEntity>>

    @Query("""
        SELECT * FROM chat_messages 
        WHERE id IN (
            SELECT MAX(id) FROM chat_messages 
            WHERE senderId = :userId OR receiverId = :userId 
            GROUP BY CASE WHEN senderId = :userId THEN receiverId ELSE senderId END
        )
        ORDER BY timestamp DESC
    """)
    fun getRecentChatsFlow(userId: String): Flow<List<ChatMessageEntity>>

    @Query("UPDATE chat_messages SET isRead = 1 WHERE receiverId = :userId AND senderId = :senderId")
    suspend fun markChatAsRead(userId: String, senderId: String)

    // Notifications
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("SELECT * FROM notifications ORDER BY timestamp DESC")
    fun getNotificationsFlow(): Flow<List<NotificationEntity>>

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :notificationId")
    suspend fun markNotificationAsRead(notificationId: String)

    // Reports
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: ReportEntity)

    @Query("SELECT * FROM reports ORDER BY timestamp DESC")
    fun getAllReportsFlow(): Flow<List<ReportEntity>>

    @Query("UPDATE reports SET status = :status WHERE id = :reportId")
    suspend fun updateReportStatus(reportId: String, status: String)

    @Query("DELETE FROM reports WHERE id = :reportId")
    suspend fun deleteReportById(reportId: String)

    // --- Live Streaming ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLiveSession(session: LiveSessionEntity)

    @Update
    suspend fun updateLiveSession(session: LiveSessionEntity)

    @Query("SELECT * FROM live_sessions WHERE id = :sessionId")
    suspend fun getLiveSessionById(sessionId: String): LiveSessionEntity?

    @Query("SELECT * FROM live_sessions WHERE status = 'ACTIVE' ORDER BY startedAt DESC")
    fun getActiveLiveSessions(): Flow<List<LiveSessionEntity>>

    @Query("SELECT * FROM live_sessions WHERE hostId = :hostId ORDER BY startedAt DESC")
    fun getLiveSessionsByHost(hostId: String): Flow<List<LiveSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLiveComment(comment: LiveCommentEntity)

    @Query("SELECT * FROM live_comments WHERE liveId = :liveId ORDER BY timestamp ASC")
    fun getLiveComments(liveId: String): Flow<List<LiveCommentEntity>>

    @Query("DELETE FROM live_comments WHERE id = :commentId")
    suspend fun deleteLiveCommentById(commentId: String)

    @Update
    suspend fun updateLiveComment(comment: LiveCommentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLiveGift(gift: LiveGiftEntity)

    @Query("SELECT * FROM live_gifts WHERE receiverId = :receiverId ORDER BY timestamp DESC")
    fun getLiveGiftsByReceiver(receiverId: String): Flow<List<LiveGiftEntity>>

    @Query("SELECT * FROM live_gifts ORDER BY timestamp DESC")
    fun getAllLiveGifts(): Flow<List<LiveGiftEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLiveViewer(viewer: LiveViewerEntity)

    @Query("DELETE FROM live_viewers WHERE id = :id")
    suspend fun deleteLiveViewerById(id: String)

    @Query("DELETE FROM live_viewers WHERE liveId = :liveId")
    suspend fun deleteLiveViewersForSession(liveId: String)

    @Query("SELECT * FROM live_viewers WHERE liveId = :liveId ORDER BY joinedAt ASC")
    fun getLiveViewers(liveId: String): Flow<List<LiveViewerEntity>>

    @Query("SELECT COUNT(*) FROM live_viewers WHERE liveId = :liveId")
    fun getLiveViewerCount(liveId: String): Flow<Int>
}

@Database(
    entities = [
        UserEntity::class,
        VideoEntity::class,
        CommentEntity::class,
        ChatMessageEntity::class,
        NotificationEntity::class,
        ReportEntity::class,
        LiveSessionEntity::class,
        LiveCommentEntity::class,
        LiveGiftEntity::class,
        LiveViewerEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class VibeDatabase : RoomDatabase() {
    abstract fun vibeDao(): VibeDao
}
