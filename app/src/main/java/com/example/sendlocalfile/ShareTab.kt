package com.example.sendlocalfile

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ShareTab(
    url: String,
    isHost: Boolean
) {
    val clipboard = LocalClipboardManager.current
    val qrBitmap = remember(url) { QRHelper.generate(url, 512) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            if (isHost) "Chia sẻ server của bạn" else "Server đã tham gia",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(16.dp))

        // Link
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("🔗 Link local", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(url, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { clipboard.setText(AnnotatedString(url)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("📋  Copy link")
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // QR
        Text("📱 Mã QR", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Card {
            Image(
                bitmap = qrBitmap.asImageBitmap(),
                contentDescription = "QR code",
                modifier = Modifier
                    .padding(12.dp)
                    .size(280.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Người khác quét QR này để tham gia server",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(24.dp))

        if (isHost) {
            Text(
                "💡 Trên điện thoại khác: mở app này → Tham gia Server → Quét QR",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}