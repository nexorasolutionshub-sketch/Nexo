package com.example.data.remote

import android.util.Log
import com.example.data.model.Message
import com.google.firebase.FirebaseApp
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

object FirebaseDatabaseService {
    private const val TAG = "FirebaseDatabaseService"
    private const val DATABASE_URL = "https://nexo-358ed-default-rtdb.firebaseio.com/"

    // Retrieve database instance if initialized
    fun getDatabaseInstance(): FirebaseDatabase? {
        return try {
            FirebaseApp.getInstance()
            FirebaseDatabase.getInstance(DATABASE_URL)
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseApp is not initialized or database connection failed: ${e.message}")
            try {
                // Return default instance as fallback if specified url fails
                FirebaseDatabase.getInstance()
            } catch (ex: Exception) {
                null
            }
        }
    }

    /**
     * Sync user presence to Realtime Database
     */
    fun setUserPresence(userId: String, isOnline: Boolean, customStatus: String = "") {
        val db = getDatabaseInstance() ?: return
        try {
            val presenceRef = db.getReference("presence").child(userId)
            val presenceMap = hashMapOf(
                "online" to isOnline,
                "status" to customStatus,
                "lastSeen" to System.currentTimeMillis()
            )
            presenceRef.setValue(presenceMap)
            if (isOnline) {
                // Configure disconnect listener to mark offline automatically when socket drops
                presenceRef.child("online").onDisconnect().setValue(false)
                presenceRef.child("lastSeen").onDisconnect().setValue(System.currentTimeMillis())
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update presence online status", e)
        }
    }

    /**
     * Listen for real-time presence values of a given contact
     */
    fun observeUserPresence(userId: String): Flow<Map<String, Any>?> = callbackFlow {
        val db = getDatabaseInstance()
        if (db == null) {
            trySend(null)
            close()
            return@callbackFlow
        }

        val presenceRef = db.getReference("presence").child(userId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                try {
                    val value = snapshot.value as? Map<String, Any>
                    trySend(value)
                } catch (e: Exception) {
                    trySend(null)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(null)
            }
        }

        presenceRef.addValueEventListener(listener)
        awaitClose { presenceRef.removeEventListener(listener) }
    }

    /**
     * Send message payload to the live Realtime Database node
     */
    suspend fun listAndSendMessage(message: Message): Boolean {
        val db = getDatabaseInstance() ?: return false
        return try {
            val msgMap = hashMapOf(
                "id" to message.id,
                "conversationId" to message.conversationId,
                "senderId" to message.senderId,
                "senderName" to message.senderName,
                "text" to message.text,
                "timestamp" to message.timestamp,
                "status" to message.status,
                "isImage" to message.isImage,
                "imageUrl" to message.imageUrl,
                "isVoiceNote" to message.isVoiceNote,
                "voiceDurationSec" to message.voiceDurationSec,
                "isDeleted" to message.isDeleted,
                "reactions" to message.reactions,
                "replyToId" to message.replyToId,
                "replyToText" to message.replyToText,
                "replyToSender" to message.replyToSender,
                "isEdited" to message.isEdited
            )
            
            // Push to conversations/{convId}/messages/{msgId}
            db.getReference("conversations")
                .child(message.conversationId)
                .child("messages")
                .child(message.id)
                .setValue(msgMap)
                .await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error pushing message to Realtime Database", e)
            false
        }
    }

    /**
     * Broadcast user typing status on the live Realtime Database node
     */
    fun updateLiveTyping(conversationId: String, userId: String, isTyping: Boolean) {
        val db = getDatabaseInstance() ?: return
        try {
            db.getReference("conversations")
                .child(conversationId)
                .child("typing")
                .child(userId)
                .setValue(isTyping)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync live typing status", e)
        }
    }

    /**
     * Observe typing status of other participants in a given chat conversation
     */
    fun observeLiveTyping(conversationId: String, currentUserId: String): Flow<Boolean> = callbackFlow {
        val db = getDatabaseInstance()
        if (db == null) {
            trySend(false)
            close()
            return@callbackFlow
        }

        val typingRef = db.getReference("conversations").child(conversationId).child("typing")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                var isAnyOtherTyping = false
                try {
                    for (child in snapshot.children) {
                        if (child.key != currentUserId && child.value == true) {
                            isAnyOtherTyping = true
                            break
                        }
                    }
                } catch (e: Exception) {
                    // Ignore
                }
                trySend(isAnyOtherTyping)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(false)
            }
        }

        typingRef.addValueEventListener(listener)
        awaitClose { typingRef.removeEventListener(listener) }
    }

    /**
     * Listen in real-time to incoming messages for a conversation
     */
    fun observeIncomingMessages(conversationId: String): Flow<List<Message>> = callbackFlow {
        val db = getDatabaseInstance()
        if (db == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val messagesRef = db.getReference("conversations")
            .child(conversationId)
            .child("messages")

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val messagesList = mutableListOf<Message>()
                try {
                    for (child in snapshot.children) {
                        val id = child.child("id").getValue(String::class.java) ?: child.key ?: ""
                        val text = child.child("text").getValue(String::class.java) ?: ""
                        val conversationIdVal = child.child("conversationId").getValue(String::class.java) ?: conversationId
                        val senderId = child.child("senderId").getValue(String::class.java) ?: ""
                        val senderName = child.child("senderName").getValue(String::class.java) ?: ""
                        val timestamp = child.child("timestamp").getValue(Long::class.java) ?: System.currentTimeMillis()
                        val status = child.child("status").getValue(String::class.java) ?: "sent"
                        val isImage = child.child("isImage").getValue(Boolean::class.java) ?: false
                        val imageUrl = child.child("imageUrl").getValue(String::class.java) ?: ""
                        val isVoiceNote = child.child("isVoiceNote").getValue(Boolean::class.java) ?: false
                        val voiceDurationSec = child.child("voiceDurationSec").getValue(Int::class.java) ?: 0
                        val isDeleted = child.child("isDeleted").getValue(Boolean::class.java) ?: false
                        val reactions = child.child("reactions").getValue(String::class.java) ?: ""
                        val replyToId = child.child("replyToId").getValue(String::class.java)
                        val replyToText = child.child("replyToText").getValue(String::class.java)
                        val replyToSender = child.child("replyToSender").getValue(String::class.java)
                        val isEdited = child.child("isEdited").getValue(Boolean::class.java) ?: false

                        messagesList.add(
                            Message(
                                id = id,
                                conversationId = conversationIdVal,
                                senderId = senderId,
                                senderName = senderName,
                                text = text,
                                timestamp = timestamp,
                                status = status,
                                isImage = isImage,
                                imageUrl = imageUrl,
                                isVoiceNote = isVoiceNote,
                                voiceDurationSec = voiceDurationSec,
                                isDeleted = isDeleted,
                                reactions = reactions,
                                replyToId = replyToId,
                                replyToText = replyToText,
                                replyToSender = replyToSender,
                                isEdited = isEdited
                            )
                        )
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error mapping dynamic snap to model list", e)
                }
                trySend(messagesList.sortedBy { it.timestamp })
            }

            override fun onCancelled(error: DatabaseError) {
                // Log and bypass
            }
        }

        messagesRef.addValueEventListener(listener)
        awaitClose { messagesRef.removeEventListener(listener) }
    }
}
