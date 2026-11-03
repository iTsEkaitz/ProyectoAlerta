package com.example.proyectoalerta.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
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
import com.example.proyectoalerta.ui.components.Header
import com.example.proyectoalerta.ui.theme.CardGray
import com.example.proyectoalerta.ui.theme.GreenOk
import com.example.proyectoalerta.ui.theme.PanicRed
import com.example.proyectoalerta.ui.theme.TextGray
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

object GroupSession {
    var selectedGroupId by mutableStateOf("")
    var selectedGroupName by mutableStateOf("Mi Familia")
    var selectedGroupCode by mutableStateOf("RIV-8K2M")
}

data class GroupItem(
    val id: String,
    val nombreGrupo: String,
    val creadorId: String,
    val codigo: String,
    val members: List<String>
)

@Composable
fun GroupScreen(onCreateGroupClick: () -> Unit) {
    val context = LocalContext.current
    val currentUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db = FirebaseFirestore.getInstance()

    var groups by remember { mutableStateOf<List<GroupItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var actionLoading by remember { mutableStateOf(false) }
    var memberNames by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    var showLeaveDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Cargar grupos del usuario actual (LÓGICA ORIGINAL INTACTA)
    LaunchedEffect(currentUid) {
        if (currentUid.isNotEmpty()) {
            db.collection("groups")
                .whereArrayContains("members", currentUid)
                .get()
                .addOnSuccessListener { snapshot ->
                    val list = snapshot.documents.map { doc ->
                        GroupItem(
                            id = doc.id,
                            nombreGrupo = doc.getString("nombreGrupo") ?: doc.getString("name") ?: "Grupo Familiar",
                            creadorId = doc.getString("creadorId") ?: "",
                            codigo = doc.getString("codigo") ?: doc.getString("code") ?: "ABC-1234",
                            members = (doc.get("members") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        )
                    }
                    groups = list
                    if (list.isNotEmpty() && GroupSession.selectedGroupId.isEmpty()) {
                        GroupSession.selectedGroupId = list[0].id
                        GroupSession.selectedGroupName = list[0].nombreGrupo
                        GroupSession.selectedGroupCode = list[0].codigo
                    }
                    isLoading = false
                }
                .addOnFailureListener {
                    isLoading = false
                }
        }
    }

    // Obtener nombres de los miembros del grupo seleccionado
    val activeGroup = groups.find { it.id == GroupSession.selectedGroupId } ?: groups.firstOrNull()

    LaunchedEffect(activeGroup) {
        activeGroup?.members?.let { memberUids ->
            if (memberUids.isNotEmpty()) {
                db.collection("usuarios")
                    .whereIn(FieldPath.documentId(), memberUids.take(10))
                    .get()
                    .addOnSuccessListener { snapshot ->
                        val map = mutableMapOf<String, String>()
                        snapshot.documents.forEach { doc ->
                            val uid = doc.id
                            val name = doc.getString("nombre") ?: "Miembro"
                            map[uid] = name
                        }
                        memberNames = map
                    }
            }
        }
    }

    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Grupo familiar")

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PanicRed)
            }
        } else {
            Text(activeGroup?.nombreGrupo ?: "Selecciona un grupo", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Código: ${activeGroup?.codigo ?: "---"}", color = TextGray, fontSize = 12.sp)

            Spacer(modifier = Modifier.height(12.dp))

            // Selector de Mis Grupos
            Text("Tus Grupos Familiares:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextGray)
            Spacer(modifier = Modifier.height(4.dp))
            
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(groups) { g ->
                    val isSelected = g.id == GroupSession.selectedGroupId
                    Surface(
                        onClick = {
                            GroupSession.selectedGroupId = g.id
                            GroupSession.selectedGroupName = g.nombreGrupo
                            GroupSession.selectedGroupCode = g.codigo
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) Color(0xFFFFE3E4) else CardGray
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Group, contentDescription = null, tint = if (isSelected) PanicRed else TextGray, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(g.nombreGrupo, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, color = if (isSelected) PanicRed else Color.Black)
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = GreenOk, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Integrantes del grupo (${activeGroup?.members?.size ?: 0})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                items(activeGroup?.members ?: emptyList()) { memberUid ->
                    val memberName = memberNames[memberUid] ?: if (memberUid == currentUid) "Tú" else "Miembro (${memberUid.take(6)})"
                    val isCreator = memberUid == activeGroup?.creadorId

                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFFFE6E6)), contentAlignment = Alignment.Center) {
                            Text(memberName.take(1).uppercase(), color = PanicRed, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (memberUid == currentUid) "$memberName (Tú)" else memberName, fontWeight = FontWeight.Bold)
                            Text(if (isCreator) "Creador / Administrador" else "Miembro", fontSize = 10.sp, color = if (isCreator) PanicRed else TextGray)
                        }
                    }
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                }
            }

            // Botón según rol (Salir del grupo / Eliminar grupo)
            activeGroup?.let { g ->
                val isCreator = g.creadorId == currentUid

                Spacer(modifier = Modifier.height(8.dp))
                if (isCreator) {
                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PanicRed),
                        border = BorderStroke(1.dp, PanicRed),
                        shape = RoundedCornerShape(50),
                        enabled = !actionLoading
                    ) {
                        if (actionLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = PanicRed)
                        } else {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = PanicRed)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Eliminar grupo", fontWeight = FontWeight.Bold, color = PanicRed)
                        }
                    }
                } else {
                    TextButton(
                        onClick = { showLeaveDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !actionLoading
                    ) {
                        if (actionLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PanicRed)
                        } else {
                            Text("Salir del grupo", color = PanicRed, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    activeGroup?.let { g ->
                        Toast.makeText(context, "Código de invitación: ${g.codigo}", Toast.LENGTH_LONG).show()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).padding(bottom = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                shape = RoundedCornerShape(50)
            ) {
                Text("Ver código de invitación", fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onCreateGroupClick, modifier = Modifier.fillMaxWidth()) {
                Text("Crear o unirse a otro grupo", color = TextGray, fontSize = 12.sp)
            }
        }
    }

    // Diálogo de confirmación: Salir del grupo
    if (showLeaveDialog && activeGroup != null) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("Salir del grupo") },
            text = { Text("¿Estás seguro que deseas salir de ${activeGroup.nombreGrupo}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLeaveDialog = false
                        actionLoading = true
                        db.collection("groups").document(activeGroup.id)
                            .update("members", FieldValue.arrayRemove(currentUid))
                            .addOnSuccessListener {
                                db.collection("usuarios").document(currentUid)
                                    .update("misGrupos", FieldValue.arrayRemove(activeGroup.id))
                                    .addOnCompleteListener {
                                        Toast.makeText(context, "Has salido del grupo", Toast.LENGTH_SHORT).show()
                                        groups = groups.filter { it.id != activeGroup.id }
                                        if (groups.isNotEmpty()) {
                                            GroupSession.selectedGroupId = groups[0].id
                                            GroupSession.selectedGroupName = groups[0].nombreGrupo
                                            GroupSession.selectedGroupCode = groups[0].codigo
                                        } else {
                                            GroupSession.selectedGroupId = ""
                                        }
                                        actionLoading = false
                                    }
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                actionLoading = false
                            }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = PanicRed)
                ) {
                    Text("Salir", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Diálogo de advertencia: Eliminar grupo
    if (showDeleteDialog && activeGroup != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Eliminar grupo") },
            text = { Text("Esta acción eliminará el grupo para TODOS los miembros y no se puede deshacer. ¿Continuar?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        actionLoading = true
                        db.collection("groups").document(activeGroup.id)
                            .delete()
                            .addOnSuccessListener {
                                Toast.makeText(context, "Grupo eliminado", Toast.LENGTH_SHORT).show()
                                groups = groups.filter { it.id != activeGroup.id }
                                if (groups.isNotEmpty()) {
                                    GroupSession.selectedGroupId = groups[0].id
                                    GroupSession.selectedGroupName = groups[0].nombreGrupo
                                    GroupSession.selectedGroupCode = groups[0].codigo
                                } else {
                                    GroupSession.selectedGroupId = ""
                                }
                                actionLoading = false
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                actionLoading = false
                            }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = PanicRed)
                ) {
                    Text("Eliminar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
