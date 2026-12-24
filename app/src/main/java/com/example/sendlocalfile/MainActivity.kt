package com.example.sendlocalfile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier

sealed class Screen {
    object Home : Screen()
    object JoinServer : Screen()
    data class Server(val url: String, val isHost: Boolean, val name: String) : Screen()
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
            onCreateServer = { screen = Screen.Server("", isHost = true, name = "Host") },
            onJoinServer = { screen = Screen.JoinServer }
        )
        Screen.JoinServer -> JoinServerScreen(
            onBack = { screen = Screen.Home },
            onJoined = { url, name -> screen = Screen.Server(url, isHost = false, name = name) }
        )
        is Screen.Server -> ServerScreen(
            serverUrl = s.url,
            isHost = s.isHost,
            serverName = s.name,
            onBack = { screen = Screen.Home },
            onConnectionLost = {
                // Mất kết nối → out về màn hình Join Server
                screen = Screen.JoinServer
            }
        )
    }
}

fun getLocalIpAddress(): String {
    return try {
        java.net.NetworkInterface.getNetworkInterfaces().toList()
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<java.net.Inet4Address>()
            .firstOrNull { !it.isLoopbackAddress && it.isSiteLocalAddress }
            ?.hostAddress ?: "127.0.0.1"
    } catch (e: Exception) {
        "127.0.0.1"
    }
}
