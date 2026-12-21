package com.example.sendlocalfile

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerScreen(
    serverUrl: String,
    isHost: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var activeUrl by remember { mutableStateOf(serverUrl) }
    var httpBaseUrl by remember { mutableStateOf("") }  // port 8081 cho upload/download
    var selectedTab by remember { mutableStateOf(0) }

    var chatServer by remember { mutableStateOf<ChatServer?>(null) }
    var chatClient by remember { mutableStateOf<ChatClient?>(null) }
    var connected by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Đang khởi động...") }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    var myName by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (isHost) {
            val ip = getLocalIpAddress()
            val wsPort = 8080
            val httpPort = 8081
            val hostUrl = "http://$ip:$wsPort"
            activeUrl = hostUrl
            httpBaseUrl = "http://$ip:$httpPort"
            myName = "Host"

            val server = ChatServer(
                appContext = context,
                port = wsPort,
                onMessage = { msg -> messages.add(msg) }
            )
            server.start()
            chatServer = server
            connected = true
            statusText = "Server đang chạy"
        } else {
            myName = "Client-${(1000..9999).random()}"
            statusText = "Đang kết nối..."
            // HTTP server sẽ ở port 8081 trên server
            httpBaseUrl = activeUrl.replace(":8080", ":8081")
                .let { if (it == activeUrl) "$activeUrl:8081" else it }

            val client = ChatClient(
                url = activeUrl,
                name = myName,
                onMessage = { msg -> messages.add(msg) },
                onConnected = { connected = true; statusText = "Đã kết nối" },
                onDisconnected = { connected = false; statusText = "Mất kết nối" }
            )
            client.connect()
            chatClient = client
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            chatServer?.stop()
            chatClient?.disconnect()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            if (isHost) "🖥️ Server" else "📱 Client",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isHost) activeUrl else "$activeUrl • $statusText",
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("💬 Chat") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("📤 Chia sẻ") }
                )
            }

            when (selectedTab) {
                0 -> ChatTab(
                    messages = messages,
                    myName = myName,
                    connected = connected,
                    serverBaseUrl = httpBaseUrl,
                    onSendText = { text ->
                        val msg = ChatMessage(
                            sender = myName,
                            text = text,
                            timestamp = System.currentTimeMillis(),
                            isMine = true
                        )
                        messages.add(msg)
                        if (isHost) chatServer?.broadcast(msg)
                        else chatClient?.send(msg)
                    },
                    onSendFile = { msg ->
                        messages.add(msg)
                        if (isHost) {
                            // Host upload qua HTTP server của chính nó
                            chatServer?.broadcast(msg)
                        } else {
                            chatClient?.send(msg)
                        }
                    }
                )
                1 -> ShareTab(url = activeUrl, isHost = isHost)
            }
        }
    }
}
