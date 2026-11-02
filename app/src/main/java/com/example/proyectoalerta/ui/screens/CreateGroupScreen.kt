package com.example.proyectoalerta.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun CreateGroupScreen(onBack: () -> Unit) {
    var isCreating by remember { mutableStateOf(true) }
    var groupName by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val currentUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db = FirebaseFirestore.getInstance()

    val generatedCode = remember { "FAM-${(1000..9999).random()}" }

    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Header("Crear o unirse", onBack = onBack)

        // Tabs
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Column(modifier = Modifier.weight(1f).clickable { isCreating = true }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Crear", color = if (isCreating) PanicRed else TextGray, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(if (isCreating) PanicRed else Color.LightGray))
            }
            Column(modifier = Modifier.weight(1f).clickable { isCreating = false }, horizontalAlignment = Alignment.CenterHorizontally) {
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
                Text("CÓDIGO ÚNICO GENERADO", fontSize = 10.sp, color = TextGray)
                Text(generatedCode, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Compártelo solo con tu familia.", fontSize = 10.sp, color = TextGray, modifier = Modifier.padding(top = 4.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = {
                    if (groupName.trim().isEmpty()) {
                        Toast.makeText(context, "Ingresa un nombre para el grupo", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (currentUid.isEmpty()) {
                        Toast.makeText(context, "Usuario no autenticado", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    isLoading = true
                    val groupRef = db.collection("groups").document()
                    val groupId = groupRef.id
                    val groupData = mapOf(
                        "nombreGrupo" to groupName.trim(),
                        "creadorId" to currentUid,
                        "codigo" to generatedCode,
                        "members" to listOf(currentUid)
                    )

                    groupRef.set(groupData)
                        .addOnSuccessListener {
                            db.collection("usuarios").document(currentUid)
                                .update("misGrupos", FieldValue.arrayUnion(groupId))
                                .addOnCompleteListener {
                                    isLoading = false
                                    Toast.makeText(context, "Grupo creado exitosamente", Toast.LENGTH_SHORT).show()
                                    GroupSession.selectedGroupId = groupId
                                    GroupSession.selectedGroupName = groupName.trim()
                                    GroupSession.selectedGroupCode = generatedCode
                                    onBack()
                                }
                        }
                        .addOnFailureListener { e ->
                            isLoading = false
                            Toast.makeText(context, "Error al crear grupo: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                        }
                },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                shape = RoundedCornerShape(50)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text("Crear grupo", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            Text("Únete a tu familia", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            CustomTextField(
                label = "Código de invitación (ej. FAM-1234)",
                value = inviteCode,
                onValueChange = { inviteCode = it }
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = {
                    val code = inviteCode.trim().uppercase()
                    if (code.isEmpty()) {
                        Toast.makeText(context, "Ingresa un código de invitación", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (currentUid.isEmpty()) {
                        Toast.makeText(context, "Usuario no autenticado", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    isLoading = true
                    db.collection("groups")
                        .whereEqualTo("codigo", code)
                        .get()
                        .addOnSuccessListener { snapshot ->
                            if (snapshot.isEmpty) {
                                isLoading = false
                                Toast.makeText(context, "Código de grupo no encontrado", Toast.LENGTH_SHORT).show()
                                return@addOnSuccessListener
                            }

                            val groupDoc = snapshot.documents.first()
                            val groupId = groupDoc.id
                            val groupNameFound = groupDoc.getString("nombreGrupo") ?: "Grupo Familiar"
                            val members = groupDoc.get("members") as? List<*> ?: emptyList<Any>()

                            if (members.contains(currentUid)) {
                                isLoading = false
                                Toast.makeText(context, "Ya eres miembro de este grupo", Toast.LENGTH_SHORT).show()
                                GroupSession.selectedGroupId = groupId
                                GroupSession.selectedGroupName = groupNameFound
                                GroupSession.selectedGroupCode = code
                                onBack()
                                return@addOnSuccessListener
                            }

                            db.runBatch { batch ->
                                batch.update(groupDoc.reference, "members", FieldValue.arrayUnion(currentUid))
                                batch.update(db.collection("usuarios").document(currentUid), "misGrupos", FieldValue.arrayUnion(groupId))
                            }.addOnSuccessListener {
                                isLoading = false
                                Toast.makeText(context, "Te has unido al grupo exitosamente", Toast.LENGTH_SHORT).show()
                                GroupSession.selectedGroupId = groupId
                                GroupSession.selectedGroupName = groupNameFound
                                GroupSession.selectedGroupCode = code
                                onBack()
                            }.addOnFailureListener { e ->
                                isLoading = false
                                Toast.makeText(context, "Error al unirse: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .addOnFailureListener { e ->
                            isLoading = false
                            Toast.makeText(context, "Error al buscar grupo: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                        }
                },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PanicRed),
                shape = RoundedCornerShape(50)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text("Unirse al grupo", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
