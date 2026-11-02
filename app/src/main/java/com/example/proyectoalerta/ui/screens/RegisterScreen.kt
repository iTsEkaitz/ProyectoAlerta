package com.example.proyectoalerta.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectoalerta.ui.components.CustomTextField
import com.example.proyectoalerta.ui.components.Header
import com.example.proyectoalerta.ui.theme.GreenOk
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray

@Composable
fun RegisterScreen(onBack: () -> Unit, onSave: () -> Unit) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Registrarse", onBack = onBack)
        Text("Crea tu cuenta", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("El primer paso para cuidar de los tuyos.", color = TextGray, fontSize = 14.sp)

        Spacer(modifier = Modifier.height(16.dp))
        CustomTextField(
            label = "Nombre completo",
            value = fullName,
            onValueChange = { fullName = it }
        )
        CustomTextField(
            label = "Correo electrónico",
            value = email,
            onValueChange = { email = it }
        )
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
        CustomTextField(
            label = "Confirmar contraseña",
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            isPassword = true
        )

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
