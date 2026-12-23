package com.example.sendlocalfile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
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

    // Dialog hỏi tên (dùng cho cả thêm mới + QR)
    var showAskNameDialog by remember { mutableStateOf(false) }
    var askNameUrl by remember { mutableStateOf("") }
    var askNameText by remember { mutableStateOf("") }

    // Dialog đổi tên server đã có
    var showRenameDialog by remember { mutableStateOf<ServerEntry?>(null) }
    var renameText by remember { mutableStateOf("") }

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
        topBar = {
            TopAppBar(
                title = { Text("Tham gia Server") },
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
            OutlinedTextField(
                value = url,
                onValueChange = { url = it; error = null },
                label = { Text("URL server") },
                placeholder = { Text("http://192.168.1.5:8080") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Text(error!!, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { launchScanner() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("📷  Quét QR")
                }
                Button(
                    onClick = { promptAndJoin(url) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("✅  Tham gia")
                }
            }

            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Server đã tham gia:",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text("🔄 Tự động", fontSize = 12.sp)
            }
            Spacer(Modifier.height(8.dp))

            if (savedServers.isEmpty()) {
                Text(
                    "Chưa có server nào. Nhập URL hoặc quét QR để tham gia.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn {
                    items(savedServers) { entry ->
                        val status = onlineStatus[entry.url]
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(10.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .background(
                                            color = when (status) {
                                                true -> Color(0xFF4CAF50)
                                                false -> Color(0xFFF44336)
                                                null -> Color(0xFFBDBDBD)
                                            },
                                            shape = CircleShape
                                        )
                                )

                                Spacer(Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        entry.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (status == false)
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        entry.url,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = when (status) {
                                            true -> "Online"
                                            false -> "Offline"
                                            null -> "Đang kiểm tra..."
                                        },
                                        fontSize = 10.sp,
                                        color = when (status) {
                                            true -> Color(0xFF4CAF50)
                                            false -> Color(0xFFF44336)
                                            null -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        SavedServers.remove(context, entry.url)
                                        savedServers = SavedServers.load(context)
                                        onlineStatus.remove(entry.url)
                                    }
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Xóa",
                                        tint = Color(0xFFF44336)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        renameText = entry.name
                                        showRenameDialog = entry
                                    }
                                ) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "Đổi tên",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }

                                IconButton(
                                    onClick = { clickSaved(entry) },
                                    enabled = status != false
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Vào",
                                        tint = if (status == false)
                                            Color.LightGray
                                        else Color(0xFF4CAF50)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAskNameDialog) {
        AlertDialog(
            onDismissRequest = { showAskNameDialog = false },
            title = { Text("Đặt tên cho server") },
            text = {
                Column {
                    Text(
                        "URL: $askNameUrl",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = askNameText,
                        onValueChange = { askNameText = it },
                        label = { Text("Tên server") },
                        placeholder = { Text("VD: PC của An") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = { confirmAddAndJoin() }) {
                    Text("Vào server")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAskNameDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }

    val renaming = showRenameDialog
    if (renaming != null) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = null },
            title = { Text("Đổi tên server") },
            text = {
                Column {
                    Text(
                        "URL: ${renaming.url}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        label = { Text("Tên mới") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    SavedServers.rename(context, renaming.url, renameText)
                    savedServers = SavedServers.load(context)
                    showRenameDialog = null
                }) {
                    Text("Lưu")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = null }) {
                    Text("Hủy")
                }
            }
        )
    }
}
