package com.example.sendlocalfile

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ChatTab(
    messages: List<ChatMessage>,
    myName: String,
    connected: Boolean,
    serverBaseUrl: String,
    onSendText: (String) -> Unit,
    onSendFile: (ChatMessage) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var uploading by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    val pickFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        uploading = true
        scope.launch {
            val result = uploadFile(context, uri, serverBaseUrl)
            uploading = false
            if (result != null) {
                val msg = ChatMessage(
                    sender = myName,
                    text = "",
                    timestamp = System.currentTimeMillis(),
                    isMine = true,
                    fileUrl = result.url,
                    fileName = result.name,
                    fileSize = result.size
                )
                onSendFile(msg)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (!connected) {
            Surface(color = MaterialTheme.colorScheme.errorContainer) {
                Text(
                    "Chưa kết nối...",
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(messages) { msg ->
                MessageBubble(
                    msg = msg,
                    isMine = msg.sender == myName,
                    serverBaseUrl = serverBaseUrl,
                    onClickFile = { url, name ->
                        downloadFile(context, url, name)
                    }
                )
            }
        }

        if (uploading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Surface(
            tonalElevation = 4.dp,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { pickFileLauncher.launch(arrayOf("*/*")) },
                    enabled = connected && !uploading,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Filled.AttachFile,
                        contentDescription = "Gửi file",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Nhập tin nhắn...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            onSendText(input.trim())
                            input = ""
                        }
                    },
                    enabled = connected && input.isNotBlank(),
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        Icons.Filled.Send,
                        contentDescription = "Gửi",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun MessageBubble(
    msg: ChatMessage,
    isMine: Boolean,
    serverBaseUrl: String,
    onClickFile: (String, String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val bg = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (isMine) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.timestamp))

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            if (!isMine) {
                Text(
                    msg.sender,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp, bottom = 2.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(bg, RoundedCornerShape(18.dp))
                        .then(
                            if (msg.isFile) Modifier.clickable {
                                val fullUrl = if (msg.fileUrl.startsWith("http")) msg.fileUrl
                                else serverBaseUrl + msg.fileUrl
                                onClickFile(fullUrl, msg.fileName)
                            } else Modifier
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (msg.isFile) {
                        Column {
                            Text(
                                "📎 ${msg.fileName}",
                                color = textColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "${msg.fileSize / 1024} KB",
                                color = textColor.copy(alpha = 0.8f),
                                fontSize = 11.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "⬇️ Nhấn để tải xuống",
                                color = textColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else {
                        Text(msg.text, color = textColor, fontSize = 15.sp)
                    }
                }

                Spacer(Modifier.width(4.dp))

                IconButton(
                    onClick = {
                        val copyText = if (msg.isFile) {
                            val fullUrl = if (msg.fileUrl.startsWith("http")) msg.fileUrl
                            else serverBaseUrl + msg.fileUrl
                            fullUrl
                        } else {
                            msg.text
                        }
                        clipboard.setText(AnnotatedString(copyText))
                        Toast.makeText(context, "Đã copy", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Text("📋", fontSize = 14.sp)
                }
            }
            Text(
                time,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

private fun downloadFile(context: Context, url: String, fileName: String) {
    try {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val uri = Uri.parse(url)
        val request = DownloadManager.Request(uri)
            .setTitle(fileName)
            .setDescription("Đang tải file...")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)
        dm.enqueue(request)
        Toast.makeText(context, "Đang tải: $fileName", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        e.printStackTrace()
        Toast.makeText(context, "Lỗi tải: ${e.message}", Toast.LENGTH_LONG).show()
    }
}

data class UploadResult(val url: String, val name: String, val size: Long)

suspend fun uploadFile(context: Context, uri: Uri, serverBaseUrl: String): UploadResult? {
    return withContext(Dispatchers.IO) {
        try {
            val name = queryName(context, uri) ?: "file_${System.currentTimeMillis()}"
            val tmpFile = File(context.cacheDir, "up_${System.currentTimeMillis()}_${name.replace("/", "_")}")
            context.contentResolver.openInputStream(uri)?.use { input ->
                tmpFile.outputStream().use { output -> input.copyTo(output) }
            }

            val client = OkHttpClient()
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("name", name)
                .addFormDataPart("file", name, tmpFile.asRequestBody())
                .build()
            val request = Request.Builder()
                .url("$serverBaseUrl/upload")
                .post(body)
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val url = resp.body?.string()?.trim() ?: return@withContext null
                UploadResult(url, name, tmpFile.length())
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

private fun queryName(context: Context, uri: Uri): String? {
    var name: String? = null
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && cursor.moveToFirst()) name = cursor.getString(idx)
    }
    return name
}
