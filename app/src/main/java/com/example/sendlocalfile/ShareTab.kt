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
    url: String,          // WebSocket URL (dùng cho app join) — port 8080
    httpUrl: String,      // HTTP URL (dùng cho browser) — port 8081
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

        // Link mở browser (HTTP)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "🌐 Link mở trên trình duyệt (tải file)",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(httpUrl, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { clipboard.setText(AnnotatedString(httpUrl)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("📋  Copy link browser")
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Link cho app khác tham gia (WebSocket)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "📱 Link cho app tham gia (WebSocket)",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(url, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { clipboard.setText(AnnotatedString(url)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("📋  Copy link app")
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // QR dùng URL WebSocket để app scan join
        Text("📱 Mã QR (cho app tham gia)", fontWeight = FontWeight.Bold)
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
            "Người khác quét QR này bằng app → Tham gia",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(24.dp))

        if (isHost) {
            Text(
                "💡 Bạn có thể: (1) người khác cài app → quét QR để join, hoặc (2) mở link browser ở trên để tải file",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}
