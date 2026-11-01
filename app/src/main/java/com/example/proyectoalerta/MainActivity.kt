package com.example.proyectoalerta // <--- CAMBIA ESTO por tu paquete

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

// ---- COLORES DEL DISEÑO ----
val PanicRed = Color(0xFFBD1721)
val BgLight = Color(0xFFFFFAF7)
val TextGray = Color(0xFF766F6C)
val BorderGray = Color(0xFF948D89)
val GreenOk = Color(0xFF31805D)
val AlertBg = Color(0xFFE3F5EB)
val CardGray = Color(0xFFF0EBE8)

// ---- ESTADOS DE NAVEGACIÓN (Agregados Register, Recover, Create) ----
enum class Screen { Login, Register, Recover, Home, Alert, History, Group, Config, Create }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    var currentScreen by remember { mutableStateOf(Screen.Login) }

    Scaffold(
        bottomBar = {
            // Mostrar menú solo en pantallas principales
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
                Screen.Register -> RegisterScreen(onBack = { currentScreen = Screen.Login }, onSave = { currentScreen = Screen.Create })
                Screen.Recover -> RecoverScreen(onBack = { currentScreen = Screen.Login })
                Screen.Home -> HomeScreen(onAlertTriggered = { currentScreen = Screen.Alert })
                Screen.Alert -> AlertScreen(onConfirm = { currentScreen = Screen.Home })
                Screen.History -> HistoryScreen()
                Screen.Group -> GroupScreen(onCreateGroupClick = { currentScreen = Screen.Create })
                Screen.Config -> ConfigScreen()
                Screen.Create -> CreateGroupScreen(onBack = { currentScreen = Screen.Group })
            }
        }
    }
}

// ---- COMPONENTES REUTILIZABLES ----
@Composable
fun CustomTextField(label: String, value: String, isPassword: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = {},
        label = { Text(label, fontSize = 10.sp, color = TextGray) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(8.dp),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = BorderGray,
            focusedBorderColor = PanicRed
        )
    )
}

@Composable
fun Header(title: String, onBack: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = Color.Black)
            }
        }
        Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
        Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = PanicRed)
    }
}

// ---- PANTALLA: LOGIN ----
@Composable
fun LoginScreen(onLoginSuccess: () -> Unit, onRegisterClick: () -> Unit, onRecoverClick: () -> Unit) {
    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Alerta de Pánico")
        Spacer(modifier = Modifier.height(40.dp))
        Text("Tu familia, más\ncerca.", fontSize = 32.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Entra para estar presente cuando más importa.", color = TextGray, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(32.dp))

        CustomTextField("Usuario", "ana.rivera")
        CustomTextField("Contraseña", "12345678", isPassword = true)

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onLoginSuccess,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
            shape = RoundedCornerShape(50)
        ) {
            Text("Iniciar sesión", fontWeight = FontWeight.Bold)
        }

        TextButton(onClick = onRecoverClick, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Olvidé contraseña", color = PanicRed, fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.weight(1f))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Text("¿Es tu primera vez aquí? ", color = TextGray, fontSize = 12.sp)
            Text("Registrarse", color = PanicRed, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.clickable { onRegisterClick() })
        }
    }
}

// ---- PANTALLA: REGISTRO ----
@Composable
fun RegisterScreen(onBack: () -> Unit, onSave: () -> Unit) {
    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Registrarse", onBack = onBack)
        Text("Crea tu cuenta", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("El primer paso para cuidar de los tuyos.", color = TextGray, fontSize = 14.sp)

        Spacer(modifier = Modifier.height(16.dp))
        CustomTextField("Nombre completo", "Ana Rivera")
        CustomTextField("Correo electrónico", "ana.rivera@correo.com")
        CustomTextField("Usuario", "ana.rivera")
        CustomTextField("Contraseña", "********", isPassword = true)
        CustomTextField("Confirmar contraseña", "********", isPassword = true)

        Spacer(modifier = Modifier.height(16.dp))
        Column {
            Text("✓ Min. 8 caracteres y una mayúscula", color = GreenOk, fontSize = 11.sp)
            Text("✓ Un número y un símbolo", color = GreenOk, fontSize = 11.sp)
            Text("✓ Las contraseñas coinciden", color = GreenOk, fontSize = 11.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
            shape = RoundedCornerShape(50)
        ) {
            Text("Guardar", fontWeight = FontWeight.Bold)
        }
    }
}

// ---- PANTALLA: RECUPERAR CONTRASEÑA ----
@Composable
fun RecoverScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Recuperar clave", onBack = onBack)
        Text("Vuelve a estar\nconectado", fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 32.sp)
        Text("Ingresa el correo de tu cuenta. Te enviaremos una clave temporal.", color = TextGray, fontSize = 14.sp)

        Spacer(modifier = Modifier.height(32.dp))
        CustomTextField("Correo electrónico", "ana.rivera@correo.com")

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = { },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
            shape = RoundedCornerShape(50)
        ) {
            Text("Enviar", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth().background(CardGray, RoundedCornerShape(8.dp)).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.AccessTime, contentDescription = null, tint = TextGray, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Clave temporal válida por 24h", color = TextGray, fontSize = 12.sp)
        }
    }
}

// ---- PANTALLA: CREAR / UNIRSE A GRUPO ----
@Composable
fun CreateGroupScreen(onBack: () -> Unit) {
    var isCreating by remember { mutableStateOf(true) }

    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Crear o unirse", onBack = onBack)

        // Tabs
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Column(modifier = Modifier.weight(1f).clickable { isCreating = true }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Crear", color = if(isCreating) PanicRed else TextGray, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(if(isCreating) PanicRed else Color.LightGray))
            }
            Column(modifier = Modifier.weight(1f).clickable { isCreating = false }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Unirse", color = if(!isCreating) PanicRed else TextGray, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(if(!isCreating) PanicRed else Color.LightGray))
            }
        }

        if (isCreating) {
            Text("Un espacio para los tuyos", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            CustomTextField("Nombre del grupo familiar", "Familia Rivera")
            Spacer(modifier = Modifier.height(16.dp))

            Column(modifier = Modifier.fillMaxWidth().background(CardGray, RoundedCornerShape(8.dp)).padding(16.dp)) {
                Text("CÓDIGO ÚNICO GENERADO", fontSize = 10.sp, color = TextGray)
                Text("RIV-8K2M", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Compártelo solo con tu familia.", fontSize = 10.sp, color = TextGray, modifier = Modifier.padding(top = 4.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                shape = RoundedCornerShape(50)
            ) {
                Text("Crear grupo", fontWeight = FontWeight.Bold)
            }
        } else {
            Text("Únete a tu familia", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            CustomTextField("Código de invitación", "Ej: RIV-8K2M")
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                shape = RoundedCornerShape(50)
            ) {
                Text("Unirse al grupo", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ---- PANTALLA: HOME ----
@Composable
fun HomeScreen(onAlertTriggered: () -> Unit) {
    var isHolding by remember { mutableStateOf(false) }
    var holdJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.padding(24.dp).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Header("Alerta de Pánico")
        Text("Hola, Ana", fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Start))
        Text("Familia Rivera · 4 miembros", color = TextGray, fontSize = 12.sp, modifier = Modifier.align(Alignment.Start))
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlertBg).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Bluetooth, contentDescription = null, tint = GreenOk)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("Arduino Casa · Conectado", fontWeight = FontWeight.Bold, color = GreenOk, fontSize = 14.sp)
                Text("Bluetooth activo · WiFi inactivo", fontSize = 10.sp, color = GreenOk)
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
                Text(if(isHolding) "Suelta para cancelar" else "Mantener 1s", color = Color.White, fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        Text("Al activarlo, avisaremos a todos los miembros de tu familia.", textAlign = TextAlign.Center, color = TextGray, fontSize = 12.sp)
    }
}

// ---- PANTALLA: ALERTA ----
@Composable
fun AlertScreen(onConfirm: () -> Unit) {
    var seconds by remember { mutableIntStateOf(15) }
    var confirmed by remember { mutableStateOf(false) }

    LaunchedEffect(seconds, confirmed) {
        if (seconds > 0 && !confirmed) {
            delay(1.seconds)
            seconds--
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(PanicRed).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Alerta de emergencia", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
            Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White)
        }
        Spacer(modifier = Modifier.height(32.dp))
        Text("AYUDA SOLICITADA", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text("Quién presionó", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
        Text("Carlos Rivera", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(32.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(180.dp).clip(CircleShape).border(4.dp, Color.White, CircleShape)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (confirmed) "✓" else "${seconds}s", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                Text(if (confirmed) "confirmado" else "para confirmar", color = Color.White, fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
        Text(if (confirmed) "Recepción confirmada" else "Hazle saber que estás aquí", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Confirma la recepción y contacta a Carlos.", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = { confirmed = true },
            enabled = !confirmed,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = PanicRed),
            shape = RoundedCornerShape(50)
        ) {
            Text(if (confirmed) "✓ Confirmado" else "Confirmar recepción", fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = onConfirm) {
            Text("Volver al inicio", color = Color.White)
        }
    }
}

// ---- PANTALLA: CONFIGURACIÓN ----
@Composable
fun ConfigScreen() {
    var isBluetoothEnabled by remember { mutableStateOf(true) }
    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Configuración IoT")
        Text("Conexión del Arduino", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(CardGray).padding(4.dp)) {
            Button(
                onClick = { isBluetoothEnabled = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = if (isBluetoothEnabled) Color(0xFFFFE3E4) else Color.Transparent, contentColor = if(isBluetoothEnabled) PanicRed else TextGray),
                shape = RoundedCornerShape(50)
            ) { Text("Bluetooth", fontSize = 12.sp) }

            Button(
                onClick = { isBluetoothEnabled = false },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = if (!isBluetoothEnabled) Color(0xFFFFE3E4) else Color.Transparent, contentColor = if (!isBluetoothEnabled) PanicRed else TextGray),
                shape = RoundedCornerShape(50)
            ) { Text("WiFi", fontSize = 12.sp) }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Dispositivos vinculados · 2", fontWeight = FontWeight.Bold, fontSize = 14.sp)

        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DeveloperBoard, contentDescription = null, tint = PanicRed)
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Arduino Casa", fontWeight = FontWeight.Bold)
                    Text("Conectado por Bluetooth", color = GreenOk, fontSize = 12.sp)
                }
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = GreenOk)
            }
        }
    }
}

// ---- PANTALLA: HISTORIAL ----
@Composable
fun HistoryScreen() {
    val alerts = listOf(
        Triple("Carlos Rivera", "26 oct 2026 · 09:41", "Pendiente"),
        Triple("Lucía Rivera", "26 oct 2026 · 08:12", "Confirmada"),
        Triple("Miguel Rivera", "25 oct 2026 · 19:36", "Confirmada")
    )

    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Historial")
        Text("Cada aviso cuenta", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Alertas más recientes", color = TextGray, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(alerts) { alert ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFFFE6E6)), contentAlignment = Alignment.Center) {
                            Text(alert.first.substring(0,1), color = PanicRed, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(alert.first, fontWeight = FontWeight.Bold)
                            Text(alert.second, fontSize = 10.sp, color = TextGray)
                            Text(alert.third, fontSize = 10.sp, color = if(alert.third == "Pendiente") PanicRed else GreenOk)
                        }
                    }
                }
            }
        }
    }
}

// ---- PANTALLA: GRUPO FAMILIAR (Actualizada con botón a Crear) ----
@Composable
fun GroupScreen(onCreateGroupClick: () -> Unit) {
    val members = listOf("Ana Rivera", "Carlos Rivera", "Lucía Rivera", "Miguel Rivera")
    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Grupo familiar")
        Text("Familia Rivera", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Código RIV-8K2M", color = TextGray, fontSize = 12.sp)

        Spacer(modifier = Modifier.height(8.dp))
        Text("Solo tú, como creadora, puedes agregar o eliminar miembros.", color = TextGray, fontSize = 10.sp, modifier = Modifier.background(CardGray, RoundedCornerShape(4.dp)).padding(8.dp))

        Spacer(modifier = Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
            items(members) { member ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFFFE6E6)), contentAlignment = Alignment.Center) {
                        Text(member.substring(0,1), color = PanicRed, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(member, fontWeight = FontWeight.Bold)
                        Text(if (member == "Ana Rivera") "Tú · Creadora" else "Miembro", fontSize = 10.sp, color = if (member == "Ana Rivera") PanicRed else TextGray)
                    }
                }
                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
            }
        }

        Button(
            onClick = { },
            modifier = Modifier.fillMaxWidth().height(50.dp).padding(bottom = 8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
            shape = RoundedCornerShape(50)
        ) {
            Text("Agregar miembro", fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = onCreateGroupClick, modifier = Modifier.fillMaxWidth()) {
            Text("Crear o unirse a otro grupo", color = TextGray, fontSize = 12.sp)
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