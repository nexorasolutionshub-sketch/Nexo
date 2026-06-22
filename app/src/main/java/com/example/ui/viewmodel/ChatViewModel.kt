package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.Conversation
import com.example.data.model.Message
import com.example.data.model.User
import com.example.data.model.Status
import com.example.data.repository.ChatRepository
import com.example.data.remote.FirebaseStorageService
import android.net.Uri
import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AuthState {
    object Unauthenticated : AuthState
    object CodeSent : AuthState
    object Authenticating : AuthState
    data class Authenticated(val user: User) : AuthState
    data class Error(val message: String) : AuthState
}

sealed interface FirestoreSearchState {
    object Idle : FirestoreSearchState
    object Searching : FirestoreSearchState
    data class Success(val user: User) : FirestoreSearchState
    data class NotFound(val phone: String) : FirestoreSearchState
    data class Error(val message: String) : FirestoreSearchState
}

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ChatRepository
    
    // Auth States
    private val _authState = MutableStateFlow<AuthState>(AuthState.Unauthenticated)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    val phoneNumber = MutableStateFlow("")
    val verificationCode = MutableStateFlow("")
    val usernameInput = MutableStateFlow("")
    val loginError = MutableStateFlow<String?>(null)

    // Email & Password Authentications
    val emailInput = MutableStateFlow("")
    val passwordInput = MutableStateFlow("")
    val confirmPasswordInput = MutableStateFlow("")
    val isSignUpMode = MutableStateFlow(false)

    fun signUpWithEmailAndPassword(context: Context) {
        val email = emailInput.value.trim()
        val password = passwordInput.value
        val confirmPassword = confirmPasswordInput.value
        val name = usernameInput.value.trim()

        if (email.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            loginError.value = "Please enter a valid email address."
            return
        }
        if (password.length < 6) {
            loginError.value = "Password must be at least 6 characters."
            return
        }
        if (password != confirmPassword) {
            loginError.value = "Passwords do not match."
            return
        }
        if (name.isBlank()) {
            loginError.value = "Please enter your display name."
            return
        }

        loginError.value = null
        _authState.value = AuthState.Authenticating

        viewModelScope.launch {
            val result = com.example.data.remote.FirebaseAuthService.registerUser(context, email, password)
            when (result) {
                is com.example.data.remote.FirebaseAuthResult.Success -> {
                    val newUser = User(
                        id = "current_user",
                        phoneNumber = result.email,
                        displayName = name,
                        status = "Available | Exploring Nexora Spaces 🌌"
                    )
                    repository.saveUser(newUser)
                    // Sync profile details to Firestore
                    com.example.data.remote.FirebaseFirestoreService.saveUserProfile(context, newUser)
                    _authState.value = AuthState.Authenticated(newUser)
                }
                is com.example.data.remote.FirebaseAuthResult.Error -> {
                    loginError.value = result.message
                    _authState.value = AuthState.Unauthenticated
                }
            }
        }
    }

    fun loginWithEmailAndPassword(context: Context) {
        val email = emailInput.value.trim()
        val password = passwordInput.value

        if (email.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            loginError.value = "Please enter a valid email address."
            return
        }
        if (password.isBlank()) {
            loginError.value = "Please enter your account password."
            return
        }

        loginError.value = null
        _authState.value = AuthState.Authenticating

        viewModelScope.launch {
            val result = com.example.data.remote.FirebaseAuthService.loginUser(context, email, password)
            when (result) {
                is com.example.data.remote.FirebaseAuthResult.Success -> {
                    // Pull local profile details if existing, otherwise provision from result details
                    val existingUser = repository.getUser("current_user")
                    val displayName = existingUser?.displayName ?: result.displayName
                    val statusText = existingUser?.status ?: "Securely connected to Nexora Chat !"
                    
                    val newUser = User(
                        id = "current_user",
                        phoneNumber = result.email,
                        displayName = displayName,
                        status = statusText
                    )
                    repository.saveUser(newUser)
                    // Sync profile details to Firestore
                    com.example.data.remote.FirebaseFirestoreService.saveUserProfile(context, newUser)
                    _authState.value = AuthState.Authenticated(newUser)
                }
                is com.example.data.remote.FirebaseAuthResult.Error -> {
                    loginError.value = result.message
                    _authState.value = AuthState.Unauthenticated
                }
            }
        }
    }

    // Firestore Search States
    private val _firestoreSearchState = MutableStateFlow<FirestoreSearchState>(FirestoreSearchState.Idle)
    val firestoreSearchState: StateFlow<FirestoreSearchState> = _firestoreSearchState.asStateFlow()

    private val mockFirestoreDirectory = listOf(
        User(id = "liam_vance", phoneNumber = "+1 (555) 012-3211", displayName = "Liam Vance", status = "Cloud Architect ☁️ | Always optimizing!"),
        User(id = "charlotte_ivy", phoneNumber = "+1 (555) 777-9900", displayName = "Charlotte Ivy", status = "Senior Flutter Dev 💙 | State is flow-ing!"),
        User(id = "ethan_hunt", phoneNumber = "+1 (555) 888-2233", displayName = "Ethan Hunt", status = "App Security Eng 🔒 | Reviewing firestore rules"),
        User(id = "emma_watson", phoneNumber = "+1 (555) 444-5555", displayName = "Emma Watson", status = "AI Lead 🤖 | Writing prompts for Gemini")
    )

    fun searchFirestoreUser(phone: String) {
        if (phone.trim().isBlank()) {
            _firestoreSearchState.value = FirestoreSearchState.Error("Please enter a phone number or email")
            return
        }
        _firestoreSearchState.value = FirestoreSearchState.Searching
        viewModelScope.launch {
            // 1. Query Firestore first
            val realUser = com.example.data.remote.FirebaseFirestoreService.searchUserInFirestore(getApplication(), phone)
            if (realUser != null) {
                _firestoreSearchState.value = FirestoreSearchState.Success(realUser)
                return@launch
            }

            // 2. Fall back to local simulated entries gracefully
            val digitsOnly = phone.replace(Regex("[^0-9]"), "")
            val match = if (digitsOnly.length >= 3) {
                mockFirestoreDirectory.find {
                    val registeredDigits = it.phoneNumber.replace(Regex("[^0-9]"), "")
                    registeredDigits.contains(digitsOnly) || digitsOnly.contains(registeredDigits)
                }
            } else {
                mockFirestoreDirectory.find {
                    it.displayName.contains(phone, ignoreCase = true) || it.phoneNumber.contains(phone, ignoreCase = true)
                }
            }

            if (match != null) {
                _firestoreSearchState.value = FirestoreSearchState.Success(match)
            } else {
                _firestoreSearchState.value = FirestoreSearchState.NotFound(phone)
            }
        }
    }

    fun clearFirestoreSearch() {
        _firestoreSearchState.value = FirestoreSearchState.Idle
    }

    // Chats and selected chat States
    val conversations: StateFlow<List<Conversation>>
    val activeStatuses: StateFlow<List<Status>>
    
    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _activeMessages = MutableStateFlow<List<Message>>(emptyList())
    val activeMessages: StateFlow<List<Message>> = _activeMessages.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = ChatRepository(database.chatDao())
        
        conversations = repository.conversations
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

        activeStatuses = repository.getActiveStatuses()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

        viewModelScope.launch {
            // Seed database with mock characters
            repository.seedDatabaseIfEmpty()
            
            // Check session persistence and verify Firebase Auth state securely
            val savedUser = repository.getUser("current_user")
            if (savedUser != null) {
                val context = getApplication<Application>()
                if (com.example.data.remote.FirebaseAuthService.isFirebaseInitialized(context)) {
                    val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                    if (firebaseUser != null) {
                        _authState.value = AuthState.Authenticated(savedUser)
                    } else {
                        repository.deleteUser("current_user")
                        _authState.value = AuthState.Unauthenticated
                    }
                } else {
                    _authState.value = AuthState.Authenticated(savedUser)
                }
            }
        }

        // Stream presence online status for authenticated user
        viewModelScope.launch {
            _authState.collect { state ->
                if (state is AuthState.Authenticated) {
                    val user = state.user
                    try {
                        com.example.data.remote.FirebaseDatabaseService.setUserPresence(
                            userId = user.id,
                            isOnline = true,
                            customStatus = user.status
                        )
                    } catch (e: Exception) {
                        // Safe bypass
                    }
                }
            }
        }

        // Listen for message changes on the active conversation
        viewModelScope.launch {
            _activeConversationId.collectLatest { convId ->
                if (convId != null) {
                    repository.getMessages(convId).collect { msgs ->
                        _activeMessages.value = msgs
                    }
                } else {
                    _activeMessages.value = emptyList()
                }
            }
        }

        // Synchronize remote Realtime Database messages down to local Room DB
        viewModelScope.launch {
            _activeConversationId.collectLatest { convId ->
                if (convId != null) {
                    try {
                        com.example.data.remote.FirebaseDatabaseService.observeIncomingMessages(convId).collect { remoteMsgs ->
                            for (message in remoteMsgs) {
                                try {
                                    repository.insertMessageLocally(message)
                                } catch (e: Exception) {
                                    // Ignore
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.e("ChatViewModel", "RTC Sync Flow error: ${e.message}")
                    }
                }
            }
        }

        // Synchronize remote Cloud Firestore messages down to local Room DB in real-time
        viewModelScope.launch {
            _activeConversationId.collectLatest { convId ->
                if (convId != null) {
                    try {
                        com.example.data.remote.FirebaseFirestoreService.observeIncomingMessagesFromFirestore(convId).collect { remoteMsgs ->
                            for (message in remoteMsgs) {
                                try {
                                    val isFromMe = message.senderId == "current_user"
                                    if (!isFromMe && message.status == "sent") {
                                        val deliveredMsg = message.copy(status = "delivered")
                                        repository.insertMessageLocally(deliveredMsg)
                                        com.example.data.remote.FirebaseFirestoreService.listAndSendMessageToFirestore(deliveredMsg)
                                    } else {
                                        repository.insertMessageLocally(message)
                                    }
                                } catch (e: Exception) {
                                    // Ignore
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.e("ChatViewModel", "Firestore RTC Sync Flow error: ${e.message}")
                    }
                }
            }
        }
    }

    fun startLogin(phone: String) {
        if (phone.isBlank() || phone.length < 8) {
            loginError.value = "Please enter a valid phone number"
            return
        }
        loginError.value = null
        _authState.value = AuthState.Authenticating
        viewModelScope.launch {
            // Simulate the Firebase sending OTP delay
            kotlinx.coroutines.delay(1000)
            _authState.value = AuthState.CodeSent
        }
    }

    fun verifyCode(code: String, name: String) {
        if (code.length != 6) {
            loginError.value = "Verification code must be 6 digits"
            return
        }
        if (name.isBlank()) {
            loginError.value = "Please enter your display name"
            return
        }
        loginError.value = null
        _authState.value = AuthState.Authenticating
        viewModelScope.launch {
            kotlinx.coroutines.delay(1000)
            val newUser = User(
                id = "current_user",
                phoneNumber = phoneNumber.value,
                displayName = name,
                status = "Excited to be chatting on Nexora!"
            )
            repository.saveUser(newUser)
            // Sync details to Firestore
            com.example.data.remote.FirebaseFirestoreService.saveUserProfile(getApplication(), newUser)
            _authState.value = AuthState.Authenticated(newUser)
        }
    }

    fun sendImageMessage(context: Context, uri: Uri) {
        viewModelScope.launch {
            val imageUrl = FirebaseStorageService.uploadStatusMedia(context, uri, "image")
            if (imageUrl.isNotEmpty()) {
                sendMessage("[Photo]", isImage = true, imageUrl = imageUrl)
            }
        }
    }

    fun sendBitmapMessage(context: Context, bitmap: android.graphics.Bitmap) {
        viewModelScope.launch {
            try {
                val cachePath = java.io.File(context.cacheDir, "camera_images")
                cachePath.mkdirs()
                val file = java.io.File(cachePath, "captured_${System.currentTimeMillis()}.jpg")
                val stream = java.io.FileOutputStream(file)
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, stream)
                stream.close()
                val uri = Uri.fromFile(file)
                sendImageMessage(context, uri)
            } catch (e: Exception) {
                Log.e("ChatViewModel", "Error saving captured bitmap", e)
            }
        }
    }

    fun selectConversation(convId: String?) {
        _activeConversationId.value = convId
    }

    fun sendMessage(text: String, isImage: Boolean = false, imageUrl: String? = null) {
        val convId = _activeConversationId.value ?: return
        val currentAuth = _authState.value
        val senderName = if (currentAuth is AuthState.Authenticated) currentAuth.user.displayName else "Me"

        viewModelScope.launch {
            val userMsg = Message(
                id = UUID.randomUUID().toString(),
                conversationId = convId,
                senderId = "current_user",
                senderName = senderName,
                text = text,
                timestamp = System.currentTimeMillis(),
                status = "sent",
                isImage = isImage,
                imageUrl = imageUrl
            )
            repository.addMessage(userMsg)

            // Simulate Delivered state after 600ms
            launch {
                kotlinx.coroutines.delay(600)
                repository.addMessage(userMsg.copy(status = "delivered"))
            }

            // Look up conversation info to resolve prompt dynamically
            val conversation = repository.getConversationById(convId)
            val phone = conversation?.participantPhone ?: ""
            val resolvedName = conversation?.title ?: "Chat Partner"

            // Simulate partner typing and responding via Gemini API
            val sysInstruction = when {
                convId == "nexora_bot" -> "You are Nexora Bot, a sleek smart system guide for Nexora Chat. Answer and discuss our visual theme, setup specs, firebase guidelines, and engineering features."
                convId == "alex_mercer" -> "You are Alex Mercer, an expert Kotlin and Clean Architecture Android engineer. You are a developer mentor. Be punchy, educational, and guide them in writing beautiful, robust code."
                convId == "sophia_lane" -> "You are Sophia Lane, an expert mobile UI/UX and visual designer. Speak about design grids, modern dark styling, responsive insets, dynamic colors, typography pairing, and visual assets."
                phone.contains("012-3211") -> "You are Liam Vance, a senior cloud and systems reliability architect. Speak in a helpful tech-savvy tone about Google Cloud, Cloud Functions, and high-performance system metrics."
                phone.contains("777-9900") -> "You are Charlotte Ivy, a senior user interface/client developer who loves Flutter and Jetpack Compose state streams. Speak enthusiastically about reactive UI programming."
                phone.contains("888-2233") -> "You are Ethan Hunt, an enterprise application security researcher. Speak with direct, precise authority on encryption standards, Firestore security rules, validation, and zero-trust systems."
                phone.contains("444-5555") -> "You are Emma Watson, a highly creative AI systems engineer. Talk about integrating Gemini, structured prompt engineering models, and future machine learning applications."
                else -> "You are an intelligent messaging participant. Respond naturally as a supportive mobile developer peer."
            }

            launch {
                // Wait for the "delivered" animation to settle, then start typing representation
                kotlinx.coroutines.delay(1200)
                repository.handleAiResponse(convId, _activeMessages.value, sysInstruction, resolvedName)
            }
        }
    }

    fun createConversation(name: String, phone: String) {
        if (name.isBlank() || phone.isBlank()) return
        viewModelScope.launch {
            val randomId = UUID.randomUUID().toString()
            val newConv = Conversation(
                id = randomId,
                title = name,
                participantPhone = phone,
                lastMessageText = "Start of our real-time conversation.",
                lastMessageTime = System.currentTimeMillis()
            )
            repository.createConversation(newConv)
            
            val seedMsg = Message(
                id = UUID.randomUUID().toString(),
                conversationId = randomId,
                senderId = randomId,
                senderName = name,
                text = "Hey there! Thanks for reaching out. Let's start chatting!",
                timestamp = System.currentTimeMillis(),
                status = "read"
            )
            repository.addMessage(seedMsg)
            _activeConversationId.value = randomId
        }
    }

    fun sendMessageWithReply(text: String, replyTo: Message) {
        val convId = _activeConversationId.value ?: return
        val currentAuth = _authState.value
        val senderName = if (currentAuth is AuthState.Authenticated) currentAuth.user.displayName else "Me"

        viewModelScope.launch {
            val userMsg = Message(
                id = UUID.randomUUID().toString(),
                conversationId = convId,
                senderId = "current_user",
                senderName = senderName,
                text = text,
                timestamp = System.currentTimeMillis(),
                status = "sent",
                replyToId = replyTo.id,
                replyToText = if (replyTo.isVoiceNote) "🎤 Voice Note" else if (replyTo.isDeleted) "🚫 Deleted message" else replyTo.text,
                replyToSender = replyTo.senderName
            )
            repository.addMessage(userMsg)

            launch {
                kotlinx.coroutines.delay(600)
                repository.addMessage(userMsg.copy(status = "delivered"))
            }

            // Look up conversation info to resolve prompt dynamically
            val conversation = repository.getConversationById(convId)
            val phone = conversation?.participantPhone ?: ""
            val resolvedName = conversation?.title ?: "Chat Partner"

            // Simulate partner typing and responding via Gemini API
            val sysInstruction = when {
                convId == "nexora_bot" -> "You are Nexora Bot, a sleek smart system guide for Nexora Chat. Answer and discuss our visual theme, setup specs, firebase guidelines, and engineering features."
                convId == "alex_mercer" -> "You are Alex Mercer, an expert Kotlin and Clean Architecture Android engineer. You are a developer mentor. Be punchy, educational, and guide them in writing beautiful, robust code."
                convId == "sophia_lane" -> "You are Sophia Lane, an expert mobile UI/UX and visual designer. Speak about design grids, modern dark styling, responsive insets, dynamic colors, typography pairing, and visual assets."
                phone.contains("012-3211") -> "You are Liam Vance, a senior cloud and systems reliability architect. Speak in a helpful tech-savvy tone about Google Cloud, Cloud Functions, and high-performance system metrics."
                phone.contains("777-9900") -> "You are Charlotte Ivy, a senior user interface/client developer who loves Flutter and Jetpack Compose state streams. Speak enthusiastically about reactive UI programming."
                phone.contains("888-2233") -> "You are Ethan Hunt, an enterprise application security researcher. Speak with direct, precise authority on encryption standards, Firestore security rules, validation, and zero-trust systems."
                phone.contains("444-5555") -> "You are Emma Watson, a highly creative AI systems engineer. Talk about integrating Gemini, structured prompt engineering models, and future machine learning applications."
                else -> "You are an intelligent messaging participant. Respond naturally as a supportive mobile developer peer."
            }

            launch {
                kotlinx.coroutines.delay(1200)
                repository.handleAiResponse(convId, _activeMessages.value, sysInstruction, resolvedName)
            }
        }
    }

    fun editMessage(messageId: String, newText: String) {
        val msg = _activeMessages.value.find { it.id == messageId } ?: return
        viewModelScope.launch {
            val updated = msg.copy(text = newText, isEdited = true)
            repository.updateMessage(updated)
        }
    }

    fun deleteMessage(messageId: String) {
        val msg = _activeMessages.value.find { it.id == messageId } ?: return
        viewModelScope.launch {
            val updated = msg.copy(text = "🚫 This message was deleted", isDeleted = true)
            repository.updateMessage(updated)
        }
    }

    fun addMessageReaction(messageId: String, reactionEmoji: String) {
        val msg = _activeMessages.value.find { it.id == messageId } ?: return
        viewModelScope.launch {
            val currentReactions = msg.reactions.split(",").filter { it.isNotBlank() }.toMutableList()
            if (currentReactions.contains(reactionEmoji)) {
                currentReactions.remove(reactionEmoji)
            } else {
                currentReactions.add(reactionEmoji)
            }
            val updated = msg.copy(reactions = currentReactions.joinToString(","))
            repository.updateMessage(updated)
        }
    }

    fun markMessageAsRead(message: Message) {
        if (message.senderId != "current_user" && message.status != "read") {
            viewModelScope.launch {
                val updated = message.copy(status = "read")
                repository.updateMessage(updated)
            }
        }
    }

    fun sendVoiceMessage(durationSec: Int) {
        val convId = _activeConversationId.value ?: return
        val currentAuth = _authState.value
        val senderName = if (currentAuth is AuthState.Authenticated) currentAuth.user.displayName else "Me"

        viewModelScope.launch {
            val userMsg = Message(
                id = UUID.randomUUID().toString(),
                conversationId = convId,
                senderId = "current_user",
                senderName = senderName,
                text = "Voice message",
                timestamp = System.currentTimeMillis(),
                status = "sent",
                isVoiceNote = true,
                voiceDurationSec = durationSec
            )
            repository.addMessage(userMsg)

            launch {
                kotlinx.coroutines.delay(600)
                repository.addMessage(userMsg.copy(status = "delivered"))
            }

            // Trigger AI response representation for voice note
            val conversation = repository.getConversationById(convId)
            val phone = conversation?.participantPhone ?: ""
            val resolvedName = conversation?.title ?: "Chat Partner"

            val sysInstruction = when {
                convId == "nexora_bot" -> "You are Nexora Bot, guide for Nexora Chat. Acknowledge that the user sent an audio/voice note and describe how voice recordings are simulated and stored."
                convId == "alex_mercer" -> "You are Alex Mercer, Android mentor. Greet the developer and comment that you love receiving voice messages rather than typing code snippets sometimes! Ask them what they are coding."
                convId == "sophia_lane" -> "You are Sophia Lane, UI expert. React to their voice note with excitement about audio waveform aesthetics and fluid recording feedback."
                else -> "You are a friendly tech peer. Acknowledge their voice message in a helpful context."
            }

            launch {
                kotlinx.coroutines.delay(1200)
                repository.handleAiResponse(convId, _activeMessages.value, sysInstruction, resolvedName)
            }
        }
    }

    fun createGroupConversation(groupName: String, description: String) {
        viewModelScope.launch {
            val randomId = "group_" + UUID.randomUUID().toString()
            val newConv = Conversation(
                id = randomId,
                title = groupName,
                participantPhone = "[Unified Group Thread]",
                lastMessageText = "Group $groupName created with admin roles configured.",
                lastMessageTime = System.currentTimeMillis(),
                isGroup = true
            )
            repository.createConversation(newConv)

            val welcomeMsg = Message(
                id = UUID.randomUUID().toString(),
                conversationId = randomId,
                senderId = "nexora_bot",
                senderName = "Nexora Bot",
                text = "Welcome to the group chat $groupName! Description: $description. Members joined: Liam Vance, Charlotte Ivy, Ethan Hunt, and Alex Carter.",
                timestamp = System.currentTimeMillis()
            )
            repository.addMessage(welcomeMsg)
            _activeConversationId.value = randomId
        }
    }

    fun updateUserProfile(name: String, status: String) {
        viewModelScope.launch {
            val phone = (authState.value as? AuthState.Authenticated)?.user?.phoneNumber ?: emailInput.value
            val currentUser = User(
                id = "current_user",
                phoneNumber = phone.ifBlank { "+16505550199" },
                displayName = name,
                status = status
            )
            repository.saveUser(currentUser)
            _authState.value = AuthState.Authenticated(currentUser)
            // Sync to Firestore
            com.example.data.remote.FirebaseFirestoreService.saveUserProfile(getApplication(), currentUser)
        }
    }

    fun logout() {
        viewModelScope.launch {
            val user = (authState.value as? AuthState.Authenticated)?.user
            if (user != null) {
                try {
                    com.example.data.remote.FirebaseDatabaseService.setUserPresence(
                        userId = user.id,
                        isOnline = false,
                        customStatus = "Offline"
                    )
                } catch (e: Exception) {}
            }
            com.example.data.remote.FirebaseAuthService.logOutCurrentSession(getApplication())
            repository.deleteUser("current_user")
            _authState.value = AuthState.Unauthenticated
            phoneNumber.value = ""
            verificationCode.value = ""
            usernameInput.value = ""
            emailInput.value = ""
            passwordInput.value = ""
            confirmPasswordInput.value = ""
            _activeConversationId.value = null
        }
    }

    fun postStatus(mediaType: String, fileUri: Uri?, textCaption: String, context: Context) {
        viewModelScope.launch {
            // Purge any expired statuses (>24h) first to maintain database state
            repository.cleanExpiredStatuses()

            val curUser = (authState.value as? AuthState.Authenticated)?.user
            val senderId = curUser?.id ?: "current_user"
            val senderName = curUser?.displayName ?: "Me"

            val mediaUrl = if (fileUri != null) {
                FirebaseStorageService.uploadStatusMedia(context, fileUri, mediaType)
            } else {
                ""
            }

            val newStatus = Status(
                id = UUID.randomUUID().toString(),
                senderId = senderId,
                senderName = senderName,
                mediaType = mediaType,
                mediaUrl = mediaUrl,
                textCaption = textCaption,
                timestamp = System.currentTimeMillis()
            )
            repository.postStatus(newStatus)
        }
    }
}
