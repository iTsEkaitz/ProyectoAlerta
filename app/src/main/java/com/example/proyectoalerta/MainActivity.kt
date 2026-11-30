package com.example.proyectoalerta

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import com.example.proyectoalerta.ble.BleManager
import com.example.proyectoalerta.navigation.AppNavigation

class MainActivity : ComponentActivity() {

    private lateinit var bleManager: BleManager

    private val solicitarPermisos = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultados ->
        if (resultados.values.all { it }) {
            bleManager.iniciarEscaneo()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bleManager = BleManager(this)

        setContent {
            MaterialTheme {
                AppNavigation(
                    bleManager = bleManager,
                    onPedirPermisos = { pedirPermisosBluetooth() }
                )
            }
        }

        // Pedir permisos al arrancar
        if (!bleManager.tienePermisos()) {
            pedirPermisosBluetooth()
        } else {
            bleManager.iniciarEscaneo()
        }
    }

    private fun pedirPermisosBluetooth() {
        val permisos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        solicitarPermisos.launch(permisos)
    }
}