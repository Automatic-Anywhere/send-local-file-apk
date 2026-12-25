package com.example.sendlocalfile

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.OpenableColumns
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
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
    onSendFile: (ChatMessage) -> Unit,
    onEditMessage: (String, String) -> Unit,
    onDeleteMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var uploading by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableStateOf(0f) }
    var uploadName by remember { mutableStateOf("") }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(
        messages.size,
        editingMessage
    ) {
        if (messages.isNotEmpty() && editingMessage == null) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val pickFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        uploading = true
        uploadProgress = 0f
        uploadName = queryName(context, uri) ?: "file"
        scope.launch {
            val result = uploadFileWithProgress(
                context = context,
                uri = uri,
                serverBaseUrl = serverBaseUrl,
                onProgress = { p -> uploadProgress = p }
            )
            uploading = false
            uploadProgress = 0f
            uploadName = ""
            if (result != null) {
                val msg = ChatMessage(
                    id = UUID.randomUUID().toString(),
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
            .background(Color(0xFFF8FAFC))
    ) {
        if (!connected) {
            Surface(color = Color(0xFFEF4444)) {
                Text(
                    "Mất kết nối server...",
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    fontSize = 12.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            items(messages, key = { it.id.ifEmpty { it.timestamp.toString() + it.sender } }) { msg ->
                MessageBubble(
                    msg = msg,
                    isMine = msg.sender == myName,
                    serverBaseUrl = serverBaseUrl,
                    onClickFile = { url, name -> downloadFile(context, url, name) },
                    onEdit = { editingMessage = msg },
                    onDelete = { onDeleteMessage(msg.id) }
                )
            }
        }

        if (uploading) {
            Surface(
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "📤 Đang gửi: $uploadName",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF0F172A),
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                        Text(
                            "${(uploadProgress * 100).toInt()}%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6366F1)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { uploadProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = Color(0xFF6366F1),
                        trackColor = Color(0xFFE0E7FF)
                    )
                }
            }
        }

        editingMessage?.let { editMsg ->
            Surface(
                color = Color(0xFFEDE9FE),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("✏️", fontSize = 16.sp)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Đang chỉnh sửa",
                            fontSize = 11.sp,
                            color = Color(0xFF5B21B6),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            editMsg.text.take(50),
                            fontSize = 12.sp,
                            color = Color(0xFF5B21B6),
                            maxLines = 1
                        )
                    }
                    IconButton(onClick = {
                        editingMessage = null
                        input = ""
                    }) {
                        Text("✕", color = Color(0xFF5B21B6), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Surface(
            color = Color(0xFFF8FAFC),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(24.dp))
                        .border(
                            2.dp,
                            if (editingMessage != null) Color(0xFF6366F1) else Color(0xFFE2E8F0),
                            RoundedCornerShape(24.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { pickFileLauncher.launch(arrayOf("*/*")) },
                        enabled = connected && !uploading && editingMessage == null,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            Icons.Filled.AttachFile,
                            contentDescription = "Gửi file",
                            tint = Color(0xFF8B5CF6)
                        )
                    }
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                if (editingMessage != null) "Sửa tin nhắn..." else "Nhập tin nhắn...",
                                color = Color(0xFF94A3B8)
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A),
                            cursorColor = Color(0xFF6366F1)
                        )
                    )
                    Spacer(Modifier.width(4.dp))
                    FilledIconButton(
                        onClick = {
                            if (input.isNotBlank()) {
                                val editing = editingMessage
                                if (editing != null) {
                                    onEditMessage(editing.id, input.trim())
                                    editingMessage = null
                                } else {
                                    onSendText(input.trim())
                                }
                                input = ""
                            }
                        },
                        enabled = connected && input.isNotBlank(),
                        modifier = Modifier.size(44.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color(0xFF6366F1)
                        )
                    ) {
                        Icon(
                            if (editingMessage != null) Icons.Filled.Edit else Icons.Filled.Send,
                            contentDescription = if (editingMessage != null) "Lưu" else "Gửi",
                            tint = Color.White
                        )
                    }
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
    onClickFile: (String, String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.timestamp))
    val senderInitial = if (msg.sender.isNotEmpty()) msg.sender.first().uppercase() else "?"

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            if (!isMine && !msg.deleted) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF8B5CF6), Color(0xFFEC4899))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            senderInitial,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        msg.sender,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF8B5CF6)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(
                        RoundedCornerShape(
                            topStart = 20.dp,
                            topEnd = 20.dp,
                            bottomStart = if (isMine) 20.dp else 6.dp,
                            bottomEnd = if (isMine) 6.dp else 20.dp
                        )
                    )
                    .background(
                        if (msg.deleted) Color(0xFFF1F5F9)
                        else if (isMine) Color(0xFF6366F1)
                        else Color.White
                    )
                    .then(
                        if (!isMine && !msg.deleted)
                            Modifier.border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
                        else Modifier
                    )
                    .then(
                        if (msg.isFile && !msg.deleted) Modifier.clickable {
                            var fullUrl = msg.fileUrl
                            if (!fullUrl.startsWith("http")) {
                                fullUrl = if (serverBaseUrl.endsWith("/")) serverBaseUrl + fullUrl.trimStart('/')
                                else serverBaseUrl + "/" + fullUrl.trimStart('/')
                            }
                            onClickFile(fullUrl, msg.fileName)
                        } else Modifier
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                val textColor = if (isMine) Color.White else Color(0xFF0F172A)
                if (msg.deleted) {
                    Text(
                        "🗑️  Tin nhắn đã xóa",
                        color = Color(0xFF94A3B8),
                        fontSize = 13.sp,
                        fontStyle = FontStyle.Italic
                    )
                } else if (msg.isFile) {
                    Column {
                        Text(
                            "📎 ${msg.fileName}",
                            color = textColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${msg.fileSize / 1024} KB",
                            color = textColor.copy(alpha = 0.75f),
                            fontSize = 11.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "⬇️  Nhấn để tải xuống",
                            color = textColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Text(msg.text, color = textColor, fontSize = 13.sp)
                }
            }

            if (!msg.deleted) {
                Spacer(Modifier.height(5.dp))
                Row(
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniActionButton(
                        emoji = "📋",
                        contentDescription = "Copy",
                        bgColor = Color.White,
                        borderColor = Color(0xFFE2E8F0),
                        onClick = {
                            var copyText: String
                            if (msg.isFile) {
                                copyText = msg.fileUrl
                                if (!copyText.startsWith("http")) {
                                    copyText = if (serverBaseUrl.endsWith("/")) serverBaseUrl + copyText.trimStart('/')
                                    else serverBaseUrl + "/" + copyText.trimStart('/')
                                }
                            } else {
                                copyText = msg.text
                            }
                            clipboard.setText(AnnotatedString(copyText))
                            Toast.makeText(context, "Đã copy: $copyText", Toast.LENGTH_SHORT).show()
                        }
                    )

                    if (isMine && !msg.isFile) {
                        Spacer(Modifier.width(4.dp))
                        MiniActionButton(
                            emoji = "✏️",
                            contentDescription = "Chỉnh sửa",
                            bgColor = Color(0xFFDDD6FE),
                            borderColor = Color.Transparent,
                            onClick = onEdit
                        )
                    }

                    if (isMine) {
                        Spacer(Modifier.width(4.dp))
                        MiniActionButton(
                            emoji = "🗑️",
                            contentDescription = "Xóa",
                            bgColor = Color(0xFFFEE2E2),
                            borderColor = Color.Transparent,
                            onClick = onDelete
                        )
                    }

                    Spacer(Modifier.width(8.dp))
                    Text(
                        time,
                        fontSize = 10.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
            } else {
                Spacer(Modifier.height(3.dp))
                Text(
                    time,
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniActionButton(
    emoji: String,
    contentDescription: String,
    bgColor: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = bgColor,
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .then(
                if (borderColor != Color.Transparent)
                    Modifier.border(1.dp, borderColor, CircleShape)
                else Modifier
            )
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                emoji,
                fontSize = 13.sp
            )
        }
    }
}

private fun downloadFile(context: Context, url: String, fileName: String) {
    try {
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            Toast.makeText(context, "❌ URL không hợp lệ: $url", Toast.LENGTH_LONG).show()
            return
        }

        val safeName = fileName
            .replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
            .take(80)
            .ifEmpty { "download_${System.currentTimeMillis()}" }

        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val uri = Uri.parse(url)

        val request = DownloadManager.Request(uri)
            .setTitle(fileName)
            .setDescription("Đang tải file...")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)
            .setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS, safeName
            )

        val downloadId = dm.enqueue(request)
        Toast.makeText(context, "⬇️ Đang tải: $fileName", Toast.LENGTH_SHORT).show()
        Log.d("DownloadMgr", "Enqueued: id=$downloadId url=$url")
    } catch (e: Exception) {
        e.printStackTrace()
        Toast.makeText(context, "❌ Lỗi tải: ${e.message}", Toast.LENGTH_LONG).show()
    }
}

data class UploadResult(val url: String, val name: String, val size: Long)

suspend fun uploadFileWithProgress(
    context: Context,
    uri: Uri,
    serverBaseUrl: String,
    onProgress: (Float) -> Unit
): UploadResult? {
    return withContext(Dispatchers.IO) {
        try {
            val name = queryName(context, uri) ?: "file_${System.currentTimeMillis()}"
            val tmpFile = File(context.cacheDir, "up_${System.currentTimeMillis()}_${name.replace("/", "_")}")
            context.contentResolver.openInputStream(uri)?.use { input ->
                tmpFile.outputStream().use { output -> input.copyTo(output) }
            }

            val fileSize = tmpFile.length()

            val fileBody = ProgressRequestBody(
                file = tmpFile,
                contentType = "application/octet-stream".toMediaType(),
                onProgress = onProgress
            )

            val client = OkHttpClient()
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("name", name)
                .addFormDataPart("file", name, fileBody)
                .build()
            val uploadUrl = if (serverBaseUrl.endsWith("/")) "${serverBaseUrl}upload"
            else "${serverBaseUrl}/upload"
            val request = Request.Builder()
                .url(uploadUrl)
                .post(body)
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val url = resp.body?.string()?.trim() ?: return@withContext null
                onProgress(1f)
                UploadResult(url, name, fileSize)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

class ProgressRequestBody(
    private val file: File,
    private val contentType: okhttp3.MediaType,
    private val onProgress: (Float) -> Unit
) : RequestBody() {
    override fun contentType(): okhttp3.MediaType = contentType

    override fun contentLength(): Long = file.length()

    override fun writeTo(sink: okio.BufferedSink) {
        val fileSize = file.length()
        var uploaded = 0L
        val buffer = ByteArray(8192)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                sink.write(buffer, 0, read)
                uploaded += read
                if (fileSize > 0) {
                    onProgress(uploaded.toFloat() / fileSize.toFloat())
                }
            }
        }
        onProgress(1f)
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
