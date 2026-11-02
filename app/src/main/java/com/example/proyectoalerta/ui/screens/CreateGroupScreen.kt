package com.example.proyectoalerta.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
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
import com.example.proyectoalerta.ui.theme.CardGray
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray
import com.example.proyectoalerta.ui.viewmodel.GroupViewModel

@Composable
fun CreateGroupScreen(
    onBack: () -> Unit,
    groupViewModel: GroupViewModel = remember { GroupViewModel() }
) {
    var isCreating by remember { mutableStateOf(true) }
    var groupName by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .imePadding()
            .padding(24.dp)
    ) {
        Header("Crear o unirse", onBack = onBack)

        // Tabs
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { isCreating = true },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Crear", color = if (isCreating) PanicRed else TextGray, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(if (isCreating) PanicRed else Color.LightGray))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { isCreating = false },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Unirse", color = if (!isCreating) PanicRed else TextGray, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(if (!isCreating) PanicRed else Color.LightGray))
            }
        }

        if (isCreating) {
            Text("Un espacio para los tuyos", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            CustomTextField(
                label = "Nombre del grupo familiar",
                value = groupName,
                onValueChange = { groupName = it }
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(modifier = Modifier.fillMaxWidth().background(CardGray, RoundedCornerShape(8.dp)).padding(16.dp)) {
                Text("GENERACIÓN AUTOMÁTICA", fontSize = 10.sp, color = TextGray)
                Text("Código Familiar Único", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Al crear el grupo se asignará un código para compartir con tus familiares.", fontSize = 11.sp, color = TextGray, modifier = Modifier.padding(top = 4.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = {
                    isLoading = true
                    groupViewModel.createGroup(
                        nombre = groupName,
                        onSuccess = {
                            isLoading = false
                            Toast.makeText(context, "Grupo familiar creado con éxito", Toast.LENGTH_SHORT).show()
                            onBack()
                        },
                        onError = { errMsg ->
                            isLoading = false
                            Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
                        }
                    )
                },
                enabled = !isLoading && groupName.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                shape = RoundedCornerShape(50)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Text("Crear grupo", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            Text("Únete a tu familia", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            CustomTextField(
                label = "Código de invitación",
                value = inviteCode,
                onValueChange = { inviteCode = it }
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = {
                    isLoading = true
                    groupViewModel.joinGroupByCode(
                        code = inviteCode,
                        onSuccess = {
                            isLoading = false
                            Toast.makeText(context, "Te has unido al grupo familiar", Toast.LENGTH_SHORT).show()
                            onBack()
                        },
                        onError = { errMsg ->
                            isLoading = false
                            Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
                        }
                    )
                },
                enabled = !isLoading && inviteCode.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                shape = RoundedCornerShape(50)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Text("Unirse al grupo", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
