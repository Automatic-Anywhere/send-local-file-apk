package com.example.sendlocalfile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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

    fun upsertMessage(msg: ChatMessage) {
        val idx = messages.indexOfFirst { it.id == msg.id && it.id.isNotEmpty() }
        if (idx >= 0) messages[idx] = msg else messages.add(msg)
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
                    if (hasConnectedOnce) onConnectionLost()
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
                            color = Color(0xFFE0E7FF)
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
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF8B5CF6), Color(0xFF6366F1))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (myName.isNotEmpty()) myName.first().uppercase() else "?",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                myName,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "Đổi tên",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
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
            // Tab dạng nút pill giống sidebar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TabPillButton(
                    label = "💬  Chat",
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                TabPillButton(
                    label = "📤  Chia sẻ",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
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
                            messages.add(msg)
                            scope.launch { chatServer?.broadcastSuspend(msg) }
                        } else {
                            chatClient?.send(msg)
                        }
                    },
                    onSendFile = { msg ->
                        if (isHost) {
                            messages.add(msg)
                            scope.launch { chatServer?.broadcastSuspend(msg) }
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
                                scope.launch { chatServer?.broadcastSuspend(updated) }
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
                                scope.launch { chatServer?.broadcastSuspend(updated) }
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
            containerColor = Color.White,
            onDismissRequest = { showNameDialog = false },
            title = { Text("Đổi tên người dùng", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A)) },
            text = {
                OutlinedTextField(
                    value = nameEditText,
                    onValueChange = { nameEditText = it },
                    label = { Text("Tên hiển thị", color = Color(0xFF64748B)) },
                    placeholder = { Text("VD: An, Bình...", color = Color(0xFF94A3B8)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF6366F1),
                        unfocusedBorderColor = Color(0xFFE2E8F0),
                        focusedTextColor = Color(0xFF0F172A),
                        unfocusedTextColor = Color(0xFF0F172A),
                        cursorColor = Color(0xFF6366F1)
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
                                    if (hasConnectedOnce) onConnectionLost()
                                }
                            )
                            client.connect()
                            chatClient = client
                        }
                        showNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Lưu", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text("Hủy", color = Color(0xFF64748B))
                }
            }
        )
    }
}

@Composable
private fun TabPillButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier.height(46.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1)),
            contentPadding = PaddingValues(vertical = 0.dp)
        ) {
            Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(46.dp),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF64748B)),
            contentPadding = PaddingValues(vertical = 0.dp)
        ) {
            Text(label, color = Color(0xFF64748B), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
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
