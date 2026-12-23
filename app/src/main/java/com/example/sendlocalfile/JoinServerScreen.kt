package com.example.sendlocalfile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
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
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it; error = null },
                        label = { Text("URL server") },
                        placeholder = { Text("http://192.168.1.5:8080") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (error != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(error!!, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { launchScanner() },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("📷  Quét QR", fontSize = 15.sp)
                        }
                        Button(
                            onClick = { promptAndJoin(url) },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("✅  Tham gia", fontSize = 15.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                "Server đã tham gia:",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(12.dp))

            if (savedServers.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text(
                        "Chưa có server nào. Nhập URL hoặc quét QR để tham gia.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(savedServers) { entry ->
                        val status = onlineStatus[entry.url]
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            color = when (status) {
                                                true -> Color(0xFF4CAF50)
                                                false -> Color(0xFFF44336)
                                                null -> Color(0xFFBDBDBD)
                                            },
                                            shape = CircleShape
                                        )
                                )

                                Spacer(Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        entry.name,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (status == false)
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        entry.url,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = when (status) {
                                            true -> "Online"
                                            false -> "Offline"
                                            null -> "Đang kiểm tra..."
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = when (status) {
                                            true -> Color(0xFF4CAF50)
                                            false -> Color(0xFFF44336)
                                            null -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }

                                // Bút (đổi tên)
                                BigActionIcon(
                                    icon = Icons.Filled.Edit,
                                    contentDescription = "Đổi tên",
                                    tint = MaterialTheme.colorScheme.primary,
                                    bgColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    onClick = {
                                        renameText = entry.name
                                        showRenameDialog = entry
                                    }
                                )

                                Spacer(Modifier.width(6.dp))

                                // Thùng rác (xóa)
                                BigActionIcon(
                                    icon = Icons.Filled.Delete,
                                    contentDescription = "Xóa",
                                    tint = Color(0xFFF44336),
                                    bgColor = Color(0xFFF44336).copy(alpha = 0.12f),
                                    onClick = { showDeleteDialog = entry }
                                )

                                Spacer(Modifier.width(6.dp))

                                // Mũi tên vào
                                BigActionIcon(
                                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Vào",
                                    tint = if (status == false) Color.Gray else Color(0xFF4CAF50),
                                    bgColor = if (status == false)
                                        Color.Gray.copy(alpha = 0.15f)
                                    else Color(0xFF4CAF50).copy(alpha = 0.15f),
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

    if (showAskNameDialog) {
        AlertDialog(
            onDismissRequest = { showAskNameDialog = false },
            title = { Text("Đặt tên cho server", fontWeight = FontWeight.Bold) },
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
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { confirmAddAndJoin() },
                    shape = RoundedCornerShape(12.dp)
                ) {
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
            title = { Text("Đổi tên server", fontWeight = FontWeight.Bold) },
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
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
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
                    shape = RoundedCornerShape(12.dp)
                ) {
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

    val deleting = showDeleteDialog
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("Xóa server?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Bạn có chắc muốn xóa \"${deleting.name}\" khỏi danh sách?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        SavedServers.remove(context, deleting.url)
                        savedServers = SavedServers.load(context)
                        onlineStatus.remove(deleting.url)
                        showDeleteDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF44336)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Xóa")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("Hủy")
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
            .size(44.dp)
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
                tint = if (enabled) tint else Color.Gray,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
