package com.example.proyectoalerta.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ViewModel encargado del envío, monitoreo y confirmación de alertas en Firestore.
 *
 * Flujo Emisor (Activador):
 * Al presionar el botón de pánico durante 1s, se crea un documento en la colección 'alertas'.
 *
 * Flujo Receptor (Monitoreo):
 * Escucha alertas en tiempo real, extrae emisor, hora e ID del documento, y permite
 * confirmar la recepción actualizando el documento en Firestore.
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
            "confirmaciones" to emptyList<Map<String, Any>>(),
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
     * Confirma la recepción de una alerta actualizando el documento en Firestore.
     * Cambia el estado a "confirmada" y agrega el UID del receptor y la hora de confirmación
     * tanto en campos dedicados como en el array de confirmaciones.
     */
    fun confirmAlert(
        alertaId: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val db = firestore ?: runCatching { FirebaseFirestore.getInstance() }.getOrNull()
        if (db == null) {
            onError("Firebase Firestore no está inicializado.")
            return
        }

        val currentUser = auth?.currentUser ?: runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        val currentUid = currentUser?.uid ?: "uid_receptor_default"
        val receptorNombre = currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Receptor familiar"
        val now = Timestamp.now()

        val confirmacionItem = mapOf(
            "receptorUid" to currentUid,
            "receptorNombre" to receptorNombre,
            "horaConfirmacion" to now,
        )

        val updateData = hashMapOf<String, Any>(
            "estado" to "confirmada",
            "confirmadoPor" to currentUid,
            "horaConfirmacion" to now,
            "confirmaciones" to FieldValue.arrayUnion(confirmacionItem),
        )

        if (alertaId.isBlank()) {
            // Si no hay ID registrado (modo simulado o prueba local)
            onSuccess()
            return
        }

        db.collection("alertas").document(alertaId)
            .update(updateData)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { exception ->
                onError(exception.localizedMessage ?: "Error al confirmar la recepción en Firestore")
            }
    }

    /**
     * Escucha en tiempo real las alertas pendientes del grupo familiar emitidas por otros usuarios.
     * Devuelve el ID del documento, el nombre del emisor y la hora formateada.
     */
    fun listenForIncomingAlerts(
        grupoId: String = "RIV-8K2M",
        onAlertReceived: (alertaId: String, emisorNombre: String, hora: String) -> Unit,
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
                        val doc = change.document
                        val emisorUid = doc.getString("emisorUid")

                        // Solo activar si proviene de otro dispositivo
                        if (emisorUid != null && emisorUid != currentUid) {
                            val id = doc.id
                            val emisorNombre = doc.getString("emisorNombre") ?: "Alguien de tu familia"
                            val timestamp = doc.getTimestamp("timestamp")
                            val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                            val hora = timestamp?.toDate()?.let { sdf.format(it) } ?: sdf.format(Date())

                            onAlertReceived(id, emisorNombre, hora)
                        }
                    }
                }
            }
    }
}
