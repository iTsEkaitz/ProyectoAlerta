package com.example.proyectoalerta.ui.screens

import android.util.Patterns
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

    var fullNameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var usernameError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmPasswordError by remember { mutableStateOf<String?>(null) }

    var isLoading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    fun validateInputs(): Boolean {
        var isValid = true

        if (fullName.trim().isEmpty()) {
            fullNameError = "El nombre completo es obligatorio"
            isValid = false
        } else {
            fullNameError = null
        }

        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty()) {
            emailError = "El correo electrónico es obligatorio"
            isValid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            emailError = "Formato de correo no válido (ej. usuario@dominio.com)"
            isValid = false
        } else {
            emailError = null
        }

        if (username.trim().isEmpty()) {
            usernameError = "El nombre de usuario es obligatorio"
            isValid = false
        } else {
            usernameError = null
        }

        val hasMinLength = password.length >= 8
        val hasUpperCase = password.any { it.isUpperCase() }
        val hasNumber = password.any { it.isDigit() }

        if (password.isEmpty()) {
            passwordError = "La contraseña es obligatoria"
            isValid = false
        } else if (!hasMinLength || !hasUpperCase || !hasNumber) {
            passwordError = "Mínimo 8 caracteres, una mayúscula y un número"
            isValid = false
        } else {
            passwordError = null
        }

        if (confirmPassword.isEmpty()) {
            confirmPasswordError = "Confirma tu contraseña"
            isValid = false
        } else if (password != confirmPassword) {
            confirmPasswordError = "Las contraseñas no coinciden"
            isValid = false
        } else {
            confirmPasswordError = null
        }

        return isValid
    }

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
                onValueChange = {
                    fullName = it
                    if (fullNameError != null) fullNameError = null
                },
                isError = fullNameError != null,
                errorMessage = fullNameError,
            )
            CustomTextField(
                label = "Correo electrónico",
                value = email,
                onValueChange = {
                    email = it
                    if (emailError != null) emailError = null
                },
                isError = emailError != null,
                errorMessage = emailError,
            )
            CustomTextField(
                label = "Usuario",
                value = username,
                onValueChange = {
                    username = it
                    if (usernameError != null) usernameError = null
                },
                isError = usernameError != null,
                errorMessage = usernameError,
            )
            CustomTextField(
                label = "Contraseña",
                value = password,
                onValueChange = {
                    password = it
                    if (passwordError != null) passwordError = null
                },
                isPassword = true,
                isError = passwordError != null,
                errorMessage = passwordError,
            )
            CustomTextField(
                label = "Confirmar contraseña",
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    if (confirmPasswordError != null) confirmPasswordError = null
                },
                isPassword = true,
                isError = confirmPasswordError != null,
                errorMessage = confirmPasswordError,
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
                    if (!validateInputs()) return@Button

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
