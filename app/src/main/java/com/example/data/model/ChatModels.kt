package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "users")
data class User(
    @PrimaryKey val id: String,
    val phoneNumber: String,
    val displayName: String,
    val avatarUrl: String = "",
    val status: String = "Available",
    val joinedAt: Long = System.currentTimeMillis()
) : Serializable

@Entity(tableName = "conversations")
data class Conversation(
    @PrimaryKey val id: String,
    val title: String,
    val participantPhone: String,
    val participantAvatarUrl: String = "",
    val lastMessageText: String = "",
    val lastMessageTime: Long = System.currentTimeMillis(),
    val isGroup: Boolean = false,
    val unreadCount: Int = 0,
    val isTyping: Boolean = false
) : Serializable

@Entity(tableName = "messages")
data class Message(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "sent", // "sent", "delivered", "read"
    val isImage: Boolean = false,
    val imageUrl: String? = null,
    val isVoiceNote: Boolean = false,
    val voiceDurationSec: Int = 0,
    val reactions: String = "", // Comma-separated emojis e.g. "👍,❤️"
    val replyToId: String? = null,
    val replyToText: String? = null,
    val replyToSender: String? = null,
    val isEdited: Boolean = false,
    val isDeleted: Boolean = false
) : Serializable

@Entity(tableName = "statuses")
data class Status(
    @PrimaryKey val id: String,
    val senderId: String,
    val senderName: String,
    val mediaType: String, // "text", "image", "video"
    val mediaUrl: String = "",
    val textCaption: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val durationSec: Int = 5
) : Serializable

