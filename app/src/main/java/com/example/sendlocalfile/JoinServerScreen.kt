package com.example.sendlocalfile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinServerScreen(
    onBack: () -> Unit,
    onJoined: (url: String, name: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var savedServers by remember { mutableStateOf(SavedServers.load(context)) }
    var error by remember { mutableStateOf<String?>(null) }
    val onlineStatus = remember { mutableStateMapOf<String, Boolean?>() }

    var showAskNameDialog by remember { mutableStateOf(false) }
    var askNameUrl by remember { mutableStateOf("") }
    var askNameText by remember { mutableStateOf("") }

    var showRenameDialog by remember { mutableStateOf<ServerEntry?>(null) }
    var renameText by remember { mutableStateOf("") }

    var showDeleteDialog by remember { mutableStateOf<ServerEntry?>(null) }

    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        result.contents?.let { scanned ->
            val u = scanned.trim()
            url = u
            error = null
            askNameUrl = u
            askNameText = ""
            showAskNameDialog = true
        }
    }

    fun launchScanner() {
        val options = ScanOptions()
            .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            .setPrompt("Quét QR của server")
            .setBeepEnabled(false)
            .setOrientationLocked(false)
        scanLauncher.launch(options)
    }

    fun checkAllServers() {
        scope.launch {
            savedServers.forEach { s ->
                if (onlineStatus[s.url] == null) {
                    onlineStatus[s.url] = null
                }
            }
            savedServers.forEach { s ->
                val online = SavedServers.checkOnline(s.url)
                onlineStatus[s.url] = online
            }
        }
    }

    LaunchedEffect(Unit) {
        while (isActive) {
            checkAllServers()
            delay(5000)
        }
    }

    fun promptAndJoin(rawUrl: String) {
        val u = rawUrl.trim().trimEnd('/')
        if (u.isEmpty()) {
            error = "Nhập URL trước"
            return
        }
        val fixed = if (!u.startsWith("http")) "http://$u" else u
        askNameUrl = fixed
        askNameText = ""
        showAskNameDialog = true
    }

    fun confirmAddAndJoin() {
        val fixed = askNameUrl
        val nm = askNameText.trim().ifEmpty { fixed }
        scope.launch {
            val online = SavedServers.checkOnline(fixed)
            if (!online) {
                error = "Server đang offline: $fixed"
                showAskNameDialog = false
                return@launch
            }
            SavedServers.add(context, fixed, nm)
            savedServers = SavedServers.load(context)
            showAskNameDialog = false
            onJoined(fixed, nm)
        }
    }

    fun clickSaved(entry: ServerEntry) {
        scope.launch {
            val online = onlineStatus[entry.url] ?: SavedServers.checkOnline(entry.url)
            if (online != true) {
                onlineStatus[entry.url] = false
                error = "Server đang offline: ${entry.name}"
                return@launch
            }
            onJoined(entry.url, entry.name)
        }
    }

    Scaffold(
        containerColor = Color(0xFFF8FAFC),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF6366F1),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                title = { Text("Tham gia Server", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Card nhập URL
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it; error = null },
                        label = { Text("URL server") },
                        placeholder = { Text("http://192.168.1.5:8080") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF6366F1),
                            unfocusedBorderColor = Color(0xFFE2E8F0),
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A),
                            cursorColor = Color(0xFF6366F1)
                        )
                    )

                    if (error != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(error!!, color = Color(0xFFEF4444), fontSize = 13.sp)
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { launchScanner() },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFF6366F1))
                        ) {
                            Text("📷  Quét QR", fontSize = 15.sp, color = Color(0xFF6366F1), fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { promptAndJoin(url) },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1))
                        ) {
                            Text("✅  Tham gia", fontSize = 15.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                "Server đã tham gia:",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Color(0xFF0F172A)
            )
            Spacer(Modifier.height(12.dp))

            if (savedServers.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE0E7FF))
                ) {
                    Text(
                        "Chưa có server nào. Nhập URL hoặc quét QR để tham gia.",
                        fontSize = 13.sp,
                        color = Color(0xFF64748B),
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(savedServers) { entry ->
                        val status = onlineStatus[entry.url]
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Dot online/offline
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when (status) {
                                                true -> Color(0xFF10B981)
                                                false -> Color(0xFFEF4444)
                                                null -> Color(0xFFB0BEC5)
                                            }
                                        )
                                )

                                Spacer(Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        entry.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (status == false) Color(0xFF94A3B8) else Color(0xFF0F172A),
                                        maxLines = 1
                                    )
                                    Text(
                                        entry.url,
                                        fontSize = 11.sp,
                                        color = Color(0xFF94A3B8),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = when (status) {
                                            true -> "Online"
                                            false -> "Offline"
                                            null -> "Đang kiểm tra..."
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = when (status) {
                                            true -> Color(0xFF10B981)
                                            false -> Color(0xFFEF4444)
                                            null -> Color(0xFF94A3B8)
                                        }
                                    )
                                }

                                // Bút
                                BigActionIcon(
                                    icon = Icons.Filled.Edit,
                                    contentDescription = "Đổi tên",
                                    tint = Color(0xFF6366F1),
                                    bgColor = Color(0xFFE0E7FF),
                                    onClick = {
                                        renameText = entry.name
                                        showRenameDialog = entry
                                    }
                                )

                                Spacer(Modifier.width(6.dp))

                                // Thùng rác
                                BigActionIcon(
                                    icon = Icons.Filled.Delete,
                                    contentDescription = "Xóa",
                                    tint = Color(0xFFEF4444),
                                    bgColor = Color(0xFFFEE2E2),
                                    onClick = { showDeleteDialog = entry }
                                )

                                Spacer(Modifier.width(6.dp))

                                // Mũi tên vào
                                BigActionIcon(
                                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Vào",
                                    tint = if (status == false) Color(0xFFB0BEC5) else Color(0xFF10B981),
                                    bgColor = if (status == false)
                                        Color(0xFFF1F5F9)
                                    else Color(0xFFD1FAE5),
                                    enabled = status != false,
                                    onClick = { clickSaved(entry) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog đặt tên
    if (showAskNameDialog) {
        AlertDialog(
            containerColor = Color.White,
            onDismissRequest = { showAskNameDialog = false },
            title = { Text("Đặt tên cho server", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A)) },
            text = {
                Column {
                    Text(
                        "URL: $askNameUrl",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = askNameText,
                        onValueChange = { askNameText = it },
                        label = { Text("Tên server") },
                        placeholder = { Text("VD: PC của An") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF6366F1),
                            unfocusedBorderColor = Color(0xFFE2E8F0),
                            cursorColor = Color(0xFF6366F1)
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { confirmAddAndJoin() },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1))
                ) {
                    Text("Vào server", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAskNameDialog = false }) {
                    Text("Hủy", color = Color(0xFF64748B))
                }
            }
        )
    }

    // Dialog đổi tên
    val renaming = showRenameDialog
    if (renaming != null) {
        AlertDialog(
            containerColor = Color.White,
            onDismissRequest = { showRenameDialog = null },
            title = { Text("Đổi tên server", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A)) },
            text = {
                Column {
                    Text(
                        "URL: ${renaming.url}",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        label = { Text("Tên mới") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF6366F1),
                            unfocusedBorderColor = Color(0xFFE2E8F0),
                            cursorColor = Color(0xFF6366F1)
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        SavedServers.rename(context, renaming.url, renameText)
                        savedServers = SavedServers.load(context)
                        showRenameDialog = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1))
                ) {
                    Text("Lưu", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = null }) {
                    Text("Hủy", color = Color(0xFF64748B))
                }
            }
        )
    }

    // Dialog xóa
    val deleting = showDeleteDialog
    if (deleting != null) {
        AlertDialog(
            containerColor = Color.White,
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("Xóa server?", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A)) },
            text = {
                Text(
                    "Bạn có chắc muốn xóa \"${deleting.name}\" khỏi danh sách?",
                    color = Color(0xFF64748B)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        SavedServers.remove(context, deleting.url)
                        savedServers = SavedServers.load(context)
                        onlineStatus.remove(deleting.url)
                        showDeleteDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Xóa", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("Hủy", color = Color(0xFF64748B))
                }
            }
        )
    }
}

@Composable
private fun BigActionIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    bgColor: Color,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = bgColor,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else Color(0xFFB0BEC5),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
