package com.example.proyectoalerta.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectoalerta.ui.components.Header
import com.example.proyectoalerta.ui.theme.CardGray
import com.example.proyectoalerta.ui.theme.GreenOk
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray

@Composable
fun ConfigScreen() {
    var isBluetoothEnabled by remember { mutableStateOf(true) }
    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Configuración IoT")
        Text("Conexión del Arduino", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(CardGray).padding(4.dp)) {
            Button(
                onClick = { isBluetoothEnabled = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isBluetoothEnabled) Color(0xFFFFE3E4) else Color.Transparent,
                    contentColor = if (isBluetoothEnabled) PanicRed else TextGray
                ),
                shape = RoundedCornerShape(50)
            ) { Text("Bluetooth", fontSize = 12.sp) }

            Button(
                onClick = { isBluetoothEnabled = false },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (!isBluetoothEnabled) Color(0xFFFFE3E4) else Color.Transparent,
                    contentColor = if (!isBluetoothEnabled) PanicRed else TextGray
                ),
                shape = RoundedCornerShape(50)
            ) { Text("WiFi", fontSize = 12.sp) }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Dispositivos vinculados · 2", fontWeight = FontWeight.Bold, fontSize = 14.sp)

        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DeveloperBoard, contentDescription = null, tint = PanicRed)
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Arduino Casa", fontWeight = FontWeight.Bold)
                    Text("Conectado por Bluetooth", color = GreenOk, fontSize = 12.sp)
                }
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = GreenOk)
            }
        }
    }
}
