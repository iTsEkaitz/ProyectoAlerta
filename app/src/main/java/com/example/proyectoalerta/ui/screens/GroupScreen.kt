package com.example.proyectoalerta.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectoalerta.ui.components.Header
import com.example.proyectoalerta.ui.theme.CardGray
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray

@Composable
fun GroupScreen(onCreateGroupClick: () -> Unit) {
    val members = listOf("Ana Rivera", "Carlos Rivera", "Lucía Rivera", "Miguel Rivera")
    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Grupo familiar")
        Text("Familia Rivera", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Código RIV-8K2M", color = TextGray, fontSize = 12.sp)

        Spacer(modifier = Modifier.height(8.dp))
        Text("Solo tú, como creadora, puedes agregar o eliminar miembros.", color = TextGray, fontSize = 10.sp, modifier = Modifier.background(CardGray, RoundedCornerShape(4.dp)).padding(8.dp))

        Spacer(modifier = Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
            items(members) { member ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFFFE6E6)), contentAlignment = Alignment.Center) {
                        Text(member.substring(0, 1), color = PanicRed, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(member, fontWeight = FontWeight.Bold)
                        Text(if (member == "Ana Rivera") "Tú · Creadora" else "Miembro", fontSize = 10.sp, color = if (member == "Ana Rivera") PanicRed else TextGray)
                    }
                }
                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
            }
        }

        Button(
            onClick = { },
            modifier = Modifier.fillMaxWidth().height(50.dp).padding(bottom = 8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
            shape = RoundedCornerShape(50)
        ) {
            Text("Agregar miembro", fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = onCreateGroupClick, modifier = Modifier.fillMaxWidth()) {
            Text("Crear o unirse a otro grupo", color = TextGray, fontSize = 12.sp)
        }
    }
}
