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
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.example.proyectoalerta.ui.screens.*
import com.example.proyectoalerta.ui.theme.BgLight
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray
import com.example.proyectoalerta.ui.viewmodel.AlertViewModel

enum class Screen { Login, Register, Recover, Home, Alert, History, Group, Config, Create }

@Composable
fun AppNavigation(
    initialScreen: Screen = Screen.Login,
    incomingAlertId: String? = null,
    incomingAlertEmisor: String? = null,
    incomingAlertHora: String? = null,
    alertViewModel: AlertViewModel = remember { AlertViewModel() },
) {
    var currentScreen by remember { mutableStateOf(initialScreen) }
    var previousScreen by remember { mutableStateOf(Screen.Home) }

    var activeAlertaId by remember { mutableStateOf(incomingAlertId ?: "") }
    var activeEmisor by remember { mutableStateOf(incomingAlertEmisor ?: "Carlos Rivera") }
    var activeHora by remember { mutableStateOf(incomingAlertHora ?: "") }

    // Si se activa externamente mediante Intent (Notificación FCM)
    LaunchedEffect(initialScreen, incomingAlertId, incomingAlertEmisor, incomingAlertHora) {
        if (initialScreen == Screen.Alert) {
            currentScreen = Screen.Alert
            incomingAlertId?.let { activeAlertaId = it }
            incomingAlertEmisor?.let { activeEmisor = it }
            incomingAlertHora?.let { activeHora = it }
        }
    }

    // Listener en tiempo real (Foreground) para interacción entre dispositivos
    DisposableEffect(Unit) {
        val listener = alertViewModel.listenForIncomingAlerts { id, emisor, hora ->
            if (currentScreen != Screen.Alert) {
                previousScreen = currentScreen
            }
            activeAlertaId = id
            activeEmisor = emisor
            activeHora = hora
            currentScreen = Screen.Alert
        }
        onDispose {
            listener?.remove()
        }
    }

    Scaffold(
        bottomBar = {
            // Mostrar menú solo en pantallas principales
            if (currentScreen in listOf(Screen.Home, Screen.History, Screen.Group, Screen.Config)) {
                BottomNavBar(currentScreen) { currentScreen = it }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(BgLight)
        ) {
            when (currentScreen) {
                Screen.Login -> LoginScreen(
                    onLoginSuccess = { currentScreen = Screen.Home },
                    onRegisterClick = { currentScreen = Screen.Register },
                    onRecoverClick = { currentScreen = Screen.Recover }
                )
                Screen.Register -> RegisterScreen(
                    onBack = { currentScreen = Screen.Login },
                    onSave = { currentScreen = Screen.Login }
                )
                Screen.Recover -> RecoverScreen(onBack = { currentScreen = Screen.Login })
                Screen.Home -> HomeScreen()
                Screen.Alert -> AlertScreen(
                    alertaId = activeAlertaId,
                    emisorNombre = activeEmisor,
                    hora = activeHora,
                    onClose = {
                        // El receptor cierra la pantalla de alerta y regresa a su pantalla anterior
                        currentScreen = if (previousScreen != Screen.Alert) previousScreen else Screen.Home
                    }
                )
                Screen.History -> HistoryScreen()
                Screen.Group -> GroupScreen(onCreateGroupClick = { currentScreen = Screen.Create })
                Screen.Config -> ConfigScreen()
                Screen.Create -> CreateGroupScreen(onBack = { currentScreen = Screen.Group })
            }
        }
    }
}

// ---- BARRA DE NAVEGACIÓN INFERIOR (Agregado botón Salir) ----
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
        // NUEVO BOTÓN PARA CERRAR SESIÓN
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
