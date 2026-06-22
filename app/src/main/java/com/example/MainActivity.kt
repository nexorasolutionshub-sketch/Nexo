package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.ChatListScreen
import com.example.ui.screens.FirebaseGuideScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AuthState
import com.example.ui.viewmodel.ChatViewModel
import com.google.firebase.FirebaseApp

class MainActivity : ComponentActivity() {
    private val viewModel: ChatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            FirebaseApp.initializeApp(this)
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Firebase initialization error", e)
        }
        
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                val authState by viewModel.authState.collectAsState()
                var currentScreen by remember { mutableStateOf("login") }

                // Automatically manage login transitions
                LaunchedEffect(authState) {
                    if (authState is AuthState.Authenticated) {
                        if (currentScreen == "login") {
                            currentScreen = "list"
                        }
                    } else if (authState is AuthState.Unauthenticated) {
                        currentScreen = "login"
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    Crossfade(
                        targetState = currentScreen,
                        animationSpec = tween(350),
                        label = "ScreenTransition"
                    ) { screen ->
                        when (screen) {
                            "blueprint" -> {
                                FirebaseGuideScreen(
                                    onBack = {
                                        currentScreen = if (authState is AuthState.Authenticated) "list" else "login"
                                    }
                                )
                            }
                            "login" -> {
                                LoginScreen(
                                    viewModel = viewModel,
                                    onInfoClick = { currentScreen = "blueprint" }
                                )
                            }
                            "list" -> {
                                ChatListScreen(
                                    viewModel = viewModel,
                                    onNavigateToChat = { currentScreen = "detail" },
                                    onNavigateToGuide = { currentScreen = "blueprint" }
                                )
                            }
                            "detail" -> {
                                ChatDetailScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        currentScreen = "list"
                                        viewModel.selectConversation(null)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
