package com.example.sendlocalfile

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.net.Inet4Address
import java.net.NetworkInterface

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SendScreen()
                }
            }
        }
    }
}

@Composable
fun SendScreen() {
    val context = LocalContext.current
    var files by remember { mutableStateOf(listOf<FileServer.SharedFile>()) }
    var server by remember { mutableStateOf<FileServer?>(null) }
    var running by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf("") }

    val pickFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        val added = uris.mapNotNull { FileServer.copyToCache(context, it) }
        files = files + added
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Send Local File", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { pickFilesLauncher.launch(arrayOf("*/*")) },
                enabled = !running
            ) {
                Text("➕ Add files")
            }
            Button(
                onClick = {
                    if (running) {
                        server?.stop()
                        server = null
                        running = false
                        url = ""
                    } else {
                        if (files.isNotEmpty()) {
                            val s = FileServer(8080, files)
                            try {
                                s.start()
                                server = s
                                running = true
                                url = "http://${getLocalIpAddress()}:8080"
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    }
                },
                enabled = files.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (running) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            ) {
                Text(if (running) "⏹ Stop" else "▶ Start server")
            }
        }

        Spacer(Modifier.height(16.dp))

        if (running) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("🌐 Open in browser:", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(url, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Cùng WiFi với máy này. Mở link trên để tải file.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        Text("Files (${files.size}):", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(files) { f ->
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(f.name, fontWeight = FontWeight.Medium)
                            Text(
                                "${f.size / 1024} KB",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!running) {
                            TextButton(onClick = { files = files - f }) {
                                Text("Remove")
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Lấy IP WiFi của máy (IPv4, không loopback) */
fun getLocalIpAddress(): String {
    return try {
        NetworkInterface.getNetworkInterfaces().toList()
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .firstOrNull { !it.isLoopbackAddress && it.isSiteLocalAddress }
            ?.hostAddress ?: "127.0.0.1"
    } catch (e: Exception) {
        "127.0.0.1"
    }
}