package com.example.proyectoalerta.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.proyectoalerta.data.SecurePreferencesManager
import com.example.proyectoalerta.ui.screens.*
import com.example.proyectoalerta.ui.theme.BgLight
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray
import com.example.proyectoalerta.ui.viewmodel.AlertViewModel
import com.google.firebase.auth.FirebaseAuth
import com.example.proyectoalerta.ui.viewmodel.ConnectionViewModel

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

    var showLogoutDialog by remember { mutableStateOf(false) }
    var lastHandledAlertId by remember { mutableStateOf("") }
    val context = LocalContext.current
    val connectionViewModel = remember { ConnectionViewModel(context) }

    // Actualizar pantalla cuando cambia la pantalla inicial recibida por Intent o estado de autenticación
    LaunchedEffect(initialScreen) {
        currentScreen = initialScreen
    }

    // Si se activa externamente mediante Intent (Notificación FCM)
    LaunchedEffect(incomingAlertId, incomingAlertEmisor, incomingAlertHora) {
        if (incomingAlertId != null) {
            currentScreen = Screen.Alert
            activeAlertaId = incomingAlertId
            activeEmisor = incomingAlertEmisor ?: "Carlos Rivera"
            activeHora = incomingAlertHora ?: ""
        }
    }

    // Vigilante Global en tiempo real (Foreground Watcher) para interceptar alertas del grupo activo
    DisposableEffect(GroupSession.selectedGroupId) {
        val currentGroup = GroupSession.selectedGroupId
        if (currentGroup.isNotEmpty()) {
            val listener = alertViewModel.listenForIncomingAlerts(grupoId = currentGroup) { id, emisor, hora ->
                // Evitar duplicados comprobando que no sea la misma alerta ya manejada
                if (id != lastHandledAlertId) {
                    lastHandledAlertId = id
                    // Solo saltar a AlertScreen si está en pantallas principales de navegación
                    if (currentScreen in listOf(Screen.Home, Screen.History, Screen.Group, Screen.Config)) {
                        previousScreen = currentScreen
                        activeAlertaId = id
                        activeEmisor = emisor
                        activeHora = hora
                        currentScreen = Screen.Alert
                    }
                }
            }
            onDispose {
                listener?.remove()
            }
        } else {
            onDispose {}
        }
    }

    Scaffold(
        bottomBar = {
            // Mostrar menú solo en pantallas principales
            if (currentScreen in listOf(Screen.Home, Screen.History, Screen.Group, Screen.Config)) {
                BottomNavBar(
                    currentScreen = currentScreen,
                    onNavigate = { currentScreen = it },
                    onLogoutClick = { showLogoutDialog = true }
                )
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
                Screen.Home -> HomeScreen(connectionViewModel = connectionViewModel)
                Screen.Alert -> AlertScreen(
                    alertaId = activeAlertaId,
                    emisorNombre = activeEmisor,
                    hora = activeHora,
                    connectionViewModel = connectionViewModel,
                    onClose = {
                        // El receptor cierra la pantalla de alerta y regresa a su pantalla anterior
                        currentScreen = if (previousScreen != Screen.Alert) previousScreen else Screen.Home
                    }
                )
                Screen.History -> HistoryScreen(connectionViewModel = connectionViewModel)
                Screen.Group -> GroupScreen(onCreateGroupClick = { currentScreen = Screen.Create })
                Screen.Config -> ConfigScreen(connectionViewModel = connectionViewModel)
                Screen.Create -> CreateGroupScreen(onBack = { currentScreen = Screen.Group })
            }
        }
    }

    // Diálogo de confirmación de cierre de sesión
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Cerrar sesión", fontWeight = FontWeight.Bold) },
            text = { Text("¿Estás seguro que deseas salir de tu cuenta?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        runCatching {
                            FirebaseAuth.getInstance().signOut()
                        }
                        runCatching {
                            SecurePreferencesManager(context).clear()
                        }
                        currentScreen = Screen.Login
                    }
                ) {
                    Text("Confirmar", color = PanicRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutDialog = false }
                ) {
                    Text("Cancelar", color = TextGray)
                }
            }
        )
    }
}

// ---- BARRA DE NAVEGACIÓN INFERIOR ----
@Composable
fun BottomNavBar(
    currentScreen: Screen,
    onNavigate: (Screen) -> Unit,
    onLogoutClick: () -> Unit
) {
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
        // BOTÓN PARA CERRAR SESIÓN
        NavigationBarItem(
            icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Salir") },
            label = { Text("Salir", fontSize = 10.sp) },
            selected = false,
            onClick = { onLogoutClick() },
            colors = NavigationBarItemDefaults.colors(
                unselectedIconColor = TextGray,
                unselectedTextColor = TextGray
            )
        )
    }
}
