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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    val messages = remember { mutableStateListOf<ChatMessage>()
# 📁 File 5/6 — `ServerScreen.kt` (tiếp tục từ chỗ bị cắt)

**Đường dẫn:** `app/src/main/java/com/example/sendlocalfile/ServerScreen.kt`
