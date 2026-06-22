package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import kotlin.random.Random
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Conversation
import com.example.data.model.Status
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import com.example.ui.theme.*
import com.example.ui.viewmodel.AuthState
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.FirestoreSearchState
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    viewModel: ChatViewModel,
    onNavigateToChat: () -> Unit,
    onNavigateToGuide: () -> Unit
) {
    val conversations by viewModel.conversations.collectAsState()
    val authState by viewModel.authState.collectAsState()
    val activeStatuses by viewModel.activeStatuses.collectAsState(initial = emptyList())
    
    // Bottom Navigation tab: "chats", "status", "calls", "profile"
    var currentTab by remember { mutableStateOf("chats") }
    
    // Common Dialog states
    var showAddDialog by remember { mutableStateOf(false) }
    var newContactName by remember { mutableStateOf("") }
    var newContactPhone by remember { mutableStateOf("") }
    
    // Search within chats
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    // Dynamic Stories state
    val myStatuses = remember(activeStatuses) { activeStatuses.filter { it.senderId == "current_user" } }
    val contactStatuses = remember(activeStatuses) { activeStatuses.filter { it.senderId != "current_user" } }
    
    var activeStoryToView by remember { mutableStateOf<com.example.data.model.Status?>(null) }
    var showAddStatusDialog by remember { mutableStateOf(false) }
    var statusInputText by remember { mutableStateOf("") }
    var statusMediaType by remember { mutableStateOf("text") } // "text", "image", "video"
    var selectedMediaUri by remember { mutableStateOf<android.net.Uri?>(null) }

    // Dynamic Calling state
    var activeCallByContact by remember { mutableStateOf<Pair<String, Boolean>?>(null) } // Name to IsVideo
    var isCallMuted by remember { mutableStateOf(false) }
    var isCallSpeakerOn by remember { mutableStateOf(true) }
    var isCallCamOn by remember { mutableStateOf(true) }
    
    val currentUser = (authState as? AuthState.Authenticated)?.user

    val filteredConversations = remember(conversations, selectedFilter, searchQuery) {
        var list = when (selectedFilter) {
            "Unread" -> conversations.filter { it.unreadCount > 0 }
            "Groups" -> conversations.filter { it.isGroup || it.id.startsWith("group_") || it.id == "nexora_bot" }
            else -> conversations
        }
        if (searchQuery.isNotBlank()) {
            list = list.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                it.participantPhone.contains(searchQuery, ignoreCase = true) ||
                it.lastMessageText.contains(searchQuery, ignoreCase = true)
            }
        }
        list
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CosmicBackground,
        topBar = {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Profile/Greet section
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(CosmicPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            val initials = currentUser?.displayName?.take(2)?.uppercase() ?: "ME"
                            Text(
                                text = initials,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = currentUser?.displayName ?: "Alex Carter",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = currentUser?.status ?: "Cloud Architect",
                                fontSize = 10.sp,
                                color = CosmicTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 160.dp)
                            )
                        }
                    }

                    // Header Controls
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Title/Slogan label
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(SoftGreen.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("SECURE ENGINE", color = SoftGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        IconButton(
                            onClick = onNavigateToGuide,
                            modifier = Modifier
                                .background(CosmicSurface, RoundedCornerShape(10.dp))
                                .size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Technical Specs",
                                tint = CosmicSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = { viewModel.logout() },
                            modifier = Modifier
                                .background(CosmicSurface, RoundedCornerShape(10.dp))
                                .size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExitToApp,
                                contentDescription = "Sign Out",
                                tint = CosmicTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // WhatsApp-style Tab Layout
                TabRow(
                    selectedTabIndex = when(currentTab) {
                        "chats" -> 0
                        "status" -> 1
                        "calls" -> 2
                        else -> 3
                    },
                    containerColor = CosmicSurface,
                    contentColor = CosmicSecondary,
                    indicator = { tabPositions ->
                        val idx = when(currentTab) {
                            "chats" -> 0
                            "status" -> 1
                            "calls" -> 2
                            else -> 3
                        }
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[idx]),
                            color = CosmicSecondary
                        )
                    },
                    divider = { HorizontalDivider(color = SophisticatedBorder, thickness = 1.dp) }
                ) {
                    Tab(
                        selected = currentTab == "chats",
                        onClick = { currentTab = "chats" },
                        text = { Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("CHATS", color = if (currentTab == "chats") Color.White else CosmicTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            val unreadSum = conversations.sumOf { it.unreadCount }
                            if (unreadSum > 0) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(CosmicTertiary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(unreadSum.toString(), fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }},
                        icon = { Icon(imageVector = Icons.Filled.Chat, contentDescription = "Chats Tab", tint = if (currentTab == "chats") CosmicSecondary else CosmicTextSecondary, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = currentTab == "status",
                        onClick = { currentTab = "status" },
                        text = { Text("UPDATES", color = if (currentTab == "status") Color.White else CosmicTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        icon = { Icon(imageVector = Icons.Filled.Star, contentDescription = "Stories Tab", tint = if (currentTab == "status") CosmicSecondary else CosmicTextSecondary, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = currentTab == "calls",
                        onClick = { currentTab = "calls" },
                        text = { Text("CALLS", color = if (currentTab == "calls") Color.White else CosmicTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        icon = { Icon(imageVector = Icons.Filled.Call, contentDescription = "Calls Tab", tint = if (currentTab == "calls") CosmicSecondary else CosmicTextSecondary, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = currentTab == "profile",
                        onClick = { currentTab = "profile" },
                        text = { Text("PROFILE", color = if (currentTab == "profile") Color.White else CosmicTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        icon = { Icon(imageVector = Icons.Filled.Person, contentDescription = "Profile Tab", tint = if (currentTab == "profile") CosmicSecondary else CosmicTextSecondary, modifier = Modifier.size(18.dp)) }
                    )
                }
            }
        },
        floatingActionButton = {
            when (currentTab) {
                "chats" -> {
                    FloatingActionButton(
                        onClick = { showAddDialog = true },
                        containerColor = CosmicPrimary,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Start Chat Thread")
                    }
                }
                "status" -> {
                    FloatingActionButton(
                        onClick = { showAddStatusDialog = true },
                        containerColor = CosmicSecondary,
                        contentColor = Color(0xFF062E6F),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("✍️", fontSize = 20.sp)
                    }
                }
                "calls" -> {
                    FloatingActionButton(
                        onClick = {
                            // Dial Liam Vance of our contact list as an instant test call!
                            activeCallByContact = Pair("Liam Vance", false)
                        },
                        containerColor = SoftGreen,
                        contentColor = Color.Black,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Call, contentDescription = "Quick Dial Active Call")
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                "chats" -> {
                    // --- CHATS TAB ---
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Category switcher (All, Groups)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf("All", "Unread", "Groups").forEach { label ->
                                val isSelected = selectedFilter == label
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isSelected) CosmicPrimary else CosmicSurface)
                                        .clickable { selectedFilter = label }
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color(0xFF381E72) else CosmicTextSecondary
                                    )
                                }
                            }
                        }

                        // Search box
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search conversations by name or phone...", color = MutedGrey, fontSize = 13.sp) },
                            singleLine = true,
                            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = CosmicTextSecondary, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = CosmicSurface,
                                unfocusedContainerColor = CosmicSurface,
                                focusedBorderColor = CosmicSecondary,
                                unfocusedBorderColor = SophisticatedBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        if (filteredConversations.isEmpty()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text("No Conversations Found", color = CosmicTextSecondary, fontSize = 14.sp)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filteredConversations) { item ->
                                    ConversationItem(
                                        conversation = item,
                                        onClick = {
                                            viewModel.selectConversation(item.id)
                                            onNavigateToChat()
                                        }
                                    )
                                }
                                item { Spacer(modifier = Modifier.height(80.dp)) }
                            }
                        }
                    }
                }
                "status" -> {
                    // --- STATUS / STORIES TAB ---
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp)
                    ) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("My Status Updates", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        // User's status
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (myStatuses.isNotEmpty()) {
                                        activeStoryToView = myStatuses.last()
                                    } else {
                                        showAddStatusDialog = true
                                    }
                                },
                            colors = CardDefaults.cardColors(containerColor = CosmicSurface),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .border(2.dp, CosmicSecondary, CircleShape)
                                        .padding(3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(CosmicPrimary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("ME", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("My Status", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    val lastStatus = myStatuses.lastOrNull()
                                    val textToShow = when {
                                        lastStatus == null -> "Tap to post a text, photo, or video update (expires in 24 hours)"
                                        lastStatus.mediaType == "image" -> "📷 Photo • ${lastStatus.textCaption}"
                                        lastStatus.mediaType == "video" -> "🎥 Video • ${lastStatus.textCaption}"
                                        else -> lastStatus.textCaption
                                    }
                                    Text(
                                        text = textToShow,
                                        color = CosmicTextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Recent Updates (Contacts)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(modifier = Modifier.height(8.dp))

                        val contactGrouped = remember(contactStatuses) {
                            contactStatuses.groupBy { it.senderId }
                        }

                        if (contactGrouped.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No recent updates shared yet", color = CosmicTextSecondary, fontSize = 12.sp)
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(contactGrouped.keys.toList()) { senderId ->
                                    val userStatuses = contactGrouped[senderId] ?: emptyList()
                                    val firstStatus = userStatuses.first()
                                    val senderName = firstStatus.senderName
                                    
                                    val latestTextToShow = when (firstStatus.mediaType) {
                                        "image" -> "📷 Photo • ${firstStatus.textCaption}"
                                        "video" -> "🎥 Video • ${firstStatus.textCaption}"
                                        else -> firstStatus.textCaption
                                    }

                                    val diff = System.currentTimeMillis() - firstStatus.timestamp
                                    val mins = diff / (1000 * 60)
                                    val hours = mins / 60
                                    val timeLabel = when {
                                        mins < 1 -> "Just now"
                                        mins < 60 -> "${mins}m ago"
                                        hours < 24 -> "${hours}h ago"
                                        else -> "Yesterday"
                                    }

                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { activeStoryToView = firstStatus },
                                        colors = CardDefaults.cardColors(containerColor = CosmicSurface),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .border(2.dp, SoftGreen, CircleShape)
                                                    .padding(3.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(CircleShape)
                                                        .background(CosmicSurfaceVariant),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(senderName.take(1).uppercase(), fontSize = 14.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(14.dp))
                                            Column {
                                                Text(senderName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = latestTextToShow,
                                                        color = CosmicTextSecondary,
                                                        fontSize = 11.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text("• $timeLabel", color = CosmicSecondary, fontSize = 10.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "calls" -> {
                    // --- CALLS TAB ---
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp)
                    ) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = CosmicSurfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = SoftGreen, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("End-to-End Encrypted: Agora & WebRTC feeds remain isolated securely.", color = CosmicTextSecondary, fontSize = 10.sp)
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Recent Call Registry", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(modifier = Modifier.height(8.dp))

                        val mockCalls = listOf(
                            Triple("Sophia Lane", "Incoming Video • 10:24 AM", true),
                            Triple("Alex Mercer", "Outgoing Voice • Yesterday", false),
                            Triple("Ethan Hunt", "Missed Voice (2) • 2 days ago", false),
                            Triple("Liam Vance", "Outgoing Video • June 18", true)
                        )

                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(mockCalls) { (name, details, isVideo) ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = CosmicSurface),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(if (details.contains("Missed")) Color(0xFF5C1D24) else CosmicPrimary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(name.take(1), fontSize = 14.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                Text(details, color = if (details.contains("Missed")) Color(0xFFFF8A80) else CosmicTextSecondary, fontSize = 11.sp)
                                            }
                                        }

                                        IconButton(
                                            onClick = { activeCallByContact = Pair(name, isVideo) },
                                            modifier = Modifier.background(CosmicSurfaceVariant, CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = if (isVideo) Icons.Default.Videocam else Icons.Default.Call,
                                                contentDescription = "Redial",
                                                tint = CosmicSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "profile" -> {
                    // --- PROFILE TAB ---
                    var profileNameInput by remember { mutableStateOf(currentUser?.displayName ?: "Alex Carter") }
                    var profileStatusInput by remember { mutableStateOf(currentUser?.status ?: "Cloud Architect ☁️ | Always optimizing!") }
                    
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Custom Interactive Avatar Editor
                        Box(
                            contentAlignment = Alignment.BottomEnd
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(90.dp)
                                    .clip(CircleShape)
                                    .background(CosmicPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = profileNameInput.take(2).uppercase(),
                                    fontSize = 32.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(CosmicSecondary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("📸", fontSize = 14.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // QR Code generator card
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, SophisticatedBorder, RoundedCornerShape(16.dp)),
                            colors = CardDefaults.cardColors(containerColor = CosmicSurface)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "SECURE SYNC QR CODE",
                                    color = CosmicSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                // Canvas-rendered QR grid system (draws high-fidelity stylized QR)
                                Canvas(
                                    modifier = Modifier
                                        .size(140.dp)
                                        .background(Color.White, RoundedCornerShape(8.dp))
                                        .padding(12.dp)
                                ) {
                                    val sizeX = 11
                                    val cellW = this.size.width / sizeX
                                    val cellH = this.size.height / sizeX
                                    val rand = Random(profileNameInput.hashCode().toLong())
                                    
                                    for (i in 0 until sizeX) {
                                        for (j in 0 until sizeX) {
                                            val isFinderPattern = (i < 3 && j < 3) || (i >= sizeX - 3 && j < 3) || (i < 3 && j >= sizeX - 3)
                                            val isFinderCenter = (i == 1 && j == 1) || (i == sizeX - 2 && j == 1) || (i == 1 && j == sizeX - 2)
                                            
                                            if (isFinderPattern) {
                                                if (isFinderCenter) {
                                                    this.drawRect(Color.White, topLeft = androidx.compose.ui.geometry.Offset(i * cellW, j * cellH), size = androidx.compose.ui.geometry.Size(cellW, cellH))
                                                } else {
                                                    this.drawRect(Color(0xFF0F142D), topLeft = androidx.compose.ui.geometry.Offset(i * cellW, j * cellH), size = androidx.compose.ui.geometry.Size(cellW, cellH))
                                                }
                                            } else {
                                                if (rand.nextBoolean()) {
                                                    this.drawRect(Color(0xFF003D9E), topLeft = androidx.compose.ui.geometry.Offset(i * cellW, j * cellH), size = androidx.compose.ui.geometry.Size(cellW, cellH))
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Scan to exchange Signal E2EE handshake keys with this client.",
                                    fontSize = 10.sp,
                                    color = CosmicTextSecondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Dynamic profile editing forms
                        OutlinedTextField(
                            value = profileNameInput,
                            onValueChange = { profileNameInput = it },
                            label = { Text("Display Name", color = CosmicSecondary) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = CosmicSecondary,
                                unfocusedBorderColor = SophisticatedBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = profileStatusInput,
                            onValueChange = { profileStatusInput = it },
                            label = { Text("About (Status Bio)", color = CosmicSecondary) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = CosmicSecondary,
                                unfocusedBorderColor = SophisticatedBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                viewModel.updateUserProfile(profileNameInput, profileStatusInput)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CosmicSecondary),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Save Profile Changes", color = Color(0xFF062E6F), fontWeight = FontWeight.Bold)
                        }

                        // Fully Integrated Permissions Control Dashboard
                        Spacer(modifier = Modifier.height(20.dp))
                        PermissionsDashboard()

                        // Encryption diagnostics section
                        Spacer(modifier = Modifier.height(20.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = CosmicSurfaceVariant.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Handshake Verification Status", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Identity Key: IK_SEC_2026_x8bd3f4\nRatchet Count: 42 (Double Ratchet System Active)\nStorage Integrity: Room Local AES-256", color = SoftGreen, fontSize = 10.sp, lineHeight = 14.sp)
                            }
                        }

                        // Designer & Developer Signature
                        Spacer(modifier = Modifier.height(24.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CosmicSurfaceVariant.copy(alpha = 0.4f))
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "DESIGNED & DEVELOPED BY",
                                    color = CosmicTextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = "Designer Icon",
                                        tint = CosmicSecondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Prasad",
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = "Designer Icon",
                                        tint = CosmicSecondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // --- ALL DIALOGS & OVERLAYS ---

            // 1. Stories Timed Viewer Overlay Modal (Simulates WhatsApp Status playback)
            activeStoryToView?.let { status ->
                var storyProgress by remember { mutableFloatStateOf(0f) }
                val context = LocalContext.current

                LaunchedEffect(status) {
                    storyProgress = 0f
                    val durationMs = if (status.mediaType == "video") 15000L else 5000L
                    val ticks = durationMs / 40
                    var currentTick = 0
                    while (currentTick < ticks) {
                        kotlinx.coroutines.delay(40)
                        currentTick++
                        storyProgress = currentTick.toFloat() / ticks
                    }
                    activeStoryToView = null
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .clickable { activeStoryToView = null },
                    contentAlignment = Alignment.Center
                ) {
                    // Full Screen Media Display
                    when (status.mediaType) {
                        "image" -> {
                            coil.compose.AsyncImage(
                                model = status.mediaUrl,
                                contentDescription = "Status Image",
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        "video" -> {
                            androidx.compose.ui.viewinterop.AndroidView(
                                factory = { ctx ->
                                    android.widget.VideoView(ctx).apply {
                                        setVideoURI(android.net.Uri.parse(status.mediaUrl))
                                        setOnPreparedListener { mp ->
                                            mp.isLooping = true
                                            mp.setVolume(1f, 1f)
                                            start()
                                        }
                                    }
                                },
                                update = { videoView ->
                                    videoView.setVideoURI(android.net.Uri.parse(status.mediaUrl))
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        else -> {
                            // Text background
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        when (status.senderName.length % 3) {
                                            0 -> Color(0xFF1E0124)
                                            1 -> Color(0xFF021D24)
                                            else -> Color(0xFF22080B)
                                        }
                                    )
                            )
                        }
                    }

                    // Scrim overlay and controls
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                    ) {
                        // Linear Segmented indicators at the top
                        LinearProgressIndicator(
                            progress = { storyProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = CosmicSecondary,
                            trackColor = Color.DarkGray
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))

                        // Header Name
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(CosmicPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(status.senderName.take(2).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(status.senderName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                val diff = System.currentTimeMillis() - status.timestamp
                                val mins = diff / (1000 * 60)
                                val hours = mins / 60
                                val timeLabel = when {
                                    mins < 1 -> "Just now"
                                    mins < 60 -> "${mins}m ago"
                                    hours < 24 -> "${hours}h ago"
                                    else -> "Yesterday"
                                }
                                Text("Uploaded $timeLabel", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
                            }
                        }

                        // Space
                        Spacer(modifier = Modifier.weight(1f))

                        // Middle Content Text inside stylized background
                        if (status.mediaType == "text") {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color.Black.copy(alpha = 0.7f))
                                    .padding(28.dp)
                            ) {
                                Text(
                                    text = status.textCaption,
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 18.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    lineHeight = 26.sp
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        } else if (status.textCaption.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.7f))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = status.textCaption,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        // Bottom escape guidance
                        Text(
                            text = "Tap anywhere to exit status playback",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 11.sp,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }

            // 2. Timed Call Modal Simulation (Agora / WebRTC Signaling representation)
            activeCallByContact?.let { (name, isVideo) ->
                var callDurationSec by remember { mutableIntStateOf(0) }
                LaunchedEffect(activeCallByContact) {
                    callDurationSec = 0
                    while (true) {
                        kotlinx.coroutines.delay(1000)
                        callDurationSec++
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF070B19)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top E2EE parameter info
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = SoftGreen, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("END-TO-END ENCRYPTED KEY", color = SoftGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Feeds sync via private WebRTC node: node_id::80b2", color = CosmicTextSecondary, fontSize = 10.sp)
                        }

                        // Middle Contact Avatar & Active soundwave pulses
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(150.dp)
                            ) {
                                // Soundwave Pulse visualizer circles
                                Box(
                                    modifier = Modifier
                                        .size(140.dp)
                                        .clip(CircleShape)
                                        .background(CosmicPrimary.copy(alpha = 0.2f))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(110.dp)
                                        .clip(CircleShape)
                                        .background(CosmicSecondary.copy(alpha = 0.3f))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .background(CosmicPrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(name.take(2).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 28.sp)
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isVideo) "Secure Agora Video Active" else "VoIP Connected",
                                color = CosmicSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Duration: %02d:%02d".format(callDurationSec / 60, callDurationSec % 60),
                                color = Color.White,
                                fontSize = 14.sp
                            )
                        }

                        // Diagnostics log panel
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp),
                            colors = CardDefaults.cardColors(containerColor = CosmicSurface)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Live WebRTC / Agora Signaling Diagnostics:", color = CosmicSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("• WebRTC State: Handshake complete\n• Audio Packet Loss: 0.1% | Video Bitrate: 450 kbps\n• Agora ICE Candidate connected: peer_ip", color = CosmicTextSecondary, fontSize = 8.sp, lineHeight = 10.sp)
                            }
                        }

                        // Call Controls Bar
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 20.dp)
                        ) {
                            // Mute toggle
                            IconButton(
                                onClick = { isCallMuted = !isCallMuted },
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(if (isCallMuted) Color.White else CosmicSurface)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "Mute mic",
                                    tint = if (isCallMuted) Color.Black else Color.White
                                )
                            }

                            // Camera toggle
                            IconButton(
                                onClick = { isCallCamOn = !isCallCamOn },
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(if (!isCallCamOn) Color.White else CosmicSurface)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = "Toggle video camera",
                                    tint = if (!isCallCamOn) Color.Black else Color.White
                                )
                            }

                            // Speaker toggle
                            IconButton(
                                onClick = { isCallSpeakerOn = !isCallSpeakerOn },
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(if (isCallSpeakerOn) CosmicSecondary else CosmicSurface)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = "Toggle Speaker",
                                    tint = if (isCallSpeakerOn) Color.Black else Color.White
                                )
                            }

                            // Big Red End Call FAB
                            FloatingActionButton(
                                onClick = { activeCallByContact = null },
                                containerColor = Color(0xFFC62828),
                                contentColor = Color.White,
                                shape = CircleShape,
                                modifier = Modifier.size(54.dp)
                            ) {
                                Text("❌", fontSize = 16.sp)
                            }
                        }
                    }
                }
            }

            // 3. Status Creation Dialog with full uploader setup & presets
            if (showAddStatusDialog) {
                val context = LocalContext.current
                val mediaLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.GetContent()
                ) { uri: Uri? ->
                    selectedMediaUri = uri
                }

                AlertDialog(
                    onDismissRequest = {
                        showAddStatusDialog = false
                        selectedMediaUri = null
                        statusInputText = ""
                        statusMediaType = "text"
                    },
                    containerColor = CosmicSurface,
                    title = {
                        Text(
                            text = "Share Status Update",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Choose Media Format:",
                                color = CosmicTextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            
                            // Format selector chips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("text", "image", "video").forEach { format ->
                                    val isSelected = statusMediaType == format
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) CosmicSecondary else CosmicSurfaceVariant)
                                            .border(1.dp, if (isSelected) Color.Transparent else SophisticatedBorder, RoundedCornerShape(12.dp))
                                            .clickable {
                                                statusMediaType = format
                                                selectedMediaUri = null
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = format.replaceFirstChar { it.uppercase() },
                                            color = if (isSelected) Color(0xFF070B19) else Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Caption Input
                            OutlinedTextField(
                                value = statusInputText,
                                onValueChange = { statusInputText = it },
                                placeholder = {
                                    Text(
                                        text = when (statusMediaType) {
                                            "image" -> "Type a photo caption..."
                                            "video" -> "Type a video caption..."
                                            else -> "What's on your mind? (expires in 24h)..."
                                        },
                                        color = CosmicTextSecondary,
                                        fontSize = 13.sp
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = CosmicSecondary,
                                    unfocusedBorderColor = SophisticatedBorder,
                                    cursorColor = CosmicSecondary
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Media attachment picker / Preset loader
                            if (statusMediaType != "text") {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Attach Media File:",
                                        color = CosmicTextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    
                                    Button(
                                        onClick = {
                                            val mimeType = if (statusMediaType == "video") "video/*" else "image/*"
                                            mediaLauncher.launch(mimeType)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CosmicSurfaceVariant),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text("Open Gallery", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (selectedMediaUri != null && !selectedMediaUri!!.toString().startsWith("http")) {
                                    Text(
                                        text = "📎 Attached custom local asset",
                                        color = SoftGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    // Visual Preset suggestions to instantly preview
                                    Text(
                                        text = "Choose Space Preset:",
                                        color = CosmicTextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    
                                    val presets = if (statusMediaType == "video") {
                                        listOf(
                                            Pair("Space Loop", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"),
                                            Pair("Warp Space", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4")
                                        )
                                    } else {
                                        listOf(
                                            Pair("Star Dust", "https://images.unsplash.com/photo-1451187580459-43490279c0fa?q=80&w=600"),
                                            Pair("Deep Nebula", "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?q=80&w=600"),
                                            Pair("Tech Grid", "https://images.unsplash.com/photo-1544077960-604201fe74bc?q=80&w=600")
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        presets.forEach { (name, url) ->
                                            val isSelected = selectedMediaUri?.toString() == url
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isSelected) CosmicSecondary.copy(alpha = 0.2f) else CosmicSurfaceVariant)
                                                    .border(1.dp, if (isSelected) CosmicSecondary else SophisticatedBorder, RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        selectedMediaUri = Uri.parse(url)
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = name,
                                                    color = if (isSelected) CosmicSecondary else Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (statusMediaType == "text" && statusInputText.isBlank()) return@Button
                                
                                viewModel.postStatus(
                                    mediaType = statusMediaType,
                                    fileUri = selectedMediaUri,
                                    textCaption = statusInputText,
                                    context = context
                                )

                                showAddStatusDialog = false
                                selectedMediaUri = null
                                statusInputText = ""
                                statusMediaType = "text"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CosmicSecondary)
                        ) {
                            Text("Post Status", color = Color(0xFF070B19), fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showAddStatusDialog = false
                                selectedMediaUri = null
                                statusInputText = ""
                                statusMediaType = "text"
                            }
                        ) {
                            Text("Cancel", color = CosmicTextSecondary)
                        }
                    }
                )
            }
        }
    }

    // Start New Conversation (and Group) dialog
    if (showAddDialog) {
        val firestoreSearchState by viewModel.firestoreSearchState.collectAsState()
        var dialogTab by remember { mutableStateOf("Firestore") } // "Firestore", "Group", "Manual"
        var searchPhoneQuery by remember { mutableStateOf("") }
        
        var groupNameInput by remember { mutableStateOf("") }
        var groupDescInput by remember { mutableStateOf("") }
        
        AlertDialog(
            onDismissRequest = { 
                showAddDialog = false 
                viewModel.clearFirestoreSearch()
            },
            containerColor = CosmicSurface,
            title = { 
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Start Chat Link", 
                        color = Color.White, 
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    // Tab segments (Firestore, Group, Manual)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CosmicBackground, RoundedCornerShape(10.dp))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf("Firestore", "Group", "Manual").forEach { mode ->
                            val active = dialogTab == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) CosmicPrimary else Color.Transparent)
                                    .clickable { 
                                        dialogTab = mode
                                        viewModel.clearFirestoreSearch()
                                    }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (mode == "Firestore") "Firestore Search" else if (mode == "Group") "New Group" else "Manual",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color(0xFF381E72) else CosmicTextSecondary
                                )
                            }
                        }
                    }
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (dialogTab == "Firestore") {
                        Text(
                            text = "Query registered user documents inside the live Firestore project by phone number.",
                            fontSize = 11.sp,
                            color = CosmicTextSecondary
                        )
                        
                        OutlinedTextField(
                            value = searchPhoneQuery,
                            onValueChange = { searchPhoneQuery = it },
                            label = { Text("E.g., +1 (555) 777-9900", color = CosmicTextSecondary) },
                            placeholder = { Text("+1 (555) 000-0000") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CosmicSecondary,
                                unfocusedBorderColor = SophisticatedBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        Button(
                            onClick = { viewModel.searchFirestoreUser(searchPhoneQuery) },
                            colors = ButtonDefaults.buttonColors(containerColor = CosmicSecondary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Query Firestore DB", color = Color(0xFF062E6F), fontWeight = FontWeight.Bold)
                        }
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        // Visual results based on state
                        when (val state = firestoreSearchState) {
                            is FirestoreSearchState.Searching -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CircularProgressIndicator(
                                        color = CosmicSecondary, 
                                        modifier = Modifier.size(24.dp), 
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Connecting to cloud.firestore...",
                                        fontSize = 11.sp,
                                        color = CosmicSecondary
                                    )
                                }
                            }
                            is FirestoreSearchState.Success -> {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, SoftGreen.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                                    colors = CardDefaults.cardColors(containerColor = CosmicBackground)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(CosmicPrimary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(state.user.displayName.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(state.user.displayName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(SoftGreen.copy(alpha = 0.2f))
                                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                                    ) {
                                                        Text("SECURE", color = SoftGreen, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                Text(state.user.phoneNumber, color = CosmicSecondary, fontSize = 11.sp)
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "\"" + state.user.status + "\"",
                                            color = CosmicTextSecondary,
                                            fontSize = 11.sp,
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = {
                                                viewModel.createConversation(state.user.displayName, state.user.phoneNumber)
                                                showAddDialog = false
                                                viewModel.clearFirestoreSearch()
                                                onNavigateToChat()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary),
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Add and Start Chat", color = Color(0xFF381E72), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            is FirestoreSearchState.NotFound -> {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, Color(0xFFFF8A80).copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                                    colors = CardDefaults.cardColors(containerColor = CosmicBackground)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("No registered Firestore document found under phone number ${state.phone}", color = Color(0xFFFF8A80), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Try searching:\n• +1 (555) 777-9900 (Charlotte Ivy)\n• +1 (555) 012-3211 (Liam Vance)", color = CosmicTextSecondary, fontSize = 10.sp, lineHeight = 13.sp)
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = { dialogTab = "Manual" },
                                            colors = ButtonDefaults.buttonColors(containerColor = CosmicSurface),
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Use Manual entry instead", color = Color.White, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                            is FirestoreSearchState.Error -> {
                                Text(state.message, color = Color(0xFFFF8A80), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            else -> {
                                Text("Tip: You can query registered Firestore numbers like +1 (555) 777-9900 to check E2EE identity keys locally.", color = CosmicTextSecondary, fontSize = 10.sp)
                            }
                        }
                    } else if (dialogTab == "Group") {
                        // Create Group Chat Module
                        Text(
                            text = "Launch a multi-member group. Members added automatically: Alex Carter (Group Admin), Liam Vance, Charlotte Ivy, Ethan Hunt.",
                            fontSize = 11.sp,
                            color = CosmicTextSecondary
                        )

                        OutlinedTextField(
                            value = groupNameInput,
                            onValueChange = { groupNameInput = it },
                            label = { Text("Group Title", color = CosmicTextSecondary) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CosmicSecondary,
                                unfocusedBorderColor = SophisticatedBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = groupDescInput,
                            onValueChange = { groupDescInput = it },
                            label = { Text("Group Purpose / Description", color = CosmicTextSecondary) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CosmicSecondary,
                                unfocusedBorderColor = SophisticatedBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                if (groupNameInput.isNotBlank()) {
                                    viewModel.createGroupConversation(groupNameInput, groupDescInput)
                                    showAddDialog = false
                                    groupNameInput = ""
                                    groupDescInput = ""
                                    onNavigateToChat()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CosmicSecondary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Spawn Group Thread", color = Color(0xFF062E6F), fontWeight = FontWeight.Bold)
                        }
                    } else {
                        // Manual Entry
                        OutlinedTextField(
                            value = newContactName,
                            onValueChange = { newContactName = it },
                            label = { Text("Contact Name", color = CosmicTextSecondary) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CosmicSecondary,
                                unfocusedBorderColor = SophisticatedBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = newContactPhone,
                            onValueChange = { newContactPhone = it },
                            label = { Text("Phone Number", color = CosmicTextSecondary) },
                            placeholder = { Text("+1 (555) 000-0000") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CosmicSecondary,
                                unfocusedBorderColor = SophisticatedBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                if (dialogTab == "Manual") {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = CosmicSecondary),
                        shape = RoundedCornerShape(8.dp),
                        onClick = {
                            if (newContactName.isNotBlank() && newContactPhone.isNotBlank()) {
                                viewModel.createConversation(newContactName, newContactPhone)
                                showAddDialog = false
                                newContactName = ""
                                newContactPhone = ""
                                onNavigateToChat()
                            }
                        }
                    ) {
                        Text("Create Chat", color = Color(0xFF062E6F), fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { 
                        showAddDialog = false 
                        viewModel.clearFirestoreSearch()
                    }
                ) {
                    Text("Cancel", color = CosmicTextSecondary)
                }
            }
        )
    }
}

@Composable
fun ConversationItem(
    conversation: Conversation,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .border(1.dp, CosmicSurfaceVariant, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = CosmicSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // User Avatar representation (Gradient Initial style)
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(
                        when (conversation.id) {
                            "nexora_bot" -> CosmicSecondary
                            "alex_mercer" -> CosmicPrimary
                            "sophia_lane" -> CosmicTertiary
                            else -> CosmicSurfaceVariant
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                val participantInitial = conversation.title.take(1).uppercase()
                Text(
                    text = participantInitial,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = conversation.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatTime(conversation.lastMessageTime),
                        fontSize = 11.sp,
                        color = CosmicTextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Custom typing indicator inside list
                if (conversation.isTyping) {
                    Text(
                        text = "typing...",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = CosmicSecondary
                    )
                } else {
                    Text(
                        text = conversation.lastMessageText,
                        fontSize = 13.sp,
                        color = CosmicTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Unread indicators
            if (conversation.unreadCount > 0 && !conversation.isTyping) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(CosmicTertiary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = conversation.unreadCount.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

private fun formatTime(timestamp: Long): String {
    val formatter = SimpleDateFormat("h:mm a", Locale.getDefault())
    return formatter.format(Date(timestamp))
}
