package com.example.proyectoalerta.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectoalerta.ble.BleManager
import com.example.proyectoalerta.ble.DispositivoBle
import com.example.proyectoalerta.ble.EstadoBle
import com.example.proyectoalerta.ui.components.Header
import com.example.proyectoalerta.ui.theme.CardGray
import com.example.proyectoalerta.ui.theme.GreenOk
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray

@Composable
fun ConfigScreen(bleManager: BleManager, estadoBle: EstadoBle, onPedirPermisos: () -> Unit) {
    val context = LocalContext.current
    val dispositivos by bleManager.dispositivos.collectAsState()
    val conectado by bleManager.dispositivoConectado.collectAsState()

    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Configuración IoT")
        Text("Conexión del Arduino", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(8.dp))

        // --- Estado del Bluetooth del teléfono ---
        val btEncendido = bleManager.bluetoothEncendido()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (btEncendido) Color(0xFFE8F5E9) else Color(0xFFFFE3E4))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Bluetooth,
                contentDescription = null,
                tint = if (btEncendido) GreenOk else PanicRed
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (btEncendido) "Bluetooth activado" else "Bluetooth apagado",
                    fontWeight = FontWeight.Bold,
                    color = if (btEncendido) GreenOk else PanicRed,
                    fontSize = 14.sp
                )
                Text(
                    if (btEncendido) "Listo para buscar dispositivos"
                    else "Actívalo para buscar el Arduino",
                    fontSize = 10.sp,
                    color = if (btEncendido) GreenOk else PanicRed
                )
            }
            if (!btEncendido) {
                TextButton(onClick = {
                    val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                    context.startActivity(intent)
                }) {
                    Text("Activar", color = PanicRed, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- Estado de la conexión con el Arduino ---
        val (estadoTxt, estadoColor) = when (estadoBle) {
            is EstadoBle.Conectado -> "Conectado a ${conectado ?: "Arduino"}" to GreenOk
            is EstadoBle.Conectando -> "Conectando..." to TextGray
            is EstadoBle.Escaneando -> "Buscando dispositivos..." to TextGray
            is EstadoBle.SinPermisos -> "Permisos Bluetooth requeridos" to PanicRed
            is EstadoBle.BluetoothApagado -> "Bluetooth apagado" to PanicRed
            is EstadoBle.Reintentando ->
                "Reintentando ${estadoBle.intento}/${estadoBle.max} (espera ${estadoBle.esperaMs / 1000}s)" to PanicRed
            is EstadoBle.Fallo -> estadoBle.mensaje to PanicRed
            else -> "Desconectado" to TextGray
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(CardGray)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.DeveloperBoard, contentDescription = null, tint = PanicRed)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Arduino Casa", fontWeight = FontWeight.Bold)
                Text(estadoTxt, color = estadoColor, fontSize = 12.sp)
            }
            if (estadoBle is EstadoBle.Conectado) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = GreenOk)
            }
        }

        // --- Aviso de contingencia (3.1.4.13) ---
        if (estadoBle is EstadoBle.Reintentando || estadoBle is EstadoBle.Fallo) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFFE3E4))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "El Arduino conserva los eventos",
                        fontWeight = FontWeight.Bold,
                        color = PanicRed,
                        fontSize = 12.sp
                    )
                    Text(
                        "Su LED local parpadea indicando que sigue activo pero sin enlace. " +
                                "Cuando se recupere la conexión, reenviará los eventos pendientes. " +
                                "Verifica alimentación y distancia, luego pulsa Reintentar.",
                        color = PanicRed,
                        fontSize = 10.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- Botón manual de reintento (3.1.1.3) ---
        if (estadoBle is EstadoBle.Reintentando || estadoBle is EstadoBle.Fallo) {
            Button(
                onClick = { bleManager.reintentarConexion() },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Reintentar conexión", fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // --- Botón reconectar al último dispositivo guardado ---
        if (estadoBle is EstadoBle.Desconectado && bleManager.tieneUltimoDispositivo()) {
            Button(
                onClick = { bleManager.reintentarConexion() },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Reconectar al último dispositivo", fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // --- Botones de acción ---
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (estadoBle is EstadoBle.SinPermisos) {
                Button(
                    onClick = onPedirPermisos,
                    modifier = Modifier.weight(1f).height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                    shape = RoundedCornerShape(50)
                ) { Text("Conceder permisos", fontWeight = FontWeight.Bold) }
            } else {
                Button(
                    onClick = { bleManager.iniciarEscaneo() },
                    // Solo deshabilitado mientras escanea de verdad
                    enabled = estadoBle !is EstadoBle.Escaneando,
                    modifier = Modifier.weight(1f).height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (estadoBle is EstadoBle.Escaneando) "Buscando..." else "Buscar dispositivos",
                        fontWeight = FontWeight.Bold
                    )
                }

                if (estadoBle is EstadoBle.Conectado) {
                    OutlinedButton(
                        onClick = { bleManager.desconectar() },
                        modifier = Modifier.height(50.dp),
                        shape = RoundedCornerShape(50)
                    ) { Text("Desconectar", color = PanicRed) }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(
            "Dispositivos encontrados · ${dispositivos.size}",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        // --- Lista de dispositivos encontrados ---
        if (dispositivos.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    when (estadoBle) {
                        is EstadoBle.Escaneando -> "Buscando dispositivos BLE..."
                        is EstadoBle.SinPermisos -> "Concede permisos para buscar"
                        is EstadoBle.BluetoothApagado -> "Activa el Bluetooth para buscar"
                        is EstadoBle.Reintentando -> "Reintentando conexión con el último dispositivo..."
                        is EstadoBle.Fallo -> "No se pudo reconectar. Pulsa Reintentar o busca de nuevo."
                        else -> "Toca \"Buscar dispositivos\" para comenzar"
                    },
                    color = TextGray,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dispositivos) { disp ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (estadoBle !is EstadoBle.Conectado) {
                                    bleManager.conectarA(disp)
                                }
                            },
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Bluetooth, contentDescription = null, tint = PanicRed)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(disp.nombre, fontWeight = FontWeight.Bold)
                                Text(
                                    "${disp.direccion} · RSSI ${disp.rssi} dBm",
                                    fontSize = 10.sp,
                                    color = TextGray
                                )
                            }
                            if (conectado == disp.nombre && estadoBle is EstadoBle.Conectado) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = GreenOk)
                            } else {
                                Text("Conectar", color = PanicRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}