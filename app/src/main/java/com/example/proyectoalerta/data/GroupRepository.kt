package com.example.proyectoalerta.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class GroupRepository(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {

    suspend fun createGroup(groupName: String, code: String, ownerId: String): Result<Unit> {
        return try {
            val groupData = mapOf(
                "name" to groupName,
                "code" to code,
                "ownerId" to ownerId,
                "members" to listOf(ownerId)
            )
            db.collection("groups").add(groupData).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun joinGroup(code: String, userId: String): Result<Unit> {
        return try {
            val snapshot = db.collection("groups").whereEqualTo("code", code).get().await()
            if (snapshot.isEmpty) return Result.failure(Exception("Código no encontrado"))

            val groupDoc = snapshot.documents.first()
            val currentMembers = groupDoc.get("members") as? List<*> ?: emptyList<String>()
            val updatedMembers = currentMembers + userId

            db.collection("groups").document(groupDoc.id)
                .update("members", updatedMembers).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}