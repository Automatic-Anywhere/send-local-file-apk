package com.example.sendlocalfile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize

sealed class Screen {
    object Home : Screen()
    object JoinServer : Screen()
    data class Server(val url: String, val isHost: Boolean) : Screen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation() {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }

    when (val s = screen) {
        Screen.Home -> HomeScreen(
            onCreateServer = { screen = Screen.Server("", isHost = true) },
            onJoinServer = { screen = Screen.JoinServer }
        )
        Screen.JoinServer -> JoinServerScreen(
            onBack = { screen = Screen.Home },
            onJoined = { url -> screen = Screen.Server(url, isHost = false) }
        )
        is Screen.Server -> ServerScreen(
            serverUrl = s.url,
            isHost = s.isHost,
            onBack = { screen = Screen.Home }
        )
    }
}