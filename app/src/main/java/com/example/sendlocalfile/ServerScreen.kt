package com.example.sendlocalfile

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

    // Dialog đổi tên người dùng
    var showNameDialog by remember { mutableStateOf(false) }
    var nameEditText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (isHost) {
            val ip = getLocalIpAddress()
            val port = 8080
            val hostUrl = "http://$ip:$port"
            activeUrl = hostUrl
            myName = loadOrCreateUserName(context, isHost = true)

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
            myName = loadOrCreateUserName(context, isHost = false)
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
                actions = {
                    // Nút hiển thị tên người dùng + đổi tên
                    TextButton(
                        onClick = {
                            nameEditText = myName
                            showNameDialog = true
                        }
                    ) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text(
                                myName,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "Đổi tên",
                                tint = Color.White,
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

    // Dialog đổi tên người dùng
    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Đổi tên người dùng", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = nameEditText,
                    onValueChange = { nameEditText = it },
                    label = { Text("Tên hiển thị") },
                    placeholder = { Text("VD: An, Bình...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newName = nameEditText.trim().ifEmpty { myName }
                        myName = newName
                        saveUserName(context, newName, isHost)
                        // Nếu là client → phải kết nối lại để server biết tên mới
                        if (!isHost) {
                            chatClient?.disconnect()
                            statusText = "Đang kết nối lại..."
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
                        showNameDialog = false
                    },
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                ) {
                    Text("Lưu")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }
}

/**
 * Lấy tên người dùng từ SharedPreferences; nếu chưa có → tạo mới.
 * - Host dùng tên riêng (mặc định "Host")
 * - Client dùng tên "Client-XXXX"
 */
fun loadOrCreateUserName(context: android.content.Context, isHost: Boolean): String {
    val prefs = context.getSharedPreferences("slf_prefs", android.content.Context.MODE_PRIVATE)
    val key = if (isHost) "user_name_host" else "user_name_client"
    val saved = prefs.getString(key, null)
    if (saved != null && saved.isNotEmpty()) return saved
    val defaultName = if (isHost) "Host" else "Client-${(1000..9999).random()}"
    prefs.edit().putString(key, defaultName).apply()
    return defaultName
}

fun saveUserName(context: android.content.Context, name: String, isHost: Boolean) {
    val prefs = context.getSharedPreferences("slf_prefs", android.content.Context.MODE_PRIVATE)
    val key = if (isHost) "user_name_host" else "user_name_client"
    prefs.edit().putString(key, name).apply()
}
