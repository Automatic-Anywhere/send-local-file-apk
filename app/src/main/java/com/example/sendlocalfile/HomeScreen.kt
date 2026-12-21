package com.example.sendlocalfile

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeScreen(
    onCreateServer: () -> Unit,
    onJoinServer: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Send Local File", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Chia sẻ file & chat trong mạng LAN", fontSize = 14.sp)
        Spacer(Modifier.height(48.dp))

        Button(
            onClick = onCreateServer,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            Text("🖥️  Tạo Server", fontSize = 18.sp)
        }

        Spacer(Modifier.height(16.dp))

        OutlinedButton(
            onClick = onJoinServer,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            Text("📱  Tham gia Server", fontSize = 18.sp)
        }
    }
}