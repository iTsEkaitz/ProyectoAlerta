package com.example.proyectoalerta.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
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
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray
import com.example.proyectoalerta.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onRegisterClick: () -> Unit,
    onRecoverClick: () -> Unit,
    authViewModel: AuthViewModel = remember { AuthViewModel() },
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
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
            Header("Alerta de Pánico")
            Spacer(modifier = Modifier.height(40.dp))
            Text("Tu familia, más\ncerca.", fontSize = 32.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Entra para estar presente cuando más importa.", color = TextGray, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(32.dp))

            CustomTextField(
                label = "Correo electrónico",
                value = email,
                onValueChange = { email = it },
            )
            CustomTextField(
                label = "Contraseña",
                value = password,
                onValueChange = { password = it },
                isPassword = true,
            )

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    isLoading = true
                    authViewModel.login(
                        email = email,
                        password = password,
                        onSuccess = {
                            isLoading = false
                            // ISO 27400: Limpiar la contraseña en memoria inmediatamente tras el envío
                            password = ""
                            onLoginSuccess()
                        },
                        onError = { errorMessage ->
                            isLoading = false
                            // ISO 27400: Limpiar la contraseña en memoria tras fallos
                            password = ""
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
                    Text("Iniciar sesión", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                }
            }

            TextButton(
                onClick = onRecoverClick,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text("Olvidé contraseña", color = PanicRed, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                Text("¿Es tu primera vez aquí? ", color = TextGray, fontSize = 12.sp)
                Text(
                    "Registrarse",
                    color = PanicRed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { onRegisterClick() },
                )
            }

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
