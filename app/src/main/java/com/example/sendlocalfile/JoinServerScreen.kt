package com.example.sendlocalfile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinServerScreen(
    onBack: () -> Unit,
    onJoined: (String) -> Unit
) {
    val context = LocalContext.current
    var url by remember { mutableStateOf("") }
    var savedServers by remember { mutableStateOf(SavedServers.load(context)) }
    var error by remember { mutableStateOf<String?>(null) }

    // QR scanner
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

    fun join(rawUrl: String) {
        val u = rawUrl.trim().trimEnd('/')
        if (u.isEmpty()) {
            error = "Nhập URL trước"
            return
        }
        val fixed = if (!u.startsWith("http")) "http://$u" else u
        SavedServers.add(context, fixed)
        savedServers = SavedServers.load(context)
        onJoined(fixed)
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
            Text("Server đã tham gia:", fontWeight = FontWeight.Bold)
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
                                Text(
                                    s,
                                    modifier = Modifier.weight(1f),
                                    fontSize = 14.sp
                                )
                                TextButton(onClick = {
                                    SavedServers.remove(context, s)
                                    savedServers = SavedServers.load(context)
                                }) {
                                    Text("Xóa")
                                }
                                Button(onClick = { onJoined(s) }) {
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