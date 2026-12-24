package com.example.sendlocalfile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerScreen(
    serverUrl: String,
    isHost: Boolean,
    serverName: String,
    onBack: () -> Unit,
    onConnectionLost: () -> Unit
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

    var showNameDialog by remember { mutableStateOf(false) }
    var nameEditText by remember { mutableStateOf("") }
    var hasConnectedOnce by remember { mutableStateOf(false) }

    // Cập nhật hoặc thêm message vào list (tránh duplicate)
    fun upsertMessage(msg: ChatMessage) {
        val idx = messages.indexOfFirst { it.id == msg.id && it.id.isNotEmpty() }
        if (idx >= 0) {
            messages[idx] = msg
        } else {
            messages.add(msg)
        }
    }

    LaunchedEffect(Unit) {
        myName = loadUserName(context)
        if (isHost) {
            val ip = getLocalIpAddress()
            val port = 8080
            val hostUrl = "http://$ip:$port"
            activeUrl = hostUrl

            val server = ChatServer(
                appContext = context,
                port = port,
                onMessage = { msg -> upsertMessage(msg) }
            )
            server.start()
            chatServer = server
            connected = true
            hasConnectedOnce = true
            statusText = "Server đang chạy"
        } else {
            statusText = "Đang kết nối..."
            val client = ChatClient(
                url = activeUrl,
                name = myName,
                onMessage = { msg -> upsertMessage(msg) },
                onConnected = {
                    connected = true
                    hasConnectedOnce = true
                    statusText = "Đã kết nối"
                },
                onDisconnected = {
                    connected = false
                    statusText = "Mất kết nối"
                    if (hasConnectedOnce) {
                        onConnectionLost()
                    }
                }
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
        containerColor = Color(0xFF1A0B2E),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF2D1B4E),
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
                            color = if (connected) Color(0xFF10B981) else Color(0xFFEF4444)
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            nameEditText = myName
                            showNameDialog = true
                        }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                myName,
                                color = Color(0xFFEC4899),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "Đổi tên",
                                tint = Color(0xFFEC4899),
                                modifier = Modifier.size(16.dp)
                            )
                        }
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
                containerColor = Color(0xFF2D1B4E),
                contentColor = Color.White
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            "💬 Chat",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 0) Color(0xFFEC4899) else Color.White.copy(alpha = 0.7f)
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
                            color = if (selectedTab == 1) Color(0xFFEC4899) else Color.White.copy(alpha = 0.7f)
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
                            id = UUID.randomUUID().toString(),
                            sender = myName,
                            text = text,
                            timestamp = System.currentTimeMillis(),
                            isMine = true
                        )
                        if (isHost) {
                            // Host: add local + broadcast
                            messages.add(msg)
                            scope.launch {
                                chatServer?.broadcastSuspend(msg)
                            }
                        } else {
                            // Client: đợi echo từ server
                            chatClient?.send(msg)
                        }
                    },
                    onSendFile = { msg ->
                        if (isHost) {
                            messages.add(msg)
                            scope.launch {
                                chatServer?.broadcastSuspend(msg)
                            }
                        } else {
                            chatClient?.send(msg)
                        }
                    },
                    onEditMessage = { id, newText ->
                        if (isHost) {
                            val idx = messages.indexOfFirst { it.id == id }
                            if (idx >= 0) {
                                val updated = messages[idx].copy(text = newText, edited = true)
                                messages[idx] = updated
                                scope.launch {
                                    chatServer?.broadcastSuspend(updated)
                                }
                            }
                        } else {
                            chatClient?.editMessage(id, newText)
                        }
                    },
                    onDeleteMessage = { id ->
                        if (isHost) {
                            val idx = messages.indexOfFirst { it.id == id }
                            if (idx >= 0) {
                                val updated = messages[idx].copy(
                                    deleted = true,
                                    text = "",
                                    fileUrl = "",
                                    fileName = "",
                                    fileSize = 0
                                )
                                messages[idx] = updated
                                scope.launch {
                                    chatServer?.broadcastSuspend(updated)
                                }
                            }
                        } else {
                            chatClient?.deleteMessage(id)
                        }
                    }
                )
                1 -> ShareTab(url = activeUrl, isHost = isHost)
            }
        }
    }

    if (showNameDialog) {
        AlertDialog(
            containerColor = Color(0xFF2D1B4E),
            onDismissRequest = { showNameDialog = false },
            title = {
                Text("Đổi tên người dùng", fontWeight = FontWeight.Bold, color = Color.White)
            },
            text = {
                OutlinedTextField(
                    value = nameEditText,
                    onValueChange = { nameEditText = it },
                    label = { Text("Tên hiển thị", color = Color.White.copy(alpha = 0.7f)) },
                    placeholder = { Text("VD: An, Bình...", color = Color.White.copy(alpha = 0.5f)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFEC4899),
                        unfocusedBorderColor = Color(0xFF6B21A8),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color(0xFFEC4899)
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newName = nameEditText.trim().ifEmpty { myName }
                        myName = newName
                        saveUserName(context, newName)
                        if (!isHost) {
                            chatClient?.disconnect()
                            statusText = "Đang kết nối lại..."
                            val client = ChatClient(
                                url = activeUrl,
                                name = myName,
                                onMessage = { msg -> upsertMessage(msg) },
                                onConnected = {
                                    connected = true
                                    hasConnectedOnce = true
                                    statusText = "Đã kết nối"
                                },
                                onDisconnected = {
                                    connected = false
                                    statusText = "Mất kết nối"
                                    if (hasConnectedOnce) {
                                        onConnectionLost()
                                    }
                                }
                            )
                            client.connect()
                            chatClient = client
                        }
                        showNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899)),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                ) {
                    Text("Lưu", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text("Hủy", color = Color.White.copy(alpha = 0.7f))
                }
            }
        )
    }
}

fun loadUserName(context: android.content.Context): String {
    val prefs = context.getSharedPreferences("slf_prefs", android.content.Context.MODE_PRIVATE)
    val saved = prefs.getString("user_name", null)
    if (saved != null && saved.isNotEmpty()) return saved
    val defaultName = "User-${(1000..9999).random()}"
    prefs.edit().putString("user_name", defaultName).apply()
    return defaultName
}

fun saveUserName(context: android.content.Context, name: String) {
    val prefs = context.getSharedPreferences("slf_prefs", android.content.Context.MODE_PRIVATE)
    prefs.edit().putString("user_name", name).apply()
}
