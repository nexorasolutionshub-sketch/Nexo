package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.ui.theme.*

fun openAppSettings(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        val intent = Intent(Settings.ACTION_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }
}

data class AppPermission(
    val permission: String,
    val displayName: String,
    val description: String,
    val category: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

val AppPermissionsList = listOf(
    AppPermission(
        Manifest.permission.CAMERA,
        "Camera Feed",
        "Required to take and send real-time pictures / snapshots directly within chat text bubbles and capture visual identity status updates.",
        "Media & Camera",
        Icons.Default.CameraAlt
    ),
    AppPermission(
        Manifest.permission.RECORD_AUDIO,
        "Microphone",
        "Needed to record high-fidelity voice notes, voicemails, and transmit real-time speech streams during call connections.",
        "Audio Transmission",
        Icons.Default.Mic
    ),
    AppPermission(
        Manifest.permission.READ_CONTACTS,
        "Address Book Contacts",
        "Enables scanning existing friends, validating phones, and initializing personal conversation threads securely.",
        "Social Connectivity",
        Icons.Default.Contacts
    ),
    AppPermission(
        Manifest.permission.ACCESS_FINE_LOCATION,
        "Precise System Location",
        "Allows active coordinates triangulation so you can broadcast live coordinates, pinpoint chat partners, or use navigation modules.",
        "Location Syncing",
        Icons.Default.LocationOn
    ),
    AppPermission(
        Manifest.permission.BLUETOOTH_CONNECT,
        "Bluetooth Systems",
        "Supports handshake links with wireless dynamic headphones and speaker wear during ongoing audio and video calls.",
        "Hardware Bridging",
        Icons.Default.Bluetooth
    ),
    AppPermission(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.POST_NOTIFICATIONS
        } else {
            "android.permission.POST_NOTIFICATIONS"
        },
        "System Notifications",
        "Delivers crucial pop-ups, real-time status updates, active call rings, and background syncing badges.",
        "User Interface",
        Icons.Default.NotificationsActive
    ),
    AppPermission(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        },
        "Media Gallery Storage",
        "Grants directory index lookups to upload, send, and cache multimedia attachments like pictures and received images.",
        "Data Storage",
        Icons.Default.FolderOpen
    )
)

@Composable
fun PermissionsDashboard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var permissionStatuses by remember { mutableStateOf(emptyMap<String, Boolean>()) }
    
    // Refresh permission statuses regularly or on dynamic trigger
    fun refreshPermissions() {
        val updated = mutableMapOf<String, Boolean>()
        AppPermissionsList.forEach { appPerm ->
            // Assume true for older SDK versions if POST_NOTIFICATIONS is not needed
            val isSecPostNotification = appPerm.permission == "android.permission.POST_NOTIFICATIONS" && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
            if (isSecPostNotification) {
                updated[appPerm.permission] = true
            } else {
                updated[appPerm.permission] = ContextCompat.checkSelfPermission(context, appPerm.permission) == PackageManager.PERMISSION_GRANTED
            }
        }
        permissionStatuses = updated
    }

    LaunchedEffect(Unit) {
        refreshPermissions()
    }

    // Modal dialog state for explanations/rationales
    var selectedPermissionForRationale by remember { mutableStateOf<AppPermission?>(null) }
    var showDeniedPermanentlyDialog by remember { mutableStateOf<AppPermission?>(null) }

    // Launcher for singular permission requests
    val singlePermissionRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        val appPerm = selectedPermissionForRationale
        selectedPermissionForRationale = null
        refreshPermissions()

        if (!isGranted && appPerm != null) {
            // Check if user selected "Never Ask Again" (permanently denied)
            val activity = context as? Activity
            if (activity != null) {
                val shouldShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(activity, appPerm.permission)
                if (!shouldShowRationale) {
                    showDeniedPermanentlyDialog = appPerm
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CosmicSurface)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = "Shield Protection Icon",
                    tint = CosmicSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "System Security & Permissions",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.testTag("permissions_header")
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SoftGreen.copy(alpha = 0.15f))
                    .clickable { refreshPermissions() }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "REFRESH STATUS",
                    color = SoftGreen,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Configure custom device level access constraints. System components require these credentials for full visual, acoustic, and connectivity integration.",
            color = CosmicTextSecondary,
            fontSize = 11.sp,
            lineHeight = 15.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        AppPermissionsList.forEach { appPermission ->
            val isGranted = permissionStatuses[appPermission.permission] ?: false
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CosmicSurfaceVariant.copy(alpha = 0.5f))
                    .clickable {
                        if (isGranted) {
                            // Already granted, inform user or trigger rationale anyway for description
                            selectedPermissionForRationale = appPermission
                        } else {
                            // Pre-request rationale requirement: Show clear explanation dialog first
                            selectedPermissionForRationale = appPermission
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isGranted) SoftGreen.copy(alpha = 0.15f) else CosmicTertiary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = appPermission.icon,
                        contentDescription = appPermission.displayName,
                        tint = if (isGranted) SoftGreen else CosmicTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appPermission.displayName,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = appPermission.category,
                        color = CosmicTextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Normal
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isGranted) SoftGreen.copy(alpha = 0.2f) else CosmicTertiary.copy(alpha = 0.2f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isGranted) "GRANTED" else "ACTION REQUIRED",
                        color = if (isGranted) SoftGreen else CosmicTertiary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Button(
                onClick = { openAppSettings(context) },
                colors = ButtonDefaults.buttonColors(containerColor = CosmicSecondary),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().testTag("app_info_redirect_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings icon",
                    tint = Color(0xFF062E6F),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Open Unified App Settings",
                    color = Color(0xFF062E6F),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // A. PRE-REQUEST EXPLANATION / RATIONALE DIALOG
    selectedPermissionForRationale?.let { appPerm ->
        val alreadyGranted = permissionStatuses[appPerm.permission] ?: false

        AlertDialog(
            onDismissRequest = { selectedPermissionForRationale = null },
            icon = {
                Icon(
                    imageVector = appPerm.icon,
                    contentDescription = null,
                    tint = CosmicSecondary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "Access Authorization",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column {
                    Text(
                        text = "The system is requesting access to your device's raw ${appPerm.displayName} capability.",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = appPerm.description,
                        color = CosmicTextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (alreadyGranted) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(SoftGreen.copy(alpha = 0.15f))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "🟢 This permission is already fully functional.",
                                color = SoftGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            containerColor = CosmicSurface,
            confirmButton = {
                if (!alreadyGranted) {
                    TextButton(
                        onClick = {
                            singlePermissionRequestLauncher.launch(appPerm.permission)
                        }
                    ) {
                        Text("AUTHORIZE ACCESS", color = CosmicSecondary, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedPermissionForRationale = null }) {
                    Text("CLOSE", color = CosmicTextSecondary)
                }
            }
        )
    }

    // B. PERMANENTLY DENIED CONSTRAINTS DIALOG
    showDeniedPermanentlyDialog?.let { appPerm ->
        AlertDialog(
            onDismissRequest = { showDeniedPermanentlyDialog = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Warning indicator",
                    tint = CosmicTertiary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "Permission Suspended",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Access to the '${appPerm.displayName}' permission is currently blocked/denied permanently at the OS level. Please authorize it manually via system settings to enable full feature execution.",
                    color = CosmicTextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center
                )
            },
            containerColor = CosmicSurface,
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeniedPermanentlyDialog = null
                        openAppSettings(context)
                    }
                ) {
                    Text("REDIRECT TO SETTINGS", color = CosmicSecondary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeniedPermanentlyDialog = null }) {
                    Text("CANCEL", color = CosmicTextSecondary)
                }
            }
        )
    }
}
