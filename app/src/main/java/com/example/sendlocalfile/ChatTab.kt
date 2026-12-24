package com.example.sendlocalfile

import android.app.DownloadManager
import androidx.compose.ui.draw.clip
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

    LaunchedEffect(messages.size, editingMessage) {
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
            .background(Color(0xFFFFF7ED))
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

        // Progress bar khi upload
        if (uploading) {
            Surface(
                color = Color(0xFFFFF7ED),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "📤 Đang gửi: $uploadName",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1F2937),
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                        Text(
                            "${(uploadProgress * 100).toInt()}%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEC4899)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { uploadProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = Color(0xFFEC4899),
                        trackColor = Color(0xFFFBCFE8)
                    )
                }
            }
        }

        // Banner edit
        editingMessage?.let { editMsg ->
            Surface(
                color = Color(0xFFFCE7F3),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "✏️ Đang chỉnh sửa",
                            fontSize = 11.sp,
                            color = Color(0xFFBE185D),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            editMsg.text.take(60),
                            fontSize = 12.sp,
                            color = Color(0xFF6B7280),
                            maxLines = 1
                        )
                    }
                    IconButton(onClick = {
                        editingMessage = null
                        input = ""
                    }) {
                        Text("✕", color = Color(0xFFBE185D), fontSize = 20.sp)
                    }
                }
            }
        }

        // Input bar
        Surface(
            tonalElevation = 6.dp,
            color = Color.White,
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { pickFileLauncher.launch(arrayOf("*/*")) },
                    enabled = connected && !uploading && editingMessage == null,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Filled.AttachFile,
                        contentDescription = "Gửi file",
                        tint = Color(0xFFA855F7)
                    )
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            if (editingMessage != null) "Sửa tin nhắn..." else "Nhập tin nhắn...",
                            color = Color(0xFF9CA3AF)
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFEC4899),
                        unfocusedBorderColor = Color(0xFFFBCFE8),
                        focusedContainerColor = Color(0xFFFFF7ED),
                        unfocusedContainerColor = Color(0xFFFFF7ED),
                        focusedTextColor = Color(0xFF1F2937),
                        unfocusedTextColor = Color(0xFF1F2937),
                        cursorColor = Color(0xFFEC4899)
                    )
                )
                Spacer(Modifier.width(8.dp))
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
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color(0xFFEC4899)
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
    val bg = if (isMine) Color(0xFFEC4899) else Color.White
    val textColor = if (isMine) Color.White else Color(0xFF1F2937)
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.timestamp))

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            if (!isMine) {
                Text(
                    msg.sender,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFA855F7),
                    modifier = Modifier.padding(start = 12.dp, bottom = 3.dp)
                )
            }

            // Bubble
            Box(
                modifier = Modifier
                    .background(
                        color = if (msg.deleted) Color(0xFFF3F4F6) else bg,
                        shape = RoundedCornerShape(18.dp)
                    )
                    .then(
                        if (msg.isFile && !msg.deleted) Modifier.clickable {
                            val fullUrl = if (msg.fileUrl.startsWith("http")) msg.fileUrl
                            else serverBaseUrl + msg.fileUrl
                            onClickFile(fullUrl, msg.fileName)
                        } else Modifier
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                if (msg.deleted) {
                    Text(
                        "🗑️ Tin nhắn đã xóa",
                        color = Color(0xFF9CA3AF),
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Italic
                    )
                } else if (msg.isFile) {
                    Column {
                        Text(
                            "📎 ${msg.fileName}",
                            color = textColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "${msg.fileSize / 1024} KB",
                            color = textColor.copy(alpha = 0.75f),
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
                    Column {
                        Text(msg.text, color = textColor, fontSize = 15.sp)
                        if (msg.edited) {
                            Text(
                                "(đã chỉnh sửa)",
                                color = textColor.copy(alpha = 0.7f),
                                fontSize = 10.sp,
                                fontStyle = FontStyle.Italic
                            )
                        }
                    }
                }
            }

            // 3 nút hiện ngoài — chỉ hiện cho tin chưa xóa
            if (!msg.deleted) {
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Nút COPY — luôn có
                    MiniActionButton(
                        emoji = "📋",
                        contentDescription = "Copy",
                        bgColor = Color(0xFFF3F4F6),
                        onClick = {
                            val copyText = if (msg.isFile) {
                                val fullUrl = if (msg.fileUrl.startsWith("http")) msg.fileUrl
                                else serverBaseUrl + msg.fileUrl
                                fullUrl
                            } else msg.text
                            clipboard.setText(AnnotatedString(copyText))
                            Toast.makeText(context, "Đã copy", Toast.LENGTH_SHORT).show()
                        }
                    )

                    // Nút EDIT — chỉ tin của mình + không phải file
                    if (isMine && !msg.isFile) {
                        Spacer(Modifier.width(4.dp))
                        MiniActionButton(
                            emoji = "✏️",
                            contentDescription = "Chỉnh sửa",
                            bgColor = Color(0xFFE0E7FF),
                            onClick = onEdit
                        )
                    }

                    // Nút DELETE — chỉ tin của mình
                    if (isMine) {
                        Spacer(Modifier.width(4.dp))
                        MiniActionButton(
                            emoji = "🗑️",
                            contentDescription = "Xóa",
                            bgColor = Color(0xFFFEE2E2),
                            onClick = onDelete
                        )
                    }

                    Spacer(Modifier.width(6.dp))
                    Text(
                        time,
                        fontSize = 10.sp,
                        color = Color(0xFF9CA3AF)
                    )
                }
            } else {
                Spacer(Modifier.height(2.dp))
                Text(
                    time,
                    fontSize = 10.sp,
                    color = Color(0xFF9CA3AF),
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
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = bgColor,
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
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

/**
 * Upload file với callback progress 0..1
 */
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

            // Wrap request body để theo dõi progress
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
            val request = Request.Builder()
                .url("$serverBaseUrl/upload")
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

/** RequestBody theo dõi progress upload */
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
