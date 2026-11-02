package com.example.proyectoalerta

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.proyectoalerta.navigation.AppNavigation
import com.example.proyectoalerta.navigation.Screen

class MainActivity : ComponentActivity() {

    private var targetScreen by mutableStateOf(Screen.Login)
    private var alertId by mutableStateOf<String?>(null)
    private var alertEmisor by mutableStateOf<String?>(null)
    private var alertHora by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestNotificationPermission()
        handleIntent(intent)

        setContent {
            MaterialTheme {
                AppNavigation(
                    initialScreen = targetScreen,
                    incomingAlertId = alertId,
                    incomingAlertEmisor = alertEmisor,
                    incomingAlertHora = alertHora,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val navigateTo = intent?.getStringExtra("navigate_to")
        if (navigateTo == "alert") {
            targetScreen = Screen.Alert
            alertId = intent.getStringExtra("alertaId") ?: ""
            alertEmisor = intent.getStringExtra("emisorNombre") ?: "Carlos Rivera"
            alertHora = intent.getStringExtra("hora") ?: ""
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    NOTIFICATION_PERMISSION_CODE,
                )
            }
        }
    }

    companion object {
        private const val NOTIFICATION_PERMISSION_CODE = 1002
    }
}
