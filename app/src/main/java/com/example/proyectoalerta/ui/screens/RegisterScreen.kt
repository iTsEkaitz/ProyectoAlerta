package com.example.proyectoalerta.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectoalerta.ui.components.CustomTextField
import com.example.proyectoalerta.ui.components.Header
import com.example.proyectoalerta.ui.theme.GreenOk
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray
import com.example.proyectoalerta.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    onSave: () -> Unit,
    authViewModel: AuthViewModel = remember { AuthViewModel() },
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .imePadding()
                .padding(24.dp)
        ) {
            Header("Registrarse", onBack = onBack)
            Text("Crea tu cuenta", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("El primer paso para cuidar de los tuyos.", color = TextGray, fontSize = 14.sp)

            Spacer(modifier = Modifier.height(16.dp))
            CustomTextField(
                label = "Nombre completo",
                value = fullName,
                onValueChange = { fullName = it },
            )
            CustomTextField(
                label = "Correo electrónico",
                value = email,
                onValueChange = { email = it },
            )
            CustomTextField(
                label = "Usuario",
                value = username,
                onValueChange = { username = it },
            )
            CustomTextField(
                label = "Contraseña",
                value = password,
                onValueChange = { password = it },
                isPassword = true,
            )
            CustomTextField(
                label = "Confirmar contraseña",
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                isPassword = true,
            )

            Spacer(modifier = Modifier.height(16.dp))
            Column {
                val hasMinLength = (password.length >= 8) && password.any { it.isUpperCase() }
                val hasNumberAndSymbol = password.any { it.isDigit() } && password.any { !it.isLetterOrDigit() }
                val passwordsMatch = password.isNotEmpty() && (password == confirmPassword)

                Text(
                    "✓ Min. 8 caracteres y una mayúscula",
                    color = if (hasMinLength) GreenOk else TextGray,
                    fontSize = 11.sp,
                )
                Text(
                    "✓ Un número y un símbolo",
                    color = if (hasNumberAndSymbol) GreenOk else TextGray,
                    fontSize = 11.sp,
                )
                Text(
                    "✓ Las contraseñas coinciden",
                    color = if (passwordsMatch) GreenOk else TextGray,
                    fontSize = 11.sp,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = {
                    isLoading = true
                    authViewModel.register(
                        email = email,
                        password = password,
                        confirmPassword = confirmPassword,
                        fullName = fullName,
                        username = username,
                        onSuccess = {
                            isLoading = false
                            // Cumplimiento ISO 27400: Limpiar contraseñas en memoria
                            password = ""
                            confirmPassword = ""
                            Toast.makeText(
                                context,
                                "Cuenta creada exitosamente. Redirigiendo a inicio de sesión...",
                                Toast.LENGTH_LONG,
                            ).show()
                            onSave()
                        },
                        onError = { errorMessage ->
                            isLoading = false
                            // Cumplimiento ISO 27400: Limpiar contraseñas en memoria
                            password = ""
                            confirmPassword = ""
                            Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
                            scope.launch {
                                snackbarHostState.showSnackbar(errorMessage)
                            }
                        },
                    )
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PanicRed,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(50),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = "Guardar",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 16.sp,
                    )
                }
            }

            // Espaciador inferior para asegurar buen margen con scroll y teclado visible
            Spacer(modifier = Modifier.height(24.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }
}
