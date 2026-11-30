package com.example.proyectoalerta.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectoalerta.ui.components.Header
import com.example.proyectoalerta.ui.theme.GreenOk
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray
import com.example.proyectoalerta.ui.viewmodel.AlertViewModel
import com.example.proyectoalerta.ui.viewmodel.ConnectionViewModel
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

data class AlertItem(
    val id: String = "",
    val emisorUid: String = "",
    val emisorNombre: String = "",
    val timestamp: Timestamp? = null,
    val estado: String = "pendiente",
    val grupoId: String = "",
    val confirmadoPor: String? = null,
    val horaConfirmacion: Timestamp? = null,
    val confirmaciones: List<Map<String, Any>>? = null
)

fun formatTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return "Fecha desconocida"
    val sdf = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault())
    return sdf.format(timestamp.toDate())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    connectionViewModel: ConnectionViewModel,
    alertViewModel: AlertViewModel = remember { AlertViewModel() }
) {
    val db = FirebaseFirestore.getInstance()
    val selectedGroupId = GroupSession.selectedGroupId
    val context = LocalContext.current

    var alerts by remember { mutableStateOf<List<AlertItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedAlertForDetails by remember { mutableStateOf<AlertItem?>(null) }
    var confirmerName by remember { mutableStateOf<String?>(null) }

    // Listener en tiempo real con DisposableEffect y addSnapshotListener filtrado por grupoId
    DisposableEffect(selectedGroupId) {
        if (selectedGroupId.isNotEmpty()) {
            isLoading = true
            val listener = db.collection("alertas")
                .whereEqualTo("grupoId", selectedGroupId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) {
                        isLoading = false
                        return@addSnapshotListener
                    }
                    val list = snapshot.documents.map { doc ->
                        AlertItem(
                            id = doc.id,
                            emisorUid = doc.getString("emisorUid") ?: "",
                            emisorNombre = doc.getString("emisorNombre") ?: "Alguien",
                            timestamp = doc.getTimestamp("timestamp"),
                            estado = doc.getString("estado") ?: "pendiente",
                            grupoId = doc.getString("grupoId") ?: "",
                            confirmadoPor = doc.getString("confirmadoPor"),
                            horaConfirmacion = doc.getTimestamp("horaConfirmacion"),
                            confirmaciones = (doc.get("confirmaciones") as? List<*>)?.filterIsInstance<Map<String, Any>>()
                        )
                    }.sortedByDescending { it.timestamp?.seconds ?: 0L }

                    alerts = list
                    isLoading = false
                }
            onDispose {
                listener.remove()
            }
        } else {
            alerts = emptyList()
            isLoading = false
            onDispose {}
        }
    }

    // Cargar nombre de quien confirmó si existe confirmadoPor
    LaunchedEffect(selectedAlertForDetails?.confirmadoPor) {
        val uid = selectedAlertForDetails?.confirmadoPor
        if (!uid.isNullOrBlank()) {
            db.collection("usuarios").document(uid).get()
                .addOnSuccessListener { doc ->
                    confirmerName = doc.getString("nombre") ?: uid
                }
                .addOnFailureListener {
                    confirmerName = uid
                }
        } else {
            confirmerName = null
        }
    }

    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Historial")
        Text("Cada aviso cuenta", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Grupo: ${GroupSession.selectedGroupName}", color = TextGray, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PanicRed)
            }
        } else if (alerts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "No hay alertas registradas en este grupo",
                    color = TextGray,
                    textAlign = TextAlign.Center,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(32.dp)
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(alerts) { alert ->
                    val isConfirmed = alert.estado.lowercase() == "confirmada"
                    val estadoText = if (isConfirmed) "Confirmada" else "Pendiente"
                    val estadoColor = if (isConfirmed) GreenOk else PanicRed

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        onClick = { selectedAlertForDetails = alert },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (isConfirmed) Color(0xFFE3F5EB) else Color(0xFFFFE6E6)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    alert.emisorNombre.take(1).uppercase(),
                                    color = if (isConfirmed) GreenOk else PanicRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(alert.emisorNombre, fontWeight = FontWeight.Bold)
                                Text(formatTimestamp(alert.timestamp), fontSize = 10.sp, color = TextGray)
                                Text(estadoText, fontSize = 10.sp, color = estadoColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // ModalBottomSheet para ver detalles y confirmaciones
    if (selectedAlertForDetails != null) {
        val alert = selectedAlertForDetails!!
        val isConfirmed = alert.estado.lowercase() == "confirmada"
        val isPending = alert.estado.lowercase() == "pendiente"
        var isConfirming by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { selectedAlertForDetails = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text("Detalles de la Alerta", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))

                Text("Emisor:", fontWeight = FontWeight.Bold, color = TextGray, fontSize = 12.sp)
                Text(alert.emisorNombre, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(8.dp))

                Text("Fecha y hora:", fontWeight = FontWeight.Bold, color = TextGray, fontSize = 12.sp)
                Text(formatTimestamp(alert.timestamp), fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))

                Text("Estado actual:", fontWeight = FontWeight.Bold, color = TextGray, fontSize = 12.sp)
                Text(
                    if (isConfirmed) "Confirmada" else "Pendiente",
                    color = if (isConfirmed) GreenOk else PanicRed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                HorizontalDivider()
                Spacer(modifier = Modifier.height(16.dp))

                Text("Confirmaciones de recepción:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))

                if (isConfirmed && (alert.confirmadoPor != null || !alert.confirmaciones.isNullOrEmpty())) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE3F5EB)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                (confirmerName ?: "Usuario").take(1).uppercase(),
                                color = GreenOk,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(confirmerName ?: alert.confirmadoPor ?: "Miembro del grupo", fontWeight = FontWeight.Bold)
                            Text("Confirmado el: ${formatTimestamp(alert.horaConfirmacion)}", fontSize = 11.sp, color = TextGray)
                        }
                    }
                } else {
                    Text("Ningún miembro ha confirmado la recepción de esta alerta todavía.", color = TextGray, fontSize = 12.sp)
                }

                // Botón grande de confirmar recepción si está pendiente
                if (isPending) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            isConfirming = true
                            alertViewModel.confirmAlert(
                                alertaId = alert.id,
                                onSuccess = {
                                    isConfirming = false
                                    Toast.makeText(context, "Recepción confirmada con éxito", Toast.LENGTH_SHORT).show()
                                    connectionViewModel.enviarComandoArduino(0x03)
                                    val currentUser = FirebaseAuth.getInstance().currentUser
                                    selectedAlertForDetails = alert.copy(
                                        estado = "confirmada",
                                        confirmadoPor = currentUser?.uid,
                                        horaConfirmacion = Timestamp.now()
                                    )
                                },
                                onError = { err: String ->
                                    isConfirming = false
                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                }
                            )
                        },
                        enabled = !isConfirming,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                        shape = RoundedCornerShape(50)
                    ) {
                        if (isConfirming) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Confirmar recepción", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}
