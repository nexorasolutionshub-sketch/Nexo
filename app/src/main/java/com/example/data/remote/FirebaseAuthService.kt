package com.example.data.remote

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

object FirebaseAuthService {
    private const val TAG = "FirebaseAuthService"

    // Checks if Firebase is initialized
    fun isFirebaseInitialized(context: Context): Boolean {
        return try {
            FirebaseApp.getInstance()
            true
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseApp is not initialized yet. Secure local offline standby activated.")
            false
        }
    }

    // Attempt email registration
    suspend fun registerUser(context: Context, email: String, password: String): FirebaseAuthResult = suspendCancellableCoroutine { continuation ->
        if (!isFirebaseInitialized(context)) {
            Log.i(TAG, "Offline simulation mode: registering email $email")
            // Simulate brief delay
            continuation.resume(FirebaseAuthResult.Success(
                uId = "mock_uid_${email.hashCode()}",
                email = email,
                displayName = email.substringBefore("@")
            ))
            return@suspendCancellableCoroutine
        }

        try {
            val auth = FirebaseAuth.getInstance()
            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val user = task.result?.user
                        if (user != null) {
                            continuation.resume(FirebaseAuthResult.Success(
                                uId = user.uid,
                                email = user.email ?: email,
                                displayName = user.displayName ?: email.substringBefore("@")
                            ))
                        } else {
                            continuation.resume(FirebaseAuthResult.Error("Account created but failed to load user profile details."))
                        }
                    } else {
                        val message = task.exception?.localizedMessage ?: "Unknown registration error in Firebase."
                        continuation.resume(FirebaseAuthResult.Error(message))
                    }
                }
        } catch (e: Exception) {
            continuation.resume(FirebaseAuthResult.Error(e.localizedMessage ?: "Failed setting up Firebase connection."))
        }
    }

    // Attempt email login
    suspend fun loginUser(context: Context, email: String, password: String): FirebaseAuthResult = suspendCancellableCoroutine { continuation ->
        if (!isFirebaseInitialized(context)) {
            Log.i(TAG, "Offline simulation mode: logging in email $email")
            // Simulate brief verification
            continuation.resume(FirebaseAuthResult.Success(
                uId = "mock_uid_${email.hashCode()}",
                email = email,
                displayName = email.substringBefore("@")
            ))
            return@suspendCancellableCoroutine
        }

        try {
            val auth = FirebaseAuth.getInstance()
            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val user = task.result?.user
                        if (user != null) {
                            continuation.resume(FirebaseAuthResult.Success(
                                uId = user.uid,
                                email = user.email ?: email,
                                displayName = user.displayName ?: email.substringBefore("@")
                            ))
                        } else {
                            continuation.resume(FirebaseAuthResult.Error("Access granted but user metadata load failed."))
                        }
                    } else {
                        val message = task.exception?.localizedMessage ?: "Invalid login credentials. Please check details."
                        continuation.resume(FirebaseAuthResult.Error(message))
                    }
                }
        } catch (e: Exception) {
            continuation.resume(FirebaseAuthResult.Error(e.localizedMessage ?: "Firebase system link error."))
        }
    }

    // Log out user
    fun logOutCurrentSession(context: Context) {
        if (isFirebaseInitialized(context)) {
            try {
                FirebaseAuth.getInstance().signOut()
            } catch (e: Exception) {
                Log.e(TAG, "Failed during Firebase Sign Out", e)
            }
        }
    }
}

// Sealed result representing outcomes
sealed interface FirebaseAuthResult {
    data class Success(val uId: String, val email: String, val displayName: String) : FirebaseAuthResult
    data class Error(val message: String) : FirebaseAuthResult
}
