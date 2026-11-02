package com.example.proyectoalerta.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/**
 * ViewModel encargado del envío y gestión de alertas en Firestore.
 *
 * Flujo Emisor (Activador):
 * Al presionar el botón de pánico durante 1s, se crea un documento en la colección 'alertas'.
 * El emisor permanece en HomeScreen y recibe confirmación del envío.
 *
 * Flujo Receptor:
 * Escucha alertas en tiempo real en primer plano (Sesión 10) o recibe notificación FCM (segundo plano).
 */
class AlertViewModel(
    private val firestore: FirebaseFirestore? = runCatching { FirebaseFirestore.getInstance() }.getOrNull(),
    private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull(),
) : ViewModel() {

    fun sendPanicAlert(
        emisorNombreDefault: String = "Ana Rivera",
        grupoId: String = "RIV-8K2M",
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val db = firestore ?: runCatching { FirebaseFirestore.getInstance() }.getOrNull()
        if (db == null) {
            onError("Firebase Firestore no está inicializado. Verifica el archivo google-services.json.")
            return
        }

        val currentUser = auth?.currentUser ?: runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        val emisorUid = currentUser?.uid ?: "uid_default_ana"
        val nombre = currentUser?.displayName?.takeIf { it.isNotBlank() } ?: emisorNombreDefault

        val alertData = hashMapOf(
            "emisorUid" to emisorUid,
            "emisorNombre" to nombre,
            "timestamp" to Timestamp.now(),
            "estado" to "pendiente",
            "grupoId" to grupoId,
        )

        db.collection("alertas")
            .add(alertData)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { exception ->
                onError(exception.localizedMessage ?: "Error al enviar la alerta a Firestore")
            }
    }

    /**
     * Escucha en tiempo real (foreground) las alertas del grupo familiar.
     * Si otro dispositivo activa la alarma, notifica para navegar a AlertScreen.
     */
    fun listenForIncomingAlerts(
        grupoId: String = "RIV-8K2M",
        onAlertReceived: (emisorNombre: String) -> Unit,
    ): ListenerRegistration? {
        val db = firestore ?: runCatching { FirebaseFirestore.getInstance() }.getOrNull() ?: return null
        val currentUid = auth?.currentUser?.uid

        return db.collection("alertas")
            .whereEqualTo("grupoId", grupoId)
            .whereEqualTo("estado", "pendiente")
            .addSnapshotListener { snapshots, error ->
                if (error != null || snapshots == null) return@addSnapshotListener
                for (change in snapshots.documentChanges) {
                    if (change.type == DocumentChange.Type.ADDED) {
                        val emisorUid = change.document.getString("emisorUid")
                        // Solo se reacciona si el emisor es otro dispositivo/usuario
                        if (emisorUid != null && emisorUid != currentUid) {
                            val emisorNombre = change.document.getString("emisorNombre") ?: "Alguien de tu familia"
                            onAlertReceived(emisorNombre)
                        }
                    }
                }
            }
    }
}
