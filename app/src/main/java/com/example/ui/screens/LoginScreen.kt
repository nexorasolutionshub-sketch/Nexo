package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*
import com.example.ui.viewmodel.AuthState
import com.example.ui.viewmodel.ChatViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: ChatViewModel,
    onInfoClick: () -> Unit
) {
    val authState by viewModel.authState.collectAsState()
    val email by viewModel.emailInput.collectAsState()
    val password by viewModel.passwordInput.collectAsState()
    val confirmPassword by viewModel.confirmPasswordInput.collectAsState()
    val isSignUp by viewModel.isSignUpMode.collectAsState()
    val displayName by viewModel.usernameInput.collectAsState()
    val error by viewModel.loginError.collectAsState()

    val focusManager = LocalFocusManager.current
    val context = LocalContext.current

    var isPasswordVisible by remember { mutableStateOf(false) }
    var isConfirmPasswordVisible by remember { mutableStateOf(false) }

    val isFirebaseInitialized = remember {
        com.example.data.remote.FirebaseAuthService.isFirebaseInitialized(context)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // App Branding Header
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(CosmicSurface)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.nexora_logo),
                    contentDescription = "Nexora Chat Logo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Nexora Chat",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 1.sp
            )
            Text(
                text = "Next-Generation Intelligent Messaging",
                fontSize = 11.sp,
                color = CosmicTextSecondary,
                modifier = Modifier.padding(top = 4.dp, bottom = 20.dp),
                textAlign = TextAlign.Center
            )

            // Auth Strategy / Toggle Tab Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CosmicSurfaceVariant)
                    .padding(6.dp)
            ) {
                // Log In Tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (!isSignUp) CosmicSecondary else Color.Transparent)
                        .clickable {
                            focusManager.clearFocus()
                            viewModel.isSignUpMode.value = false
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "SECURE LOG IN",
                        color = if (!isSignUp) Color(0xFF070B19) else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                }

                // Sign Up Tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSignUp) CosmicSecondary else Color.Transparent)
                        .clickable {
                            focusManager.clearFocus()
                            viewModel.isSignUpMode.value = true
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "CREATE ACCOUNT",
                        color = if (isSignUp) Color(0xFF070B19) else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Card Container
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SophisticatedBorder, RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = CosmicSurface),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // System Connection Status Badge Indicator
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isFirebaseInitialized) Color(0xFF1E3A1E).copy(alpha = 0.4f)
                                else CosmicSurfaceVariant.copy(alpha = 0.7f)
                            )
                            .border(
                                1.dp,
                                if (isFirebaseInitialized) SoftGreen.copy(alpha = 0.3f) else SophisticatedBorder,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isFirebaseInitialized) Icons.Filled.CloudDone else Icons.Filled.Info,
                            contentDescription = "Status Icon",
                            tint = if (isFirebaseInitialized) SoftGreen else CosmicSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isFirebaseInitialized) "⚡ SECURE CLOUD CONNECTION ACTIVE"
                            else "🔒 SECURE OFFLINE PREVIEW ACTIVE",
                            color = if (isFirebaseInitialized) SoftGreen else CosmicSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }

                    when (authState) {
                        is AuthState.Authenticating -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    color = CosmicSecondary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Authenticating secure session...",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Hashing credentials and establishing keys...",
                                    color = CosmicTextSecondary,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                        else -> {
                            // --- REGISTRATION / SIGN UP FORM ---
                            if (isSignUp) {
                                // Display Name Input
                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = { viewModel.usernameInput.value = it },
                                    label = { Text("Display Name", color = CosmicTextSecondary, fontSize = 12.sp) },
                                    placeholder = { Text("Alex Carter", color = CosmicTextSecondary.copy(alpha = 0.5f)) },
                                    leadingIcon = { Icon(Icons.Filled.Person, "User Icon", tint = CosmicTextSecondary) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CosmicSecondary,
                                        unfocusedBorderColor = SophisticatedBorder,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Email Input
                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { viewModel.emailInput.value = it },
                                    label = { Text("Email Address", color = CosmicTextSecondary, fontSize = 12.sp) },
                                    placeholder = { Text("alex@example.com", color = CosmicTextSecondary.copy(alpha = 0.5f)) },
                                    leadingIcon = { Icon(Icons.Filled.Email, "Email Icon", tint = CosmicTextSecondary) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CosmicSecondary,
                                        unfocusedBorderColor = SophisticatedBorder,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Password Input
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { viewModel.passwordInput.value = it },
                                        label = { Text("Choose Password", color = CosmicTextSecondary, fontSize = 12.sp) },
                                        placeholder = { Text("••••••••", color = CosmicTextSecondary.copy(alpha = 0.5f)) },
                                        leadingIcon = { Icon(Icons.Filled.Lock, "Lock Icon", tint = CosmicTextSecondary) },
                                        trailingIcon = {
                                            IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                                Icon(
                                                    imageVector = if (isPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                                    contentDescription = "Toggle visibility",
                                                    tint = CosmicTextSecondary
                                                )
                                            }
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CosmicSecondary,
                                            unfocusedBorderColor = SophisticatedBorder,
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    // Password Strength Meter Companion
                                    if (password.isNotEmpty()) {
                                        val strength = when {
                                            password.length < 6 -> Pair("Weak (Needs 6+ chars)", Color(0xFFE57373))
                                            password.length < 9 -> Pair("Moderate Account Security", Color(0xFFFFB74D))
                                            else -> Pair("Galactic Strength Password!", SoftGreen)
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(40.dp)
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(strength.second)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = strength.first,
                                                color = strength.second,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                // Confirm Password Input
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = confirmPassword,
                                        onValueChange = { viewModel.confirmPasswordInput.value = it },
                                        label = { Text("Confirm Password", color = CosmicTextSecondary, fontSize = 12.sp) },
                                        placeholder = { Text("••••••••", color = CosmicTextSecondary.copy(alpha = 0.5f)) },
                                        leadingIcon = { Icon(Icons.Filled.Lock, "Lock Icon", tint = CosmicTextSecondary) },
                                        trailingIcon = {
                                            IconButton(onClick = { isConfirmPasswordVisible = !isConfirmPasswordVisible }) {
                                                Icon(
                                                    imageVector = if (isConfirmPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                                    contentDescription = "Toggle visibility",
                                                    tint = CosmicTextSecondary
                                                )
                                            }
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        visualTransformation = if (isConfirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CosmicSecondary,
                                            unfocusedBorderColor = SophisticatedBorder,
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    // Password Match Check Visual
                                    if (confirmPassword.isNotEmpty()) {
                                        val matches = password == confirmPassword
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "Password Match Check",
                                                tint = if (matches) SoftGreen else Color(0xFFE57373),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (matches) "Passwords match!" else "Passwords do not match yet",
                                                color = if (matches) SoftGreen else Color(0xFFE57373),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                // Sign Up Action Button
                                Button(
                                    onClick = {
                                        focusManager.clearFocus()
                                        viewModel.signUpWithEmailAndPassword(context)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CosmicSecondary,
                                        contentColor = Color(0xFF070B19)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text("Create Secure Account", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            } else {
                                // --- LOGIN FORM ---
                                // Email Input
                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { viewModel.emailInput.value = it },
                                    label = { Text("Email Address", color = CosmicTextSecondary, fontSize = 12.sp) },
                                    placeholder = { Text("alex@example.com", color = CosmicTextSecondary.copy(alpha = 0.5f)) },
                                    leadingIcon = { Icon(Icons.Filled.Email, "Email Icon", tint = CosmicTextSecondary) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CosmicSecondary,
                                        unfocusedBorderColor = SophisticatedBorder,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Password Input
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { viewModel.passwordInput.value = it },
                                    label = { Text("Account Password", color = CosmicTextSecondary, fontSize = 12.sp) },
                                    placeholder = { Text("••••••••", color = CosmicTextSecondary.copy(alpha = 0.5f)) },
                                    leadingIcon = { Icon(Icons.Filled.Lock, "Lock Icon", tint = CosmicTextSecondary) },
                                    trailingIcon = {
                                        IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                            Icon(
                                                imageVector = if (isPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                                contentDescription = "Toggle visibility",
                                                tint = CosmicTextSecondary
                                                )
                                        }
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CosmicSecondary,
                                        unfocusedBorderColor = SophisticatedBorder,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                // Log In Button
                                Button(
                                    onClick = {
                                        focusManager.clearFocus()
                                        viewModel.loginWithEmailAndPassword(context)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CosmicSecondary,
                                        contentColor = Color(0xFF070B19)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text("Access Account & Enter", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }

                    // Display errors if any
                    error?.let {
                        Text(
                            text = it,
                            color = CosmicTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(CosmicTertiary.copy(alpha = 0.1f))
                                .padding(8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // --- ONE-CLICK DEVELOPER TESTING PRESETS PANEL ---
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "TAP-TO-AUTOFILL COMPANION PRESET ACCOUNTS",
                    color = CosmicTextSecondary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                val companionPresets = listOf(
                    Triple("Alex Mercer", "alex.mercer@nexora.io", "Kotlin Guru"),
                    Triple("Sophia Lane", "sophia.lane@nexora.io", "UI/UX Designer"),
                    Triple("Ethan Hunt", "ethan.hunt@nexora.io", "Security Specialist"),
                    Triple("Emma Watson", "emma.watson@nexora.io", "AI Engineer")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    companionPresets.forEach { (name, presetEmail, desc) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(CosmicSurfaceVariant.copy(alpha = 0.5f))
                                .border(1.dp, SophisticatedBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    focusManager.clearFocus()
                                    viewModel.isSignUpMode.value = false
                                    viewModel.emailInput.value = presetEmail
                                    viewModel.passwordInput.value = "nexora123"
                                    viewModel.usernameInput.value = name
                                    viewModel.loginError.value = null
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = name,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = desc,
                                    color = CosmicTextSecondary,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Blueprints Button at bottom
            OutlinedButton(
                onClick = onInfoClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CosmicSecondary),
                border = ButtonDefaults.outlinedButtonBorder.copy(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "View Architectural Blueprint 🛠️",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

// Custom OutlinedTextField extension supporting leading/trailing icons as standard
@Composable
private fun OutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    colors: TextFieldColors,
    modifier: Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        singleLine = singleLine,
        colors = colors,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp)
    )
}
