package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.data.model.User
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

object FirebaseFirestoreService {
    private const val TAG = "FirebaseFirestoreService"

    // Check if Firebase is initialized
    fun isFirebaseInitialized(context: Context): Boolean {
        return try {
            FirebaseApp.getInstance()
            true
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseApp is not initialized yet.")
            false
        }
    }

    // Save user profile to Firestore database
    suspend fun saveUserProfile(context: Context, user: User): Boolean = suspendCancellableCoroutine { continuation ->
        if (!isFirebaseInitialized(context)) {
            Log.i(TAG, "Offline mode - skipping Firestore profile save.")
            continuation.resume(true)
            return@suspendCancellableCoroutine
        }

        try {
            val db = FirebaseFirestore.getInstance()
            // Logged in user can be indexed by their real username/email/id
            // Let's store under their unique email/phone
            val docId = if (user.phoneNumber.isNotBlank()) user.phoneNumber else user.id
            
            val userMap = hashMapOf(
                "id" to user.id,
                "phoneNumber" to user.phoneNumber,
                "displayName" to user.displayName,
                "avatarUrl" to user.avatarUrl,
                "status" to user.status,
                "joinedAt" to user.joinedAt
            )

            db.collection("users")
                .document(docId)
                .set(userMap)
                .addOnSuccessListener {
                    Log.d(TAG, "Successfully synced profile to Firestore: $docId")
                    continuation.resume(true)
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Failed to sync profile to Firestore", e)
                    continuation.resume(false)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Firestore save error", e)
            continuation.resume(false)
        }
    }

    // Search for a user in Firestore by email or exact phone digits
    suspend fun searchUserInFirestore(context: Context, query: String): User? = suspendCancellableCoroutine { continuation ->
        if (!isFirebaseInitialized(context)) {
            Log.i(TAG, "Offline mode - cannot query real Firestore.")
            continuation.resume(null)
            return@suspendCancellableCoroutine
        }

        try {
            val db = FirebaseFirestore.getInstance()
            val cleanQuery = query.trim()

            // Try direct fetch from document ID first (which could be the email)
            db.collection("users")
                .document(cleanQuery)
                .get()
                .addOnSuccessListener { doc ->
                    if (doc.exists()) {
                        val user = User(
                            id = doc.getString("id") ?: "remote_user",
                            phoneNumber = doc.getString("phoneNumber") ?: cleanQuery,
                            displayName = doc.getString("displayName") ?: "Firebase Member",
                            avatarUrl = doc.getString("avatarUrl") ?: "",
                            status = doc.getString("status") ?: "Active in Nexora!",
                            joinedAt = doc.getLong("joinedAt") ?: System.currentTimeMillis()
                        )
                        continuation.resume(user)
                    } else {
                        // Let's perform a query on displayName or phoneNumber fields
                        db.collection("users")
                            .whereEqualTo("phoneNumber", cleanQuery)
                            .get()
                            .addOnSuccessListener { snapshots ->
                                if (!snapshots.isEmpty) {
                                    val doc2 = snapshots.documents[0]
                                    val user2 = User(
                                        id = doc2.getString("id") ?: "remote_user",
                                        phoneNumber = doc2.getString("phoneNumber") ?: cleanQuery,
                                        displayName = doc2.getString("displayName") ?: "Firebase Member",
                                        avatarUrl = doc2.getString("avatarUrl") ?: "",
                                        status = doc2.getString("status") ?: "Active in Nexora!",
                                        joinedAt = doc2.getLong("joinedAt") ?: System.currentTimeMillis()
                                    )
                                    continuation.resume(user2)
                                } else {
                                    // Try matching display name partially or email field
                                    db.collection("users")
                                        .whereEqualTo("displayName", cleanQuery)
                                        .get()
                                        .addOnSuccessListener { nameSnapshots ->
                                            if (!nameSnapshots.isEmpty) {
                                                val doc3 = nameSnapshots.documents[0]
                                                val user3 = User(
                                                    id = doc3.getString("id") ?: "remote_user",
                                                    phoneNumber = doc3.getString("phoneNumber") ?: cleanQuery,
                                                    displayName = doc3.getString("displayName") ?: "Firebase Member",
                                                    avatarUrl = doc3.getString("avatarUrl") ?: "",
                                                    status = doc3.getString("status") ?: "Active in Nexora!",
                                                    joinedAt = doc3.getLong("joinedAt") ?: System.currentTimeMillis()
                                                )
                                                continuation.resume(user3)
                                            } else {
                                                continuation.resume(null)
                                            }
                                        }
                                        .addOnFailureListener {
                                            continuation.resume(null)
                                        }
                                }
                            }
                            .addOnFailureListener {
                                continuation.resume(null)
                            }
                    }
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error executing Firestore fetch/query", e)
                    continuation.resume(null)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Firestore query building error", e)
            continuation.resume(null)
        }
    }
}
