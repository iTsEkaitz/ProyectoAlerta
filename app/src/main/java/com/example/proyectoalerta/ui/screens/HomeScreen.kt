package com.example.proyectoalerta.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectoalerta.ble.BleManager
import com.example.proyectoalerta.ble.EstadoBle
import com.example.proyectoalerta.ui.components.Header
import com.example.proyectoalerta.ui.theme.AlertBg
import com.example.proyectoalerta.ui.theme.GreenOk
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray
import com.example.proyectoalerta.ui.viewmodel.AlertViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

@Composable
fun HomeScreen(
    bleManager: BleManager,
    estadoBle: EstadoBle,
    onAlertTriggered: () -> Unit,
    onPedirPermisos: () -> Unit,
    alertViewModel: AlertViewModel = viewModel()
) {
    var isHolding by remember { mutableStateOf(false) }
    var holdJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    val currentUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db = FirebaseFirestore.getInstance()

    var userName by remember { mutableStateOf("Usuario") }
    var groupName by remember { mutableStateOf(GroupSession.selectedGroupName.ifEmpty { "Mi Grupo" }) }
    var memberCount by remember { mutableStateOf(0) }

    LaunchedEffect(currentUid) {
        if (currentUid.isNotEmpty()) {
            db.collection("usuarios").document(currentUid).get()
                .addOnSuccessListener { doc ->
                    val name = doc.getString("nombre")
                        ?: doc.getString("nombreCompleto")
                        ?: FirebaseAuth.getInstance().currentUser?.displayName
                        ?: "Usuario"
                    userName = name
                }
                .addOnFailureListener {
                    val fallback = FirebaseAuth.getInstance().currentUser?.displayName ?: "Usuario"
                    userName = fallback
                }
        }
    }

    LaunchedEffect(GroupSession.selectedGroupId) {
        val gId = GroupSession.selectedGroupId
        if (gId.isNotEmpty()) {
            db.collection("groups").document(gId).get()
                .addOnSuccessListener { doc ->
                    val gName = doc.getString("nombreGrupo")
                        ?: doc.getString("name")
                        ?: GroupSession.selectedGroupName.ifEmpty { "Grupo Familiar" }
                    val members = (doc.get("members") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    groupName = gName
                    memberCount = members.size
                    GroupSession.selectedGroupName = gName
                }
        }
    }

    Column(
        modifier = Modifier.padding(24.dp).fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Header("Alerta de Pánico")
        Text("Hola, $userName", fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Start))
        Text(
            "$groupName${if (memberCount > 0) " · $memberCount miembros" else ""}",
            color = TextGray,
            fontSize = 12.sp,
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(24.dp))

        // --- Banner de estado BLE real ---
        val (bannerTexto, bannerSub, bannerColor) = when (estadoBle) {
            is EstadoBle.Conectado -> Triple("Arduino Casa · Conectado", "Bluetooth activo", GreenOk)
            is EstadoBle.Escaneando -> Triple("Buscando Arduino...", "Ve a Config para elegir el dispositivo", TextGray)
            is EstadoBle.Conectando -> Triple("Conectando...", "Estableciendo enlace BLE", TextGray)
            is EstadoBle.BluetoothApagado -> Triple("Bluetooth apagado", "Actívalo en los ajustes del teléfono", PanicRed)
            is EstadoBle.SinPermisos -> Triple("Permisos Bluetooth requeridos", "Toca para concederlos", PanicRed)
            is EstadoBle.Reintentando -> Triple(
                "Conexión perdida · Reintentando ${estadoBle.intento}/${estadoBle.max}",
                "Esperando ${estadoBle.esperaMs / 1000}s. El Arduino conserva los eventos y su LED local sigue avisando.",
                PanicRed
            )
            is EstadoBle.Fallo -> Triple(
                "No se pudo reconectar",
                estadoBle.mensaje,
                PanicRed
            )
            else -> Triple("Arduino Casa · Desconectado", "Ve a Config para buscar el Arduino", TextGray)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AlertBg)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Bluetooth, contentDescription = null, tint = bannerColor)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(bannerTexto, fontWeight = FontWeight.Bold, color = bannerColor, fontSize = 14.sp)
                Text(bannerSub, fontSize = 10.sp, color = bannerColor)
            }
            if (estadoBle is EstadoBle.SinPermisos) {
                TextButton(onClick = onPedirPermisos) {
                    Text("Permitir", color = PanicRed, fontWeight = FontWeight.Bold)
                }
            }
            // Botón manual de reintento (3.1.1.3)
            if (estadoBle is EstadoBle.Reintentando || estadoBle is EstadoBle.Fallo) {
                TextButton(onClick = { bleManager.reintentarConexion() }) {
                    Text("Reintentar", color = PanicRed, fontWeight = FontWeight.Bold)
                }
            }
            // Si está desconectado y hay último dispositivo guardado, ofrecemos reconectar
            if (estadoBle is EstadoBle.Desconectado && bleManager.tieneUltimoDispositivo()) {
                TextButton(onClick = { bleManager.reintentarConexion() }) {
                    Text("Reconectar", color = PanicRed, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(240.dp)
                .clip(CircleShape)
                .background(if (isHolding) Color(0xFF9F1019) else PanicRed)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isHolding = true
                            holdJob = scope.launch {
                                delay(1.seconds)
                                val grupoId = GroupSession.selectedGroupId
                                if (currentUid.isNotEmpty() && grupoId.isNotEmpty()) {
                                    alertViewModel.crearAlerta(
                                        grupoId = grupoId,
                                        emisorUid = currentUid,
                                        emisorNombre = userName,
                                        origen = "app",
                                        onSuccess = { onAlertTriggered() },
                                        onError = { onAlertTriggered() }
                                    )
                                } else {
                                    onAlertTriggered()
                                }
                            }
                            val released = tryAwaitRelease()
                            if (released) {
                                holdJob?.cancel()
                                isHolding = false
                            }
                        }
                    )
                }
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
                Text("PÁNICO", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (isHolding) "Suelta para cancelar" else "Mantener 1s",
                    color = Color.White,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Aviso de contingencia (3.1.4.13)
        if (estadoBle is EstadoBle.Fallo) {
            Text(
                "⚠ El Arduino sigue funcionando y guarda los eventos localmente. " +
                        "Su LED parpadea mientras no hay enlace. Verifica que esté encendido y cerca, " +
                        "y pulsa Reintentar. Al reconectar se reenvían los eventos pendientes.",
                textAlign = TextAlign.Center,
                color = PanicRed,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        Text(
            "Al activarlo, avisaremos a todos los miembros de tu grupo ($groupName).",
            textAlign = TextAlign.Center,
            color = TextGray,
            fontSize = 12.sp
        )
    }
}