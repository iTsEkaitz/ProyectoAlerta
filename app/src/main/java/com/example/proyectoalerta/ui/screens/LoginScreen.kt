package com.example.proyectoalerta.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectoalerta.ui.components.CustomTextField
import com.example.proyectoalerta.ui.components.Header
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit, onRegisterClick: () -> Unit, onRecoverClick: () -> Unit) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Alerta de Pánico")
        Spacer(modifier = Modifier.height(40.dp))
        Text("Tu familia, más\ncerca.", fontSize = 32.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Entra para estar presente cuando más importa.", color = TextGray, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(32.dp))

        CustomTextField(
            label = "Usuario",
            value = username,
            onValueChange = { username = it }
        )
        CustomTextField(
            label = "Contraseña",
            value = password,
            onValueChange = { password = it },
            isPassword = true
        )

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
