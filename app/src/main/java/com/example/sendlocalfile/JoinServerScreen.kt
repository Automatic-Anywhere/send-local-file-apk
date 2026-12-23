package com.example.sendlocalfile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinServerScreen(
    onBack: () -> Unit,
    onJoined: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var savedServers by remember { mutableStateOf(SavedServers.load(context)) }
    var error by remember { mutableStateOf<String?>(null) }
    val onlineStatus = remember { mutableStateMapOf<String, Boolean?>() }
    var checking by remember { mutableStateOf(false) }

    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        result.contents?.let { scanned ->
            url = scanned.trim()
            error = null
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

    // Kiểm tra online tất cả server cùng lúc
    fun checkAllServers() {
        checking = true
        scope.launch {
            savedServers.forEach { s ->
                onlineStatus[s] = null  // đang kiểm tra
            }
            savedServers.forEach { s ->
                val online = SavedServers.checkOnline(s)
                onlineStatus[s] = online
            }
            checking = false
        }
    }

    // Tự động check khi mở màn hình hoặc khi danh sách thay đổi
    LaunchedEffect(savedServers) {
        checkAllServers()
    }

    fun join(rawUrl: String) {
        val u = rawUrl.trim().trimEnd('/')
        if (u.isEmpty()) {
            error = "Nhập URL trước"
            return
        }
        val fixed = if (!u.startsWith("http")) "http://$u" else u
        scope.launch {
            val online = SavedServers.checkOnline(fixed)
            if (!online) {
                error = "Server đang offline: $fixed"
                return@launch
            }
            SavedServers.add(context, fixed)
            savedServers = SavedServers.load(context)
            onJoined(fixed)
        }
    }

    fun clickSaved(s: String) {
        scope.launch {
            val online = onlineStatus[s] ?: SavedServers.checkOnline(s)
            if (online != true) {
                onlineStatus[s] = false
                error = "Server đang offline: $s"
                return@launch
            }
            onJoined(s)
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
                    onClick = { join(url) },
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
                TextButton(onClick = { checkAllServers() }, enabled = !checking) {
                    Text(if (checking) "Đang kiểm tra..." else "🔄 Làm mới")
                }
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
                    items(savedServers) { s ->
                        val status = onlineStatus[s]  // null=checking, true=online, false=offline
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(12.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Đèn xanh/đỏ
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .background(
                                            color = when (status) {
                                                true -> Color(0xFF4CAF50)   // xanh lá
                                                false -> Color(0xFFF44336)  // đỏ
                                                null -> Color(0xFFBDBDBD)   // xám (đang kiểm tra)
                                            },
                                            shape = androidx.compose.foundation.shape.CircleShape
                                        )
                                )

                                Spacer(Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        s,
                                        fontSize = 14.sp,
                                        color = if (status == false)
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when (status) {
                                            true -> "Online"
                                            false -> "Offline"
                                            null -> "Đang kiểm tra..."
                                        },
                                        fontSize = 11.sp,
                                        color = when (status) {
                                            true -> Color(0xFF4CAF50)
                                            false -> Color(0xFFF44336)
                                            null -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }

                                TextButton(onClick = {
                                    SavedServers.remove(context, s)
                                    savedServers = SavedServers.load(context)
                                    onlineStatus.remove(s)
                                }) {
                                    Text("Xóa")
                                }
                                Button(
                                    onClick = { clickSaved(s) },
                                    enabled = status != false
                                ) {
                                    Text("Vào")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
