package com.example.proyectoalerta.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectoalerta.ble.BleManager
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.viewmodel.AlertViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

@Composable
fun AlertScreen(
    bleManager: BleManager,
    onConfirm: () -> Unit,
    alertViewModel: AlertViewModel = viewModel()
) {
    var seconds by remember { mutableIntStateOf(15) }
    var confirmed by remember { mutableStateOf(false) }

    val db = FirebaseFirestore.getInstance()
    val selectedGroupId = GroupSession.selectedGroupId
    val currentUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    var emisorNombre by remember { mutableStateOf("Alguien") }
    var origenAlerta by remember { mutableStateOf("app") }
    var currentAlertId by remember { mutableStateOf("") }

    // Escuchar la última alerta pendiente del grupo actual en Firestore
    DisposableEffect(selectedGroupId) {
        val listener = if (selectedGroupId.isNotEmpty()) {
            db.collection("alertas")
                .whereEqualTo("grupoId", selectedGroupId)
                .whereEqualTo("estado", "pendiente")
                .addSnapshotListener { snapshot, error ->
                    if (error == null && snapshot != null && !snapshot.isEmpty) {
                        val latestDoc = snapshot.documents.maxByOrNull { it.getTimestamp("timestamp")?.seconds ?: 0L }
                        if (latestDoc != null) {
                            currentAlertId = latestDoc.id
                            emisorNombre = latestDoc.getString("emisorNombre") ?: "Alguien"
                            origenAlerta = latestDoc.getString("origen") ?: "app"
                        }
                    } else {
                        currentAlertId = ""
                        db.collection("usuarios").document(currentUid).get()
                            .addOnSuccessListener { doc ->
                                emisorNombre = doc.getString("nombre")
                                    ?: doc.getString("nombreCompleto")
                                    ?: FirebaseAuth.getInstance().currentUser?.displayName
                                    ?: "Usuario"
                            }
                    }
                }
        } else {
            val currentName = FirebaseAuth.getInstance().currentUser?.displayName
                ?: FirebaseAuth.getInstance().currentUser?.email?.substringBefore("@")
                ?: "Usuario"
            emisorNombre = currentName
            null
        }

        onDispose {
            listener?.remove()
        }
    }

    LaunchedEffect(seconds, confirmed) {
        if (seconds > 0 && !confirmed) {
            delay(1.seconds)
            seconds--
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(PanicRed).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Alerta de emergencia", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
            Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White)
        }
        Spacer(modifier = Modifier.height(32.dp))
        Text("AYUDA SOLICITADA", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(
            if (origenAlerta == "arduino") "Dispositivo Arduino BLE" else "Quién presionó",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 14.sp
        )
        Text(
            emisorNombre,
            color = Color.White,
            fontSize = if (emisorNombre.length > 15) 24.sp else 32.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(180.dp).clip(CircleShape).border(4.dp, Color.White, CircleShape)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (confirmed) "✓" else "${seconds}s",
                    color = Color.White,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (confirmed) "confirmado" else "para confirmar",
                    color = Color.White,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
        Text(
            if (confirmed) "Recepción confirmada" else "Hazle saber que estás aquí",
            color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold
        )
        Text(
            "Confirma la recepción y contacta a $emisorNombre.",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                if (currentAlertId.isNotEmpty()) {
                    alertViewModel.confirmAlert(
                        alertaId = currentAlertId,
                        onSuccess = {
                            bleManager.confirmarRecepcion() // envía 0x03 al Arduino
                            confirmed = true
                        },
                        onError = {
                            bleManager.confirmarRecepcion()
                            confirmed = true
                        }
                    )
                } else {
                    bleManager.confirmarRecepcion()
                    confirmed = true
                }
            },
            enabled = !confirmed,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = PanicRed),
            shape = RoundedCornerShape(50)
        ) {
            Text(if (confirmed) "✓ Confirmado" else "Confirmar recepción", fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = {
            bleManager.apagarAlarma()             // envía 0x00 al Arduino → apaga LED
            onConfirm()
        }) {
            Text("Volver al inicio", color = Color.White)
        }
    }
}
