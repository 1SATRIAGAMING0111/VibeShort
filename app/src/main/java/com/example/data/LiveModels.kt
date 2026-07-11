package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "live_sessions")
data class LiveSessionEntity(
    @PrimaryKey val id: String,
    val hostId: String,
    val hostUsername: String,
    val hostDisplayName: String,
    val hostAvatarUrl: String,
    val title: String,
    val category: String = "Sembang", // e.g., "Gaming", "Musik", "Kuliner", "Edukasi", "Sembang"
    val thumbnail: String,
    val streamUrl: String,
    val status: String = "ACTIVE", // "ACTIVE", "ENDED"
    val viewersCount: Int = 0,
    val likesCount: Int = 0,
    val isMicEnabled: Boolean = true,
    val isCameraEnabled: Boolean = true,
    val isCommentsEnabled: Boolean = true,
    val isFollowersOnly: Boolean = false,
    val activeFilters: String = "None", // camera filter state
    val startedAt: Long = System.currentTimeMillis(),
    val endedAt: Long? = null
)

@Entity(tableName = "live_comments")
data class LiveCommentEntity(
    @PrimaryKey val id: String,
    val liveId: String,
    val userId: String,
    val username: String,
    val userAvatarUrl: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val isModerator: Boolean = false
)

@Entity(tableName = "live_gifts")
data class LiveGiftEntity(
    @PrimaryKey val id: String,
    val senderId: String,
    val senderUsername: String,
    val receiverId: String,
    val giftType: String, // "ROSE", "COFFEE", "CROWN", "SPORTS_CAR", "YACHT"
    val value: Int,       // cost in coins
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "live_viewers")
data class LiveViewerEntity(
    @PrimaryKey val id: String, // composite-like key user_id + "_" + live_id
    val liveId: String,
    val userId: String,
    val username: String,
    val displayName: String,
    val avatarUrl: String,
    val isModerator: Boolean = false,
    val joinedAt: Long = System.currentTimeMillis()
)
