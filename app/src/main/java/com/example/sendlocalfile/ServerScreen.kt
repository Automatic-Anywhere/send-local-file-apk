package com.example.sendlocalfile

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerScreen(
    serverUrl: String,
    isHost: Boolean,
    serverName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeUrl by remember { mutableStateOf(serverUrl) }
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
            val port = 8080
            val hostUrl = "http://$ip:$port"
            activeUrl = hostUrl
            myName = "Host"

            val server = ChatServer(
                appContext = context,
                port = port,
                onMessage = { msg -> messages.add(msg) }
            )
            server.start()
            chatServer = server
            connected = true
            statusText = "Server đang chạy"
        } else {
            myName = loadOrCreateClientName(context)
            statusText = "Đang kết nối..."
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

    val displayName = if (isHost) "🖥️ $serverName" else "📱 $serverName"

    Scaffold(
        containerColor = Color(0xFFF8FAFC),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF6366F1),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                title = {
                    Column {
                        Text(
                            displayName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            if (isHost) activeUrl else statusText,
                            fontSize = 11.sp,
                            maxLines = 1,
                            color = Color.White.copy(alpha = 0.9f)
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
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color(0xFF6366F1),
                contentColor = Color.White
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            "💬 Chat",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                            color = Color.White
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            "📤 Chia sẻ",
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                            color = Color.White
                        )
                    }
                )
            }

            when (selectedTab) {
                0 -> ChatTab(
                    messages = messages,
                    myName = myName,
                    connected = connected,
                    serverBaseUrl = activeUrl,
                    onSendText = { text ->
                        val msg = ChatMessage(
                            sender = myName,
                            text = text,
                            timestamp = System.currentTimeMillis(),
                            isMine = true
                        )
                        messages.add(msg)
                        if (isHost) {
                            scope.launch {
                                chatServer?.broadcastSuspend(msg)
                            }
                        } else {
                            chatClient?.send(msg)
                        }
                    },
                    onSendFile = { msg ->
                        messages.add(msg)
                        if (isHost) {
                            scope.launch {
                                chatServer?.broadcastSuspend(msg)
                            }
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

private fun loadOrCreateClientName(context: android.content.Context): String {
    val prefs = context.getSharedPreferences("slf_prefs", android.content.Context.MODE_PRIVATE)
    val saved = prefs.getString("client_name", null)
    if (saved != null && saved.isNotEmpty()) return saved
    val newName = "Client-${(1000..9999).random()}"
    prefs.edit().putString("client_name", newName).apply()
    return newName
}
