package com.example.proyectoalerta.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.proyectoalerta.data.EstadoBle
import com.example.proyectoalerta.ui.components.Header
import com.example.proyectoalerta.ui.theme.CardGray
import com.example.proyectoalerta.ui.theme.GreenOk
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray
import com.example.proyectoalerta.ui.viewmodel.ConnectionViewModel
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.Spacer

@SuppressLint("MissingPermission")
@Composable
fun ConfigScreen(connectionViewModel: ConnectionViewModel) {
    val context = LocalContext.current
    val viewModel = connectionViewModel
    val ble = viewModel.ble

    // Lógica de Permisos de Bluetooth
    val permisos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    var permisosConcedidos by remember {
        mutableStateOf(permisos.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED })
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        permisosConcedidos = result.values.all { it }
    }

    LaunchedEffect(Unit) {
        if (!permisosConcedidos) {
            launcher.launch(permisos)
        }
    }

    Column(
        modifier = Modifier
            .padding(24.dp)
            .fillMaxSize()
    ) {
        Header("Conexión IoT")
        Text("Vincular Arduino", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text("Estado: ${ble.mensaje}", color = if (ble.estado == EstadoBle.LISTO) GreenOk else PanicRed, fontSize = 12.sp)

        Spacer(modifier = Modifier.height(16.dp))

        if (!permisosConcedidos) {
            Button(onClick = { launcher.launch(permisos) }, colors = ButtonDefaults.buttonColors(containerColor = PanicRed)) {
                Text("Conceder permisos de Bluetooth")
            }
        } else {
            // Botón para escanear
            Button(
                onClick = { ble.escanear() },
                enabled = ble.estado != EstadoBle.ESCANEANDO && ble.estado != EstadoBle.LISTO,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                shape = RoundedCornerShape(50)
            ) {
                Text(if (ble.estado == EstadoBle.ESCANEANDO) "Buscando..." else "Buscar Arduino")
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Lista de dispositivos encontrados
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(ble.encontrados) { result ->
                    val deviceName = result.scanRecord?.deviceName ?: "Dispositivo Desconocido"
                    val isConnected = ble.estado == EstadoBle.LISTO

                    DeviceCard(
                        deviceName = deviceName,
                        connectionType = "Bluetooth (BLE)",
                        isConnected = isConnected && ble.mensaje.contains("Listo"),
                        onClick = {
                            if (ble.estado != EstadoBle.LISTO) {
                                ble.conectar(result.device)
                            }
                        }
                    )
                }
            }

            // Botón para desconectar si está conectado
            if (ble.estado == EstadoBle.LISTO) {
                Button(
                    onClick = { ble.desconectar() },
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("Desconectar Arduino")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { viewModel.sincronizarPendientes() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)), // Verde
                shape = RoundedCornerShape(50)
            ) {
                Text("Sincronizar alertas pendientes")
            }
        }
    }
}

@Composable
fun DeviceCard(
    deviceName: String,
    connectionType: String,
    isConnected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.DeveloperBoard,
                contentDescription = null,
                tint = if (isConnected) GreenOk else PanicRed
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(deviceName, fontWeight = FontWeight.Bold)
                Text(
                    text = if (isConnected) "Conectado vía $connectionType" else "Toque para conectar",
                    color = if (isConnected) GreenOk else TextGray,
                    fontSize = 12.sp
                )
            }
            if (isConnected) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = GreenOk)
            }
        }
    }
}