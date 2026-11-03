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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : ComponentActivity() {

    private var targetScreen by mutableStateOf(getInitialScreen())
    private var alertId by mutableStateOf<String?>(null)
    private var alertEmisor by mutableStateOf<String?>(null)
    private var alertHora by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestNotificationPermission()
        fetchAndSaveFcmToken()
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

    private fun getInitialScreen(): Screen {
        val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        return if (currentUser != null) Screen.Home else Screen.Login
    }

    private fun handleIntent(intent: Intent?) {
        val navigateTo = intent?.getStringExtra("navigate_to")
        if (navigateTo == "alert") {
            targetScreen = Screen.Alert
            alertId = intent.getStringExtra("alertaId") ?: ""
            alertEmisor = intent.getStringExtra("emisorNombre") ?: "Carlos Rivera"
            alertHora = intent.getStringExtra("hora") ?: ""
        } else if (intent?.hasExtra("navigate_to") == true) {
            targetScreen = getInitialScreen()
        }
    }

    private fun fetchAndSaveFcmToken() {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val token = task.result
                    FirebaseFirestore.getInstance().collection("usuarios")
                        .document(currentUser.uid)
                        .update("fcmToken", token)
                        .addOnFailureListener {
                            FirebaseFirestore.getInstance().collection("usuarios")
                                .document(currentUser.uid)
                                .set(mapOf("fcmToken" to token), SetOptions.merge())
                        }
                }
            }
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
