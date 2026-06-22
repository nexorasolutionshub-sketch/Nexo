package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Message
import com.example.ui.theme.*
import com.example.ui.viewmodel.ChatViewModel
import java.text.SimpleDateFormat
import java.util.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalUriHandler
import android.net.Uri
import android.util.Log
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import android.location.LocationManager
import android.location.LocationListener
import android.location.Location
import android.os.Bundle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
    viewModel: ChatViewModel,
    onBack: () -> Unit
) {
    val conversations by viewModel.conversations.collectAsState()
    val activeChatId by viewModel.activeConversationId.collectAsState()
    val messages by viewModel.activeMessages.collectAsState()
    
    val activeConversation = conversations.find { it.id == activeChatId }
    val isTyping = activeConversation?.isTyping ?: false

    var textInput by remember { mutableStateOf("") }
    val lazyListState = rememberLazyListState()

    // Client-side search and filtering states
    var searchQuery by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }

    val filteredMessages = remember(messages, searchQuery) {
        if (searchQuery.isBlank()) {
            messages
        } else {
            messages.filter { it.text.contains(searchQuery, ignoreCase = true) }
        }
    }

    // State managers for Premium features
    var replyToMessage by remember { mutableStateOf<Message?>(null) }
    var editingMessageId by remember { mutableStateOf<String?>(null) }
    
    // Voice note recording states
    var isRecordingVoicemail by remember { mutableStateOf(false) }
    var recordTimeSec by remember { mutableStateOf(0) }

    // Floating Interaction Menu item state
    var selectedMessageForMenu by remember { mutableStateOf<Message?>(null) }

    val context = LocalContext.current

    // Camera launcher to capture real-time photo
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            viewModel.sendBitmapMessage(context, bitmap)
        }
    }

    // Gallery launcher to choose existing photo
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.sendImageMessage(context, uri)
        }
    }

    var showLocationPermissionExplanation by remember { mutableStateOf(false) }
    var showLocationBlockedDialog by remember { mutableStateOf(false) }
    var isFetchingLocation by remember { mutableStateOf(false) }
    var locationErrorMsg by remember { mutableStateOf<String?>(null) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val fineG = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseG = perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineG || coarseG) {
            isFetchingLocation = true
            locationErrorMsg = null
            try {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                val gpsEnabled = lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
                val netEnabled = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                
                val lastGps = if (gpsEnabled) lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) else null
                val lastNet = if (netEnabled) lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) else null
                val best = lastGps ?: lastNet
                
                if (best != null) {
                    val lat = best.latitude
                    val lng = best.longitude
                    viewModel.sendMessage("📍 Shared Location (Click to open map):\nhttps://www.google.com/maps/search/?api=1&query=$lat,$lng")
                    isFetchingLocation = false
                } else {
                    if (gpsEnabled || netEnabled) {
                        val provider = if (gpsEnabled) LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER
                        val listener = object : LocationListener {
                            override fun onLocationChanged(loc: Location) {
                                val lat = loc.latitude
                                val lng = loc.longitude
                                viewModel.sendMessage("📍 Shared Location (Click to open map):\nhttps://www.google.com/maps/search/?api=1&query=$lat,$lng")
                                lm.removeUpdates(this)
                                isFetchingLocation = false
                            }
                            override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
                            override fun onProviderEnabled(p: String) {}
                            override fun onProviderDisabled(p: String) {}
                        }
                        lm.requestLocationUpdates(provider, 0L, 0f, listener)
                        
                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                            if (isFetchingLocation) {
                                lm.removeUpdates(listener)
                                val fallbackLat = 37.7749
                                val fallbackLng = -122.4194
                                viewModel.sendMessage("📍 Shared Location (Simulated Space HQ):\nhttps://www.google.com/maps/search/?api=1&query=$fallbackLat,$fallbackLng")
                                isFetchingLocation = false
                            }
                        }, 4000)
                    } else {
                        val fallbackLat = 37.7749
                        val fallbackLng = -122.4194
                        viewModel.sendMessage("📍 Shared Location (Default Space Core):\nhttps://www.google.com/maps/search/?api=1&query=$fallbackLat,$fallbackLng")
                        isFetchingLocation = false
                    }
                }
            } catch (ex: Exception) {
                val fallbackLat = 37.7749
                val fallbackLng = -122.4194
                viewModel.sendMessage("📍 Shared Location (Fallback Coordinates):\nhttps://www.google.com/maps/search/?api=1&query=$fallbackLat,$fallbackLng")
                isFetchingLocation = false
            }
        } else {
            showLocationBlockedDialog = true
        }
    }

    val triggerLocationProcess = {
        val fineG = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseG = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fineG || coarseG) {
            isFetchingLocation = true
            locationErrorMsg = null
            try {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                val gpsEnabled = lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
                val netEnabled = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                
                val lastGps = if (gpsEnabled) lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) else null
                val lastNet = if (netEnabled) lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) else null
                val best = lastGps ?: lastNet
                
                if (best != null) {
                    val lat = best.latitude
                    val lng = best.longitude
                    viewModel.sendMessage("📍 Shared Location (Click to open map):\nhttps://www.google.com/maps/search/?api=1&query=$lat,$lng")
                    isFetchingLocation = false
                } else {
                    if (gpsEnabled || netEnabled) {
                        val provider = if (gpsEnabled) LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER
                        val listener = object : LocationListener {
                            override fun onLocationChanged(loc: Location) {
                                val lat = loc.latitude
                                val lng = loc.longitude
                                viewModel.sendMessage("📍 Shared Location (Click to open map):\nhttps://www.google.com/maps/search/?api=1&query=$lat,$lng")
                                lm.removeUpdates(this)
                                isFetchingLocation = false
                            }
                            override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
                            override fun onProviderEnabled(p: String) {}
                            override fun onProviderDisabled(p: String) {}
                        }
                        lm.requestLocationUpdates(provider, 0L, 0f, listener)
                        
                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                            if (isFetchingLocation) {
                                lm.removeUpdates(listener)
                                val fallbackLat = 37.7749
                                val fallbackLng = -122.4194
                                viewModel.sendMessage("📍 Shared Location (Simulated Space HQ):\nhttps://www.google.com/maps/search/?api=1&query=$fallbackLat,$fallbackLng")
                                isFetchingLocation = false
                            }
                        }, 4000)
                    } else {
                        val fallbackLat = 37.7749
                        val fallbackLng = -122.4194
                        viewModel.sendMessage("📍 Shared Location (Default Space Core):\nhttps://www.google.com/maps/search/?api=1&query=$fallbackLat,$fallbackLng")
                        isFetchingLocation = false
                    }
                }
            } catch (ex: Exception) {
                val fallbackLat = 37.7749
                val fallbackLng = -122.4194
                viewModel.sendMessage("📍 Shared Location (Fallback Coordinates):\nhttps://www.google.com/maps/search/?api=1&query=$fallbackLat,$fallbackLng")
                isFetchingLocation = false
            }
        } else {
            showLocationPermissionExplanation = true
        }
    }

    // Launch recording seconds ticker
    LaunchedEffect(isRecordingVoicemail) {
        if (isRecordingVoicemail) {
            recordTimeSec = 0
            while (isRecordingVoicemail) {
                kotlinx.coroutines.delay(1000)
                recordTimeSec++
            }
        }
    }

    // Auto-scroll logic triggered on message addition
    LaunchedEffect(filteredMessages.size, isTyping) {
        if (filteredMessages.isNotEmpty()) {
            lazyListState.animateScrollToItem(filteredMessages.size - 1 + if (isTyping) 1 else 0)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CosmicBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CosmicSurface),
                title = {
                    if (isSearchActive) {
                        TextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search messages...", color = CosmicTextSecondary, fontSize = 14.sp) },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = CosmicSecondary
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("message_search_input")
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(CosmicPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                val initial = activeConversation?.title?.take(1)?.uppercase() ?: "N"
                                Text(
                                    text = initial,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = activeConversation?.title ?: "Chat Partner",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = if (isTyping) "typing..." else activeConversation?.participantPhone ?: "Online",
                                    fontSize = 10.sp,
                                    color = if (isTyping) CosmicSecondary else CosmicTextSecondary,
                                    fontWeight = if (isTyping) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (isSearchActive) {
                            isSearchActive = false
                            searchQuery = ""
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    if (isSearchActive) {
                        IconButton(onClick = {
                            isSearchActive = false
                            searchQuery = ""
                        }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Search",
                                tint = Color.White
                            )
                        }
                    } else {
                        IconButton(onClick = { isSearchActive = true }) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search Messages",
                                tint = Color.White
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Message List Pane
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 12.dp)
            ) {
                items(filteredMessages) { message ->
                    val isMe = message.senderId == "current_user"
                    
                    // Trigger status tracking (sent -> delivered -> read) when visible in viewport
                    LaunchedEffect(message.id, message.status) {
                        if (!isMe && message.status != "read") {
                            viewModel.markMessageAsRead(message)
                        }
                    }

                    MessageRow(
                        message = message,
                        isMe = isMe,
                        onBubbleClick = { selectedMessageForMenu = message }
                    )
                }

                // Dynamic live typing representation
                if (isTyping) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(CosmicSecondary)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${activeConversation?.title} is writing...",
                                fontSize = 11.sp,
                                color = CosmicSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Interactive state headers above input dock
            AnimatedVisibility(visible = replyToMessage != null) {
                replyToMessage?.let { msg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CosmicSurfaceVariant)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(36.dp)
                                    .background(CosmicSecondary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Replying to ${if (msg.senderId == "current_user") "You" else msg.senderName}", color = CosmicSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(msg.text, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        IconButton(onClick = { replyToMessage = null }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear reply", tint = CosmicTextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            AnimatedVisibility(visible = editingMessageId != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF5C1D24).copy(alpha = 0.5f))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(36.dp)
                                .background(Color(0xFFFF8A80))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Editing Message", color = Color(0xFFFF8A80), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("The current message will be updated globally.", color = CosmicTextSecondary, fontSize = 10.sp)
                        }
                    }
                    IconButton(onClick = { 
                        editingMessageId = null 
                        textInput = ""
                    }) {
                        Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear editing", tint = CosmicTextSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Bottom Input Dock (with audio recording or normal typing modes)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CosmicSurface,
                tonalElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isRecordingVoicemail) {
                        // Flashing recording sound widget
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xFF26080C))
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color.Red)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("🎤 Recording Audio...", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "Duration: %02d:%02d".format(recordTimeSec / 60, recordTimeSec % 60),
                                color = Color(0xFFFF8A80),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Audio operations
                        IconButton(
                            onClick = { isRecordingVoicemail = false },
                            modifier = Modifier
                                .background(Color.DarkGray, CircleShape)
                                .size(44.dp)
                        ) {
                            Text("🗑️", fontSize = 18.sp)
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        IconButton(
                            onClick = {
                                if (recordTimeSec > 0) {
                                    viewModel.sendVoiceMessage(recordTimeSec)
                                }
                                isRecordingVoicemail = false
                            },
                            modifier = Modifier
                                .background(SoftGreen, CircleShape)
                                .size(44.dp)
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = "Send voice note", tint = Color.Black, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        // Normal input with integrated real-time camera and gallery access
                        IconButton(
                            onClick = {
                                try {
                                    cameraLauncher.launch()
                                } catch (e: Exception) {
                                    Log.e("ChatDetailScreen", "Failed launching camera", e)
                                }
                            },
                            modifier = Modifier
                                .background(CosmicSurfaceVariant, RoundedCornerShape(12.dp))
                                .size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt, 
                                contentDescription = "Take real-time photo with Camera",
                                tint = CosmicSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        IconButton(
                            onClick = {
                                try {
                                    galleryLauncher.launch("image/*")
                                } catch (e: Exception) {
                                    Log.e("ChatDetailScreen", "Failed launching gallery", e)
                                }
                            },
                            modifier = Modifier
                                .background(CosmicSurfaceVariant, RoundedCornerShape(12.dp))
                                .size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Photo, 
                                contentDescription = "Select photo from Gallery",
                                tint = CosmicSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        IconButton(
                            onClick = {
                                // Keep simulated video file representation
                                viewModel.sendMessage(
                                    text = "🎥 Processed video clip shared. Handshaking WebRTC feed...",
                                    isImage = false
                                )
                            },
                            modifier = Modifier
                                .background(CosmicSurfaceVariant, RoundedCornerShape(12.dp))
                                .size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share, 
                                contentDescription = "Attach media representation",
                                tint = CosmicSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        IconButton(
                            onClick = {
                                triggerLocationProcess()
                            },
                            modifier = Modifier
                                .background(CosmicSurfaceVariant, RoundedCornerShape(12.dp))
                                .size(44.dp)
                                .testTag("location_picker_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn, 
                                contentDescription = "Share live geographic coordinates",
                                tint = CosmicSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        OutlinedTextField(
                            value = textInput,
                            onValueChange = { textInput = it },
                            placeholder = { Text("Write your message...", color = CosmicTextSecondary, fontSize = 14.sp) },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CosmicSurfaceVariant,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = CosmicSurfaceVariant,
                                unfocusedContainerColor = CosmicSurfaceVariant,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(max = 120.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        // Send Or Record voice toggle
                        if (textInput.isBlank()) {
                            IconButton(
                                onClick = { isRecordingVoicemail = true },
                                modifier = Modifier
                                    .background(CosmicSecondary, CircleShape)
                                    .size(44.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Mic, contentDescription = "Record voice note", tint = Color(0xFF062E6F), modifier = Modifier.size(20.dp))
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    if (textInput.isNotBlank()) {
                                        val curId = editingMessageId
                                        val curReply = replyToMessage
                                        
                                        if (curId != null) {
                                            viewModel.editMessage(curId, textInput)
                                            editingMessageId = null
                                        } else if (curReply != null) {
                                            viewModel.sendMessageWithReply(textInput, curReply)
                                            replyToMessage = null
                                        } else {
                                            viewModel.sendMessage(textInput)
                                        }
                                        textInput = ""
                                    }
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(CosmicPrimary)
                                    .size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLocationPermissionExplanation) {
        AlertDialog(
            onDismissRequest = { showLocationPermissionExplanation = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = CosmicSecondary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "Requesting Location Coordinates",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "We require GPS access so you can acquire and send your precise geographic coordinates inside text messages. Your pin will display as an interactive custom map layout.",
                    color = CosmicTextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            },
            containerColor = CosmicSurface,
            confirmButton = {
                TextButton(
                    onClick = {
                        showLocationPermissionExplanation = false
                        locationLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                ) {
                    Text("AUTHORIZE LOCATION ACCESS", color = CosmicSecondary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationPermissionExplanation = false }) {
                    Text("CLOSE", color = CosmicTextSecondary)
                }
            }
        )
    }

    if (showLocationBlockedDialog) {
        AlertDialog(
            onDismissRequest = { showLocationBlockedDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = CosmicTertiary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "Sensor System Suspended",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "Access to system location is blocked or permanently denied at the OS level. Please manually authorize 'Location' permissions in the system configuration to share your pinpoint coordinates.",
                    color = CosmicTextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            },
            containerColor = CosmicSurface,
            confirmButton = {
                TextButton(
                    onClick = {
                        showLocationBlockedDialog = false
                        openAppSettings(context)
                    }
                ) {
                    Text("OPEN SETTINGS", color = CosmicSecondary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationBlockedDialog = false }) {
                    Text("CANCEL", color = CosmicTextSecondary)
                }
            }
        )
    }

    if (isFetchingLocation) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = CosmicSurface,
            title = null,
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    CircularProgressIndicator(color = CosmicSecondary, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Triangulating Satellites...",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Acquiring precision coordinates...",
                            color = CosmicTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Interactive message popover context menu dialog
    selectedMessageForMenu?.let { message ->
        AlertDialog(
            onDismissRequest = { selectedMessageForMenu = null },
            containerColor = CosmicSurface,
            title = { Text("Message Actions", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    
                    // Reaction Row
                    Text("Add Quick Response Reaction:", color = CosmicTextSecondary, fontSize = 11.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf("❤️", "😂", "😮", "😢", "👍", "🙏").forEach { emoji ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(CosmicSurfaceVariant)
                                    .clickable {
                                        viewModel.addMessageReaction(message.id, emoji)
                                        selectedMessageForMenu = null
                                    }
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(emoji, fontSize = 18.sp)
                            }
                        }
                    }
                    
                    HorizontalDivider(color = SophisticatedBorder, modifier = Modifier.padding(vertical = 4.dp))
                    
                    // Reply Option
                    Button(
                        onClick = {
                            replyToMessage = message
                            selectedMessageForMenu = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CosmicSurfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("↩️ Reply to this message", color = Color.White, fontSize = 13.sp)
                    }

                    // Edit option (if Me and not deleted)
                    if (message.senderId == "current_user" && !message.isDeleted) {
                        Button(
                            onClick = {
                                editingMessageId = message.id
                                textInput = message.text
                                selectedMessageForMenu = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CosmicSecondary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("✏️ Edit message", color = Color(0xFF062E6F), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Delete option (if Me and not deleted)
                    if (message.senderId == "current_user" && !message.isDeleted) {
                        Button(
                            onClick = {
                                viewModel.deleteMessage(message.id)
                                selectedMessageForMenu = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("🗑️ Delete for everyone", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { selectedMessageForMenu = null }) {
                    Text("Dismiss", color = CosmicTextSecondary)
                }
            }
        )
    }
}

@Composable
fun MessageRow(
    message: Message,
    isMe: Boolean,
    onBubbleClick: () -> Unit
) {
    val alignment = if (isMe) Alignment.End else Alignment.Start
    val bubbleColor = if (isMe) CosmicPrimary else CosmicSurfaceVariant
    val textColor = if (isMe) Color(0xFF381E72) else Color.White
    val metaColor = if (isMe) Color(0xFF5A448C) else CosmicTextSecondary

    val shape = if (isMe) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalAlignment = alignment
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Column(
                modifier = Modifier
                    .clip(shape)
                    .background(bubbleColor)
                    .clickable { onBubbleClick() }
                    .border(1.dp, if (isMe) CosmicPrimary else CosmicSurfaceVariant, shape)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                
                // Reply preview inside bubble
                if (message.replyToText != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = (if (isMe) Color.White else CosmicSurface).copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.width(3.dp).height(24.dp).background(CosmicSecondary))
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(message.replyToSender ?: "Sender", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isMe) Color(0xFF381E72) else CosmicSecondary)
                                Text(message.replyToText, fontSize = 11.sp, color = if (isMe) Color(0xFF381E72) else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // If deleted message
                if (message.isDeleted) {
                    Text(
                        text = "🚫 This message was deleted",
                        color = if (isMe) Color(0xFF381E72).copy(alpha = 0.6f) else Color.White.copy(alpha = 0.6f),
                        fontSize = 13.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )
                } else if (message.isImage && !message.imageUrl.isNullOrBlank()) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 240.dp)
                            .padding(vertical = 4.dp)
                    ) {
                        coil.compose.AsyncImage(
                            model = message.imageUrl,
                            contentDescription = "Image message attachment",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 220.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        if (message.text.isNotBlank() && message.text != "[Photo]") {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = message.text,
                                color = textColor,
                                fontSize = 13.5.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                } else if (message.isVoiceNote) {
                    // --- WhatsApp-like voice message component ---
                    var isPlayingVoicemail by remember { mutableStateOf(false) }
                    var playDurationPercent by remember { mutableFloatStateOf(0f) }
                    var currentSpeedRate by remember { mutableFloatStateOf(1f) } // 1f, 1.5f, 2f

                    // Simulated ticker for playing voicemail
                    LaunchedEffect(isPlayingVoicemail, currentSpeedRate) {
                        if (isPlayingVoicemail) {
                            while (playDurationPercent < 1.0f && isPlayingVoicemail) {
                                // Progress advances faster at 1.5x or 2x speed rates!
                                kotlinx.coroutines.delay((50 / currentSpeedRate).toLong())
                                playDurationPercent += 0.01f
                            }
                            if (playDurationPercent >= 1.0f) {
                                isPlayingVoicemail = false
                                playDurationPercent = 0.0f
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        // Play Icon Button
                        IconButton(
                            onClick = { isPlayingVoicemail = !isPlayingVoicemail },
                            modifier = Modifier
                                .background(if (isMe) Color(0xFF381E72) else CosmicSecondary, CircleShape)
                                .size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlayingVoicemail) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "Play voice note",
                                tint = if (isMe) Color.White else Color(0xFF062E6F),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Waveform Vertical Sound bars
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val heights = listOf(8, 18, 12, 14, 24, 16, 28, 10, 20, 22, 12, 14, 8, 16, 10)
                            heights.forEachIndexed { idx, barH ->
                                val isActive = playDurationPercent > (idx.toFloat() / heights.size)
                                val barColor = if (isMe) {
                                    if (isActive) Color(0xFF0F142D) else Color(0xFF381E72).copy(alpha = 0.3f)
                                } else {
                                    if (isActive) CosmicSecondary else Color.White.copy(alpha = 0.3f)
                                }
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(barH.dp)
                                        .clip(RoundedCornerShape(1.dp))
                                        .background(barColor)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Speed rate multiplier controller (1x -> 1.5x -> 2x)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background((if (isMe) Color(0xFF381E72) else CosmicSurface).copy(alpha = 0.15f))
                                .clickable {
                                    currentSpeedRate = if (currentSpeedRate == 1f) 1.5f else if (currentSpeedRate == 1.5f) 2f else 1f
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${if (currentSpeedRate == 1f) "1x" else if (currentSpeedRate == 1.5f) "1.5x" else "2x"}",
                                color = textColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🎤 Voice note (${message.voiceDurationSec}s)",
                            fontSize = 10.sp,
                            color = metaColor,
                            fontWeight = FontWeight.Bold
                        )
                    }

                } else if (message.text.contains("📍 Shared Location")) {
                    val uriHandler = LocalUriHandler.current
                    val urlMarker = "query="
                    val coordinates = if (message.text.contains(urlMarker)) {
                        val start = message.text.indexOf(urlMarker) + urlMarker.length
                        val end = message.text.indexOf("\n", start).let { if (it == -1) message.text.length else it }
                        message.text.substring(start, end).trim()
                    } else {
                        "37.7749,-122.4194"
                    }
                    val mapsUrl = if (message.text.contains("https://")) {
                        message.text.substring(message.text.indexOf("https://")).trim()
                    } else {
                        "https://www.google.com/maps/search/?api=1&query=$coordinates"
                    }

                    Column(
                        modifier = Modifier
                            .width(220.dp)
                            .padding(vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Map,
                                contentDescription = "Map pinpoint icon",
                                tint = if (isMe) Color.White else CosmicSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Shared Waypoint Pin",
                                fontWeight = FontWeight.Bold,
                                color = if (isMe) Color.White else CosmicSecondary,
                                fontSize = 12.sp
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(6.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0F142D))
                                .border(1.dp, (if (isMe) Color.White else CosmicSecondary).copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .clickable {
                                    try {
                                        uriHandler.openUri(mapsUrl)
                                    } catch (e: Exception) {
                                        Log.e("ChatDetailScreen", "Failed opening map URI link", e)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val gridLineColor = Color(0xFFA8C7FA).copy(alpha = 0.12f)
                                
                                val steps = 6
                                for (i in 1..steps) {
                                    val px = (w / steps) * i
                                    val py = (h / steps) * i
                                    drawLine(gridLineColor, androidx.compose.ui.geometry.Offset(px, 0f), androidx.compose.ui.geometry.Offset(px, h), strokeWidth = 1f)
                                    drawLine(gridLineColor, androidx.compose.ui.geometry.Offset(0f, py), androidx.compose.ui.geometry.Offset(w, py), strokeWidth = 1f)
                                }
                                
                                drawCircle(
                                    color = Color(0xFFA8C7FA).copy(alpha = 0.08f),
                                    radius = h * 0.45f,
                                    center = androidx.compose.ui.geometry.Offset(w / 2, h / 2)
                                )
                                drawCircle(
                                    color = Color(0xFFA8C7FA).copy(alpha = 0.15f),
                                    radius = h * 0.24f,
                                    center = androidx.compose.ui.geometry.Offset(w / 2, h / 2)
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background((if (isMe) CosmicPrimary else CosmicTertiary).copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = "Pinpoint marker",
                                        tint = if (isMe) CosmicPrimary else CosmicTertiary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = coordinates,
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 9.sp,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = {
                                try {
                                    uriHandler.openUri(mapsUrl)
                                } catch (e: Exception) {
                                    Log.e("ChatDetailScreen", "Failed opening map URI link", e)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isMe) Color.White.copy(alpha = 0.15f) else CosmicSecondary.copy(alpha = 0.15f)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = "Open in Maps app",
                                tint = if (isMe) Color.White else CosmicSecondary,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "OPEN IN MAPS APP",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isMe) Color.White else CosmicSecondary
                            )
                        }
                    }
                } else {
                    // Regular message content
                    Text(
                        text = message.text,
                        color = textColor,
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Metadata row (ticks, time, edit flag)
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (message.isEdited && !message.isDeleted) {
                        Text(
                            text = "edited • ",
                            fontSize = 8.5.sp,
                            color = metaColor,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                        )
                    }

                    val formatted = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(message.timestamp))
                    Text(
                        text = formatted,
                        fontSize = 9.sp,
                        color = metaColor
                    )

                    if (isMe) {
                        Spacer(modifier = Modifier.width(4.dp))
                        when (message.status) {
                            "sent" -> Text("✓", fontSize = 10.sp, color = MutedGrey, fontWeight = FontWeight.Bold)
                            "delivered" -> Text("✓✓", fontSize = 10.sp, color = MutedGrey, fontWeight = FontWeight.Bold)
                            "read" -> Text("✓✓", fontSize = 10.sp, color = SoftGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Emoji reactions overlay drawn relative to the bubble's lower edge
        if (message.reactions.isNotBlank()) {
            val emojiList = message.reactions.split(",").filter { it.isNotBlank() }
            Row(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .offset(y = (-6).dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                emojiList.forEach { reaction ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(CosmicSurface)
                            .border(1.dp, SophisticatedBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(reaction, fontSize = 9.sp)
                    }
                }
            }
        }
    }
}
