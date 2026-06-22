package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun FirebaseGuideScreen(onBack: () -> Unit) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Blueprint", "Firebase", "Notifications", "APK Release")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBackground)
            .statusBarsPadding()
    ) {
        // Core Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .background(CosmicSurfaceVariant, RoundedCornerShape(12.dp))
                    .size(44.dp)
            ) {
                Text("←", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "Engineering Blueprint",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Nexora Chat Production Guides",
                    fontSize = 12.sp,
                    color = CosmicTextSecondary
                )
            }
        }

        // Animated Tab row
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = CosmicBackground,
            contentColor = CosmicPrimary,
            edgePadding = 16.dp,
            divider = {},
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 14.sp
                        )
                    }
                )
            }
        }

        Divider(color = CosmicSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))

        // Guide content pane
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(CosmicSurface)
                .border(1.dp, SophisticatedBorder, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                when (selectedTab) {
                    0 -> ArchitectureBlueprintContent()
                    1 -> FirebaseSetupContent()
                    2 -> StorageAndFcmContent()
                    3 -> ApkReleaseContent()
                }
            }
        }
    }
}

@Composable
fun ArchitectureBlueprintContent() {
    Text("Clean Architecture Layout", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CosmicSecondary)
    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = "Nexora Chat is structured around Clean Architecture principles. It divides requirements into highly distinct slices:",
        fontSize = 13.sp,
        color = CosmicTextSecondary,
        lineHeight = 20.sp
    )
    Spacer(modifier = Modifier.height(16.dp))

    CodeBlock(
        title = "Kotlin Native Android Folder Tree",
        code = """
app/src/main/java/com/example/
├── data/                  # Data Layer
│   ├── local/             # Room Local SQLite (Database, ChatDao)
│   ├── model/             # ChatModels (User, Conversation, Message, Status)
│   ├── remote/            # FirebaseAuthService (Secure Email auth)
│   └── repository/        # ChatRepository (Offline-first source of truth)
├── ui/                    # UI / Presentation Layer
│   ├── screens/           # ChatListScreen, ChatDetailScreen, LoginScreen
│   ├── theme/             # Cosmic Slate styles (Theme, Color, Type)
│   └── viewmodel/         # ChatViewModel (StateFlow & Intent bindings)
└── MainActivity.kt        # Edge-to-edge Compose Activity host
"""
    )
}

@Composable
fun FirebaseSetupContent() {
    Text("Configure Firebase Services", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CosmicSecondary)
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "Follow these production-verified configurations to setup Firebase Auth, Cloud Firestore, and Media Storage.",
        fontSize = 13.sp,
        color = CosmicTextSecondary,
        lineHeight = 18.sp
    )
    Spacer(modifier = Modifier.height(16.dp))

    Text("1. Phone SMS OTP Auth Setup", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
    Text(
        text = "Enable Phone Number inside Firebase Console > Authentication > Sign-in Method. For testing, add mock phone profiles underneath to immediately pass OTP checks in emulators.",
        fontSize = 12.sp,
        color = CosmicTextSecondary,
        modifier = Modifier.padding(vertical = 4.dp)
    )
    Spacer(modifier = Modifier.height(12.dp))

    Text("2. Firestore Security Rules", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
    CodeBlock(
        title = "firestore.rules",
        code = """
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId} {
      allow read, write: if request.auth != null;
    }
    match /conversations/{convId} {
      allow read, write: if request.auth != null;
      
      match /messages/{msgId} {
        allow read, write: if request.auth != null;
      }
    }
  }
}"""
    )
}

@Composable
fun StorageAndFcmContent() {
    Text("Cloud Storage & Message Alerts", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CosmicSecondary)
    Spacer(modifier = Modifier.height(10.dp))

    Text("Firebase Storage Rules for Media", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
    Text(
        text = "Secure upload directories such that users can exclusively read and write under authenticated sessions, verifying file size and image mime-types.",
        fontSize = 12.sp,
        color = CosmicTextSecondary,
        modifier = Modifier.padding(vertical = 4.dp)
    )
    CodeBlock(
        title = "storage.rules",
        code = """
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /chats/{chatId}/{allPaths=**} {
      allow read, write: if request.auth != null 
        && request.resource.size < 5 * 1024 * 1024 // 5MB Limit
        && request.resource.contentType.matches('image/.*');
    }
  }
}"""
    )
    Spacer(modifier = Modifier.height(16.dp))

    Text("FCM Cloud Messaging Integration", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
    Text(
        text = "To send instantaneous background push alerts, configure a Cloud Function running on document creation inside Firestore `/conversations/{convId}/messages/{msgId}`:",
        fontSize = 12.sp,
        color = CosmicTextSecondary,
        modifier = Modifier.padding(vertical = 4.dp)
    )
    CodeBlock(
        title = "index.js (Firebase Cloud Functions)",
        code = """
const functions = require('firebase-functions');
const admin = require('firebase-admin');
admin.initializeApp();

exports.pushNewMessageAlert = functions.firestore
  .document('/conversations/{convId}/messages/{msgId}')
  .onCreate(async (snap, context) => {
    const msg = snap.data();
    const payload = {
      notification: {
        title: msg.senderName,
        body: msg.isImage ? "📷 Photo" : msg.text,
        clickAction: "FLUTTER_NOTIFICATION_CLICK"
      }
    };
    // Send to participants topic
    return admin.messaging().sendToTopic(context.params.convId, payload);
  });"""
    )
}

@Composable
fun ApkReleaseContent() {
    Text("APK Production Compiler Steps", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CosmicSecondary)
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "Commands to sign, optimize code shrink, and build distribution APKS for Google Play or testers.",
        fontSize = 13.sp,
        color = CosmicTextSecondary,
        lineHeight = 18.sp
    )
    Spacer(modifier = Modifier.height(16.dp))

    Text("1. Keygen Keystore (Command Line)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
    CodeBlock(
        title = "Generate sign-key",
        code = "keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload"
    )
    Spacer(modifier = Modifier.height(12.dp))

    Text("2. Compile Releases", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
    CodeBlock(
        title = "Native Android Gradle Compilers",
        code = """
# Build a Debug APK:
gradle assembleDebug

# Build a Production Signed Release APK:
gradle assembleRelease

# Build a Production Android App Bundle (.aab):
gradle bundleRelease
"""
    )
}

@Composable
fun CodeBlock(title: String, code: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CosmicSurfaceVariant, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, fontFamily = FontFamily.Monospace)
        }
        SelectionContainer {
            Text(
                text = code.trimIndent(),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = CosmicSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF070412), RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                    .padding(12.dp)
            )
        }
    }
}
