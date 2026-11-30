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
import com.example.proyectoalerta.ble.BleManager
import com.example.proyectoalerta.ble.EstadoBle
import com.example.proyectoalerta.ui.components.Header
import com.example.proyectoalerta.ui.theme.AlertBg
import com.example.proyectoalerta.ui.theme.GreenOk
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

@Composable
fun HomeScreen(
    bleManager: BleManager,
    estadoBle: EstadoBle,
    onAlertTriggered: () -> Unit,
    onPedirPermisos: () -> Unit
) {
    var isHolding by remember { mutableStateOf(false) }
    var holdJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.padding(24.dp).fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Header("Alerta de Pánico")
        Text("Hola, Ana", fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Start))
        Text("Familia Rivera · 4 miembros", color = TextGray, fontSize = 12.sp, modifier = Modifier.align(Alignment.Start))
        Spacer(modifier = Modifier.height(24.dp))

        // --- Banner de estado BLE real ---
        val (bannerTexto, bannerSub, bannerColor) = when (estadoBle) {
            is EstadoBle.Conectado -> Triple("Arduino Casa · Conectado", "Bluetooth activo", GreenOk)
            is EstadoBle.Escaneando -> Triple("Buscando Arduino...", "Ve a Config para elegir el dispositivo", TextGray)
            is EstadoBle.Conectando -> Triple("Conectando...", "Estableciendo enlace BLE", TextGray)
            is EstadoBle.BluetoothApagado -> Triple("Bluetooth apagado", "Actívalo en los ajustes del teléfono", PanicRed)
            is EstadoBle.SinPermisos -> Triple("Permisos Bluetooth requeridos", "Toca para concederlos", PanicRed)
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
                                onAlertTriggered()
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
        Text(
            "Al activarlo, avisaremos a todos los miembros de tu familia.",
            textAlign = TextAlign.Center,
            color = TextGray,
            fontSize = 12.sp
        )
    }
}