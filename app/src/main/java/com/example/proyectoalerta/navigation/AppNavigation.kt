package com.example.proyectoalerta.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectoalerta.ble.BleManager
import com.example.proyectoalerta.ble.EstadoBle
import com.example.proyectoalerta.ui.screens.AlertScreen
import com.example.proyectoalerta.ui.screens.ConfigScreen
import com.example.proyectoalerta.ui.screens.CreateGroupScreen
import com.example.proyectoalerta.ui.screens.GroupScreen
import com.example.proyectoalerta.ui.screens.GroupSession
import com.example.proyectoalerta.ui.screens.HistoryScreen
import com.example.proyectoalerta.ui.screens.HomeScreen
import com.example.proyectoalerta.ui.screens.LoginScreen
import com.example.proyectoalerta.ui.screens.RecoverScreen
import com.example.proyectoalerta.ui.screens.RegisterScreen
import com.example.proyectoalerta.ui.theme.BgLight
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray
import com.example.proyectoalerta.ui.viewmodel.AlertViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

enum class Screen { Login, Register, Recover, Home, Alert, History, Group, Config, Create }

@Composable
fun AppNavigation(
    bleManager: BleManager,
    onPedirPermisos: () -> Unit
) {
    var currentScreen by remember { mutableStateOf(Screen.Login) }

    val estadoBle by bleManager.estado.collectAsState()
    val contadorAlertas by bleManager.contadorAlertas.collectAsState()

    val alertViewModel: AlertViewModel = viewModel()

    // Cuando el Arduino envía una alerta nueva, navegar y guardar en Firestore
    LaunchedEffect(contadorAlertas) {
        if (contadorAlertas > 0) {
            currentScreen = Screen.Alert

            val currentUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
            val grupoId = GroupSession.selectedGroupId

            if (currentUid.isNotEmpty() && grupoId.isNotEmpty()) {
                // Leer el nombre real del usuario desde Firestore
                FirebaseFirestore.getInstance()
                    .collection("usuarios").document(currentUid).get()
                    .addOnSuccessListener { doc ->
                        val nombre = doc.getString("nombre")
                            ?: doc.getString("nombreCompleto")
                            ?: "Alerta Arduino"
                        alertViewModel.crearAlertaDesdeArduino(
                            grupoId = grupoId,
                            emisorUid = currentUid,
                            emisorNombre = nombre
                        )
                    }
                    .addOnFailureListener {
                        // Si falla leer el nombre, igual guardamos la alerta con un genérico
                        alertViewModel.crearAlertaDesdeArduino(
                            grupoId = grupoId,
                            emisorUid = currentUid,
                            emisorNombre = "Alerta Arduino"
                        )
                    }
            }
        }
    }

    Scaffold(
        bottomBar = {
            if (currentScreen in listOf(Screen.Home, Screen.History, Screen.Group, Screen.Config)) {
                BottomNavBar(currentScreen) { currentScreen = it }
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues).fillMaxSize().background(BgLight)) {
            when (currentScreen) {
                Screen.Login -> LoginScreen(
                    onLoginSuccess = { currentScreen = Screen.Home },
                    onRegisterClick = { currentScreen = Screen.Register },
                    onRecoverClick = { currentScreen = Screen.Recover }
                )
                Screen.Register -> RegisterScreen(
                    onBack = { currentScreen = Screen.Login },
                    onSave = { currentScreen = Screen.Create }
                )
                Screen.Recover -> RecoverScreen(onBack = { currentScreen = Screen.Login })

                Screen.Home -> HomeScreen(
                    bleManager = bleManager,
                    estadoBle = estadoBle,
                    onAlertTriggered = { currentScreen = Screen.Alert },
                    onPedirPermisos = onPedirPermisos
                )

                Screen.Alert -> AlertScreen(
                    bleManager = bleManager,
                    onConfirm = {
                        bleManager.apagarAlarma()
                        currentScreen = Screen.Home
                    }
                )

                Screen.History -> HistoryScreen()

                Screen.Group -> GroupScreen(onCreateGroupClick = { currentScreen = Screen.Create })

                Screen.Config -> ConfigScreen(
                    bleManager = bleManager,
                    estadoBle = estadoBle,
                    onPedirPermisos = onPedirPermisos
                )

                Screen.Create -> CreateGroupScreen(onBack = { currentScreen = Screen.Group })
            }
        }
    }
}

// ---- BARRA DE NAVEGACIÓN INFERIOR ----
@Composable
fun BottomNavBar(currentScreen: Screen, onNavigate: (Screen) -> Unit) {
    NavigationBar(containerColor = Color(0xFFF1EAE6)) {
        NavigationBarItem(
            icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") },
            label = { Text("Inicio", fontSize = 10.sp) },
            selected = currentScreen == Screen.Home,
            onClick = { onNavigate(Screen.Home) },
            colors = NavigationBarItemDefaults.colors(selectedIconColor = PanicRed, selectedTextColor = PanicRed)
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.History, contentDescription = "Historial") },
            label = { Text("Historial", fontSize = 10.sp) },
            selected = currentScreen == Screen.History,
            onClick = { onNavigate(Screen.History) },
            colors = NavigationBarItemDefaults.colors(selectedIconColor = PanicRed, selectedTextColor = PanicRed)
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.People, contentDescription = "Grupo") },
            label = { Text("Grupo", fontSize = 10.sp) },
            selected = currentScreen == Screen.Group,
            onClick = { onNavigate(Screen.Group) },
            colors = NavigationBarItemDefaults.colors(selectedIconColor = PanicRed, selectedTextColor = PanicRed)
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.Settings, contentDescription = "Config") },
            label = { Text("Config", fontSize = 10.sp) },
            selected = currentScreen == Screen.Config,
            onClick = { onNavigate(Screen.Config) },
            colors = NavigationBarItemDefaults.colors(selectedIconColor = PanicRed, selectedTextColor = PanicRed)
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.ExitToApp, contentDescription = "Salir") },
            label = { Text("Salir", fontSize = 10.sp) },
            selected = false,
            onClick = { onNavigate(Screen.Login) },
            colors = NavigationBarItemDefaults.colors(
                unselectedIconColor = TextGray,
                unselectedTextColor = TextGray
            )
        )
    }
}