package com.example.proyectoalerta.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.viewmodel.AlertViewModel
import com.example.proyectoalerta.ui.viewmodel.ConnectionViewModel
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

@Composable
fun AlertScreen(
    alertaId: String = "",
    emisorNombre: String = "Carlos Rivera",
    hora: String = "",
    onClose: () -> Unit,
    connectionViewModel: ConnectionViewModel,
    alertViewModel: AlertViewModel = remember { AlertViewModel() }
) {
    var seconds by remember { mutableIntStateOf(15) }
    var confirmed by remember { mutableStateOf(false) }
    var isConfirming by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // Iniciar o reiniciar contador de 15 segundos al recibir la alerta
    LaunchedEffect(alertaId, emisorNombre) {
        seconds = 15
        confirmed = false
    }

    LaunchedEffect(seconds, confirmed) {
        if ((seconds > 0) && !confirmed) {
            delay(1.seconds)
            seconds--
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PanicRed)
            .verticalScroll(scrollState)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Alerta de emergencia", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
            Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White)
        }
        Spacer(modifier = Modifier.height(28.dp))
        Text("AYUDA SOLICITADA", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        if (hora.isNotBlank()) {
            Text("Hora de emisión: $hora", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text("Quién presionó", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
        Text(
            text = emisorNombre.ifBlank { "Un familiar" },
            color = Color.White,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(28.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(180.dp)
                .clip(CircleShape)
                .border(4.dp, Color.White, CircleShape),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (confirmed) "✓" else "${seconds}s", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                Text(if (confirmed) "confirmado" else "para confirmar", color = Color.White, fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(28.dp))
        Text(
            text = if (confirmed) "Recepción confirmada" else "Hazle saber que estás aquí",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = if (confirmed) "Has confirmado la recepción de la alerta de $emisorNombre." else "Confirma la recepción y contacta a $emisorNombre.",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {
                isConfirming = true
                alertViewModel.confirmAlert(
                    alertaId = alertaId,
                    onSuccess = {
                        isConfirming = false
                        confirmed = true
                        connectionViewModel.enviarComandoArduino(0x03)
                        Toast.makeText(context, "Recepción confirmada con éxito", Toast.LENGTH_SHORT).show()
                    },
                    onError = { errorMsg ->
                        isConfirming = false
                        Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
                    },
                )
            },
            enabled = !confirmed && !isConfirming,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = PanicRed,
                disabledContainerColor = Color.White.copy(alpha = 0.7f),
                disabledContentColor = PanicRed,
            ),
            shape = RoundedCornerShape(50),
        ) {
            if (isConfirming) {
                CircularProgressIndicator(
                    color = PanicRed,
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Text(
                    text = if (confirmed) "✓ Confirmado" else "Confirmar recepción",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Botón "Volver al inicio" para cerrar la alerta y regresar a Home
        TextButton(onClick = onClose) {
            Text("Volver al inicio", color = Color.White, fontSize = 15.sp)
        }
    }
}
