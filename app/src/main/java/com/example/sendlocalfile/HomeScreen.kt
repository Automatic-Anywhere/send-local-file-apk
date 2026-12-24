package com.example.sendlocalfile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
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
    var userName by remember { mutableStateOf(loadUserName(context)) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFEF3C7),
                        Color(0xFFFBCFE8),
                        Color(0xFFDDD6FE),
                        Color(0xFFBAE6FD)
                    )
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
                fontSize = 42.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFEC4899)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "✨ Chia sẻ file & chat trong LAN ✨",
                fontSize = 15.sp,
                color = Color(0xFF6B21A8),
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(48.dp))

            // Card nhập tên
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Person,
                            contentDescription = null,
                            tint = Color(0xFFEC4899),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Tên của bạn",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1F2937)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = userName,
                        onValueChange = {
                            userName = it
                            saveUserName
                            saveUserName(context, it)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("VD: An, Bình...", color = Color(0xFF9CA3AF)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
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
                }
            }

            Spacer(Modifier.height(20.dp))

            // Card 2 nút
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Button(
                        onClick = {
                            val finalName = userName.trim().ifEmpty {
                                val def = "Host"
                                userName = def
                                saveUserName(context, def)
                                def
                            }
                            saveUserName(context, finalName)
                            onCreateServer()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFEC4899)
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
                    ) {
                        Text(
                            "🖥️  Tạo Server",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = {
                            val finalName = userName.trim().ifEmpty {
                                val def = "Client-${(1000..9999).random()}"
                                userName = def
                                saveUserName(context, def)
                                def
                            }
                            saveUserName(context, finalName)
                            onJoinServer()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFA855F7)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFFA855F7)
                        )
                    ) {
                        Text(
                            "📱  Tham gia Server",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFA855F7)
                        )
                    }
                }
            }
        }
    }
}
