package com.example.proyectoalerta.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectoalerta.ui.components.Header
import com.example.proyectoalerta.ui.theme.GreenOk
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray

@Composable
fun HistoryScreen() {
    val alerts = listOf(
        Triple("Carlos Rivera", "26 oct 2026 · 09:41", "Pendiente"),
        Triple("Lucía Rivera", "26 oct 2026 · 08:12", "Confirmada"),
        Triple("Miguel Rivera", "25 oct 2026 · 19:36", "Confirmada")
    )

    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Historial")
        Text("Cada aviso cuenta", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Alertas más recientes", color = TextGray, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(alerts) { alert ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFFFE6E6)), contentAlignment = Alignment.Center) {
                            Text(alert.first.substring(0, 1), color = PanicRed, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(alert.first, fontWeight = FontWeight.Bold)
                            Text(alert.second, fontSize = 10.sp, color = TextGray)
                            Text(alert.third, fontSize = 10.sp, color = if (alert.third == "Pendiente") PanicRed else GreenOk)
                        }
                    }
                }
            }
        }
    }
}
