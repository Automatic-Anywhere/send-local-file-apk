package com.example.sendlocalfile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeScreen(
    onCreateServer: () -> Unit,
    onJoinServer: () -> Unit
) {
    val context = LocalContext.current
    // Tên người dùng cho cả 2 chế độ — hiển thị trước khi vào
    var hostName by remember { mutableStateOf(loadOrCreateUserName(context, true)) }
    var clientName by remember { mutableStateOf(loadOrCreateUserName(context, false)) }

    var showEditHost by remember { mutableStateOf(false) }
    var showEditClient by remember { mutableStateOf(false) }
    var editText by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF6366F1),
                        Color(0xFF8B5CF6),
                        Color(0xFFF8FAFC)
                    ),
                    startY = 0f,
                    endY = 1400f
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Send Local File",
                fontSize = 38.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Chia sẻ file & chat trong mạng LAN",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.92f),
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(56.dp))

            // Card chọn chế độ
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {

                    // ===== TẠO SERVER =====
                    Text(
                        "Tạo Server",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF64748B)
                    )
                    Spacer(Modifier.height(8.dp))

                    // Ô tên người dùng cho chế độ tạo server
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = hostName,
                            onValueChange = {
                                hostName = it
                                saveUserName(context, it, true)
                            },
                            modifier = Modifier.weight(1f),
                            label = { Text("Tên của bạn (chủ server)") },
                            placeholder = { Text("VD: An, Bình...") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF6366F1),
                                unfocusedBorderColor = Color(0xFFE2E8F0)
                            )
                        )
                    }

                    Button(
                        onClick = {
                            if (hostName.trim().isEmpty()) {
                                hostName = "Host"
                                saveUserName(context, "Host", true)
                            }
                            onCreateServer()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF6366F1)
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 4.dp
                        )
                    ) {
                        Text(
                            "🖥️  Tạo Server",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    // ===== THAM GIA SERVER =====
                    Text(
                        "Tham gia Server",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF64748B)
                    )
                    Spacer(Modifier.height(8.dp))

                    // Ô tên người dùng cho chế độ tham gia
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = clientName,
                            onValueChange = {
                                clientName = it
                                saveUserName(context, it, false)
                            },
                            modifier = Modifier.weight(1f),
                            label = { Text("Tên của bạn") },
                            placeholder = { Text("VD: An, Bình...") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF6366F1),
                                unfocusedBorderColor = Color(0xFFE2E8F0)
                            )
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (clientName.trim().isEmpty()) {
                                val def = "Client-${(1000..9999).random()}"
                                clientName = def
                                saveUserName(context, def, false)
                            }
                            onJoinServer()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFF6366F1)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFF6366F1)
                        )
                    ) {
                        Text(
                            "📱  Tham gia Server",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6366F1)
                        )
                    }
                }
            }
        }
    }
}
