package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val username: String,
    val displayName: String,
    val bio: String,
    val avatarUrl: String,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val totalLikes: Int = 0,
    val isFollowing: Boolean = false,
    val isOnline: Boolean = false,
    val isTyping: Boolean = false,
    val coins: Int = 1000, // starting gift coins balance
    val earnings: Int = 0 // total host coins received
)

@Entity(tableName = "videos")
data class VideoEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val username: String,
    val userAvatarUrl: String,
    val title: String,
    val musicTitle: String,
    val videoUrl: String,
    val thumbnailUrl: String,
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val sharesCount: Int = 0,
    val isLiked: Boolean = false,
    val isSaved: Boolean = false,
    val hashtags: String, // Comma separated hashtags
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "comments")
data class CommentEntity(
    @PrimaryKey val id: String,
    val videoId: String,
    val userId: String,
    val username: String,
    val userAvatarUrl: String,
    val text: String,
    val likesCount: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val isLiked: Boolean = false,
    val parentId: String? = null // For nested replies
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val senderId: String,
    val receiverId: String,
    val text: String,
    val mediaUrl: String? = null,
    val mediaType: String? = null, // "IMAGE", "VIDEO", or null
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val type: String, // "LIKE", "COMMENT", "FOLLOW", "MENTION"
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey val id: String,
    val contentId: String,
    val contentType: String, // "VIDEO" or "USER"
    val contentTitleOrUsername: String,
    val reason: String,
    val status: String = "PENDING", // "PENDING", "RESOLVED", "DELETED"
    val timestamp: Long = System.currentTimeMillis()
)
