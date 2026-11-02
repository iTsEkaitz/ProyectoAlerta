package com.example.proyectoalerta.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectoalerta.ui.components.CustomTextField
import com.example.proyectoalerta.ui.components.Header
import com.example.proyectoalerta.ui.theme.CardGray
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray
import com.example.proyectoalerta.ui.viewmodel.GroupViewModel
import kotlinx.coroutines.launch

@Composable
fun GroupScreen(
    onCreateGroupClick: () -> Unit,
    groupViewModel: GroupViewModel = remember { GroupViewModel() }
) {
    val uiState by groupViewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showAddDialog by remember { mutableStateOf(false) }
    var emailToAdd by remember { mutableStateOf("") }
    var isAdding by remember { mutableStateOf(false) }

    // Diálogo para que el creador agregue un miembro por correo
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isAdding) showAddDialog = false
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, tint = PanicRed)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Agregar a familiar", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            },
            text = {
                Column {
                    Text(
                        "Ingresa el correo electrónico de la persona registrada que deseas añadir al grupo.",
                        color = TextGray,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    CustomTextField(
                        label = "Correo electrónico",
                        value = emailToAdd,
                        onValueChange = { emailToAdd = it }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isAdding = true
                        groupViewModel.addMemberByEmail(
                            email = emailToAdd,
                            onSuccess = { successMsg ->
                                isAdding = false
                                showAddDialog = false
                                emailToAdd = ""
                                Toast.makeText(context, successMsg, Toast.LENGTH_SHORT).show()
                                scope.launch { snackbarHostState.showSnackbar(successMsg) }
                            },
                            onError = { errorMsg ->
                                isAdding = false
                                Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                                scope.launch { snackbarHostState.showSnackbar(errorMsg) }
                            }
                        )
                    },
                    enabled = !isAdding && emailToAdd.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                    shape = RoundedCornerShape(50)
                ) {
                    if (isAdding) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Agregar", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddDialog = false },
                    enabled = !isAdding
                ) {
                    Text("Cancelar", color = TextGray)
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
            Header("Grupo familiar")
            Text(uiState.nombreGrupo, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Código ${uiState.codigoGrupo}", color = TextGray, fontSize = 12.sp)

            Spacer(modifier = Modifier.height(8.dp))
            val roleInfoText = if (uiState.esCreador) {
                "Eres el creador del grupo. Puedes agregar o eliminar miembros de tu familia."
            } else {
                "Perteneces a este grupo familiar. Solo el creador puede agregar o eliminar miembros."
            }
            Text(
                roleInfoText,
                color = TextGray,
                fontSize = 11.sp,
                modifier = Modifier
                    .background(CardGray, RoundedCornerShape(6.dp))
                    .padding(8.dp)
                    .fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (uiState.isLoading && uiState.miembros.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PanicRed)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(uiState.miembros, key = { it.uid }) { member ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFE6E6)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = member.nombre.take(1).uppercase(),
                                    color = PanicRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(member.nombre, fontWeight = FontWeight.Bold)
                                val subText = if (member.esCreador) {
                                    "Creador del grupo"
                                } else {
                                    member.email.ifBlank { "Miembro familiar" }
                                }
                                Text(
                                    text = subText,
                                    fontSize = 11.sp,
                                    color = if (member.esCreador) PanicRed else TextGray
                                )
                            }

                            // Botón de eliminar (ícono de papelera): visible únicamente si el usuario es creador
                            // y NO se muestra para el propio creador (solo creador puede eliminar a otros)
                            if (uiState.esCreador && !member.esCreador) {
                                IconButton(
                                    onClick = {
                                        groupViewModel.removeMember(
                                            targetUid = member.uid,
                                            onSuccess = { msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            },
                                            onError = { errMsg ->
                                                Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
                                                scope.launch { snackbarHostState.showSnackbar(errMsg) }
                                            }
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Eliminar miembro",
                                        tint = PanicRed
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                    }
                }
            }

            // Botón "Agregar miembro" (habilitado con feedback según rol de creador)
            if (uiState.esCreador) {
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .padding(bottom = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Agregar miembro", fontWeight = FontWeight.Bold)
                }
            }

            TextButton(
                onClick = onCreateGroupClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Crear o unirse a otro grupo", color = TextGray, fontSize = 12.sp)
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }
}
