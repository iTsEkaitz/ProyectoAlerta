package com.example.proyectoalerta.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

data class Alert(
    val id: String = "",
    val userName: String = "",
    val timestamp: Long = 0L,
    val status: String = ""
)

class AlertRepository(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {

    suspend fun saveAlert(userName: String, status: String = "Pendiente"): Result<Unit> {
        return try {
            val alertData = mapOf(
                "userName" to userName,
                "timestamp" to System.currentTimeMillis(),
                "status" to status
            )
            db.collection("alerts").add(alertData).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAlerts(): Result<List<Alert>> {
        return try {
            val snapshot = db.collection("alerts")
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .await()

            val alerts = snapshot.documents.map { doc ->
                Alert(
                    id = doc.id,
                    userName = doc.getString("userName") ?: "Desconocido",
                    timestamp = doc.getLong("timestamp") ?: 0L,
                    status = doc.getString("status") ?: "Pendiente"
                )
            }
            Result.success(alerts)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}