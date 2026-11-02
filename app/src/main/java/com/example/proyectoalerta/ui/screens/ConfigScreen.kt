package com.example.proyectoalerta.ui.screens

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import com.example.proyectoalerta.ui.components.Header
import com.example.proyectoalerta.ui.theme.CardGray
import com.example.proyectoalerta.ui.theme.GreenOk
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray
import kotlinx.coroutines.delay

enum class ConnectionMode {
    WIFI,
    BLUETOOTH
}

@SuppressLint("MissingPermission")
@Composable
fun ConfigScreen() {
    var selectedMode by remember { mutableStateOf(ConnectionMode.WIFI) }

    // WiFi search state
    var isSearchingWifi by remember { mutableStateOf(false) }
    var wifiSearchTrigger by remember { mutableIntStateOf(0) }

    // Track connected devices
    var connectedDevices by remember { mutableStateOf(setOf<String>()) }

    // Device currently connecting
    var connectingDeviceName by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current

    // Trigger WiFi network search when WiFi is selected
    LaunchedEffect(selectedMode, wifiSearchTrigger) {
        if (selectedMode == ConnectionMode.WIFI) {
            isSearchingWifi = true
            delay(2000)
            isSearchingWifi = false
        }
    }

    // Handle connection delay simulation
    LaunchedEffect(connectingDeviceName) {
        connectingDeviceName?.let { deviceName ->
            delay(2000)
            connectedDevices += deviceName
            connectingDeviceName = null
        }
    }

    // Get paired Bluetooth devices safely
    val bluetoothDevices = remember(selectedMode) {
        if (selectedMode == ConnectionMode.BLUETOOTH) {
            val list = mutableListOf<String>()
            try {
                val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                val bluetoothAdapter = bluetoothManager?.adapter ?: @Suppress("DEPRECATION") BluetoothAdapter.getDefaultAdapter()

                if (bluetoothAdapter != null && bluetoothAdapter.isEnabled) {
                    val bonded = bluetoothAdapter.bondedDevices
                    bonded?.forEach { device ->
                        device.name?.let { name ->
                            if (name.isNotBlank() && !list.contains(name)) {
                                list.add(name)
                            }
                        }
                    }
                }
            } catch (_: SecurityException) {
                // Ignore security exception if Bluetooth permission is missing
            }
            if (list.isEmpty()) {
                list.add("Arduino Casa")
                list.add("Arduino-HC05")
            }
            list
        } else {
            emptyList()
        }
    }

    Column(
        modifier = Modifier
            .padding(24.dp)
            .fillMaxSize()
    ) {
        Header("Configuración IoT")
        Text("Conexión del Arduino", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(8.dp))

        // Toggle buttons (WiFi selected by default)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(CardGray)
                .padding(4.dp)
        ) {
            Button(
                onClick = {
                    if (selectedMode != ConnectionMode.BLUETOOTH) {
                        selectedMode = ConnectionMode.BLUETOOTH
                    }
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedMode == ConnectionMode.BLUETOOTH) Color(0xFFFFE3E4) else Color.Transparent,
                    contentColor = if (selectedMode == ConnectionMode.BLUETOOTH) PanicRed else TextGray
                ),
                shape = RoundedCornerShape(50)
            ) {
                Text("Bluetooth", fontSize = 12.sp)
            }

            Button(
                onClick = {
                    if (selectedMode == ConnectionMode.WIFI) {
                        wifiSearchTrigger++
                    } else {
                        selectedMode = ConnectionMode.WIFI
                    }
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedMode == ConnectionMode.WIFI) Color(0xFFFFE3E4) else Color.Transparent,
                    contentColor = if (selectedMode == ConnectionMode.WIFI) PanicRed else TextGray
                ),
                shape = RoundedCornerShape(50)
            ) {
                Text("WiFi", fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Content section based on selected tab
        when (selectedMode) {
            ConnectionMode.WIFI -> {
                if (isSearchingWifi) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = PanicRed)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Buscando redes WiFi...", color = TextGray, fontSize = 14.sp)
                        }
                    }
                } else {
                    val wifiDevices = listOf("Arduino-Riego")
                    Text(
                        "Dispositivos en red · ${wifiDevices.size}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    wifiDevices.forEach { deviceName ->
                        DeviceCard(
                            deviceName = deviceName,
                            connectionType = "WiFi",
                            isConnected = connectedDevices.contains(deviceName),
                            onClick = {
                                if (!connectedDevices.contains(deviceName)) {
                                    connectingDeviceName = deviceName
                                }
                            }
                        )
                    }
                }
            }

            ConnectionMode.BLUETOOTH -> {
                Text(
                    "Bluetooth listo para conectar en la UA3",
                    color = TextGray,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    "Dispositivos vinculados · ${bluetoothDevices.size}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                bluetoothDevices.forEach { deviceName ->
                    DeviceCard(
                        deviceName = deviceName,
                        connectionType = "Bluetooth",
                        isConnected = connectedDevices.contains(deviceName),
                        onClick = {
                            if (!connectedDevices.contains(deviceName)) {
                                connectingDeviceName = deviceName
                            }
                        }
                    )
                }
            }
        }
    }

    // Dialog when connecting to a device
    if (connectingDeviceName != null) {
        AlertDialog(
            onDismissRequest = { /* Prevent dismiss while connecting */ },
            title = {
                Text("Conectando...", fontWeight = FontWeight.Bold)
            },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(color = PanicRed, modifier = Modifier.size(36.dp))
                    Text("Estableciendo conexión con $connectingDeviceName", fontSize = 14.sp)
                }
            },
            confirmButton = {}
        )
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
                    text = if (isConnected) "Conectado por $connectionType" else "Toque para conectar ($connectionType)",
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
