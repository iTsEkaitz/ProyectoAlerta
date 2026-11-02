package com.example.proyectoalerta.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectoalerta.ui.components.CustomTextField
import com.example.proyectoalerta.ui.components.Header
import com.example.proyectoalerta.ui.theme.CardGray
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray

@Composable
fun CreateGroupScreen(onBack: () -> Unit) {
    var isCreating by remember { mutableStateOf(true) }
    var groupName by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }

    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Crear o unirse", onBack = onBack)

        // Tabs
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Column(modifier = Modifier.weight(1f).clickable { isCreating = true }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Crear", color = if (isCreating) PanicRed else TextGray, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(if (isCreating) PanicRed else Color.LightGray))
            }
            Column(modifier = Modifier.weight(1f).clickable { isCreating = false }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Unirse", color = if (!isCreating) PanicRed else TextGray, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(if (!isCreating) PanicRed else Color.LightGray))
            }
        }

        if (isCreating) {
            Text("Un espacio para los tuyos", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            CustomTextField(
                label = "Nombre del grupo familiar",
                value = groupName,
                onValueChange = { groupName = it }
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(modifier = Modifier.fillMaxWidth().background(CardGray, RoundedCornerShape(8.dp)).padding(16.dp)) {
                Text("CÓDIGO ÚNICO GENERADO", fontSize = 10.sp, color = TextGray)
                Text("RIV-8K2M", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Compártelo solo con tu familia.", fontSize = 10.sp, color = TextGray, modifier = Modifier.padding(top = 4.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                shape = RoundedCornerShape(50)
            ) {
                Text("Crear grupo", fontWeight = FontWeight.Bold)
            }
        } else {
            Text("Únete a tu familia", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            CustomTextField(
                label = "Código de invitación",
                value = inviteCode,
                onValueChange = { inviteCode = it }
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                shape = RoundedCornerShape(50)
            ) {
                Text("Unirse al grupo", fontWeight = FontWeight.Bold)
            }
        }
    }
}
