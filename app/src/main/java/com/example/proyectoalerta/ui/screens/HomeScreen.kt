package com.example.proyectoalerta.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectoalerta.ui.components.Header
import com.example.proyectoalerta.ui.theme.AlertBg
import com.example.proyectoalerta.ui.theme.GreenOk
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray
import com.example.proyectoalerta.ui.viewmodel.AlertViewModel
import com.example.proyectoalerta.ui.viewmodel.ConnectionViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

@Composable
fun HomeScreen(
    connectionViewModel: ConnectionViewModel,
    alertViewModel: AlertViewModel = remember { AlertViewModel() },
) {
    val ble = connectionViewModel.ble

    var isHolding by remember { mutableStateOf(false) }
    var isSending by remember { mutableStateOf(false) }
    var holdJob by remember { mutableStateOf<Job?>(null) }

    var userName by remember { mutableStateOf("Usuario") }
    var activeMembersCount by remember { mutableStateOf(1) }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val currentUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db = FirebaseFirestore.getInstance()
    val screenLoadTime = remember { System.currentTimeMillis() }

    // Obtener nombre dinámico del usuario de Firestore o Auth
    LaunchedEffect(currentUid) {
        if (currentUid.isNotEmpty()) {
            val authUser = FirebaseAuth.getInstance().currentUser
            if (!authUser?.displayName.isNullOrBlank()) {
                userName = authUser?.displayName ?: "Usuario"
            }

            db.collection("usuarios").document(currentUid)
                .get()
                .addOnSuccessListener { doc ->
                    val nombre = doc.getString("nombre")
                    if (!nombre.isNullOrBlank()) {
                        userName = nombre
                    }
                }
        }
    }

    // Obtener información del grupo seleccionado en GroupSession
    LaunchedEffect(GroupSession.selectedGroupId) {
        if (GroupSession.selectedGroupId.isNotEmpty()) {
            db.collection("groups").document(GroupSession.selectedGroupId)
                .get()
                .addOnSuccessListener { doc ->
                    val name = doc.getString("nombreGrupo") ?: doc.getString("name")
                    if (!name.isNullOrBlank()) {
                        GroupSession.selectedGroupName = name
                    }
                    val members = doc.get("members") as? List<*>
                    if (members != null) {
                        activeMembersCount = members.size
                    }
                }
        } else {
            if (currentUid.isNotEmpty()) {
                db.collection("groups")
                    .whereArrayContains("members", currentUid)
                    .get()
                    .addOnSuccessListener { snapshot ->
                        if (!snapshot.isEmpty) {
                            val doc = snapshot.documents.first()
                            GroupSession.selectedGroupId = doc.id
                            GroupSession.selectedGroupName = doc.getString("nombreGrupo") ?: "Mi Familia"
                            val members = doc.get("members") as? List<*>
                            if (members != null) {
                                activeMembersCount = members.size
                            }
                        }
                    }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Header("Alerta de Pánico")
            Text("Hola, $userName", fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Start))
            Text("${GroupSession.selectedGroupName} · $activeMembersCount miembros", color = TextGray, fontSize = 12.sp, modifier = Modifier.align(Alignment.Start))
            Text(
                text = if (ble.estado == com.example.proyectoalerta.data.EstadoBle.LISTO) "🟢 Arduino Conectado" else "🔴 Arduino Desconectado",
                color = if (ble.estado == com.example.proyectoalerta.data.EstadoBle.LISTO) GreenOk else PanicRed,
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AlertBg)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Group, contentDescription = null, tint = GreenOk)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(GroupSession.selectedGroupName, fontWeight = FontWeight.Bold, color = GreenOk, fontSize = 14.sp)
                    Text("Grupo activo · Código: ${GroupSession.selectedGroupCode}", fontSize = 10.sp, color = GreenOk)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(240.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isSending -> Color(0xFF7A0D14)
                            isHolding -> Color(0xFF9F1019)
                            else -> PanicRed
                        }
                    )
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                if (System.currentTimeMillis() - screenLoadTime < 1000) {
                                    return@detectTapGestures
                                }
                                if (isSending) return@detectTapGestures

                                isHolding = true
                                holdJob = scope.launch {
                                    delay(1.seconds)
                                    isHolding = false
                                    isSending = true

                                    // Envío de la alerta a Firestore al grupo seleccionado
                                    val targetGroupId = GroupSession.selectedGroupId.ifEmpty { "RIV-8K2M" }
                                    alertViewModel.sendPanicAlert(
                                        emisorNombreDefault = userName,
                                        grupoId = targetGroupId,
                                        onSuccess = {
                                            isSending = false
                                            val message = "Alerta enviada a ${GroupSession.selectedGroupName}"
                                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                            scope.launch {
                                                snackbarHostState.showSnackbar(message)
                                            }
                                        },
                                        onError = { error ->
                                            isSending = false
                                            Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                                            scope.launch {
                                                snackbarHostState.showSnackbar(error)
                                            }
                                        },
                                    )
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
                    if (isSending) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(36.dp), strokeWidth = 3.dp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("ENVIANDO...", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
                        Text("PÁNICO", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (isHolding) "Suelta para cancelar" else "Mantener 1s",
                            color = Color.White,
                            fontSize = 12.sp,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            Text(
                "Al activarlo, avisaremos a todos los miembros de ${GroupSession.selectedGroupName}.",
                textAlign = TextAlign.Center,
                color = TextGray,
                fontSize = 12.sp,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }
}
