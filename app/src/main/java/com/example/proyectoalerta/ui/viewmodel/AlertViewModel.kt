package com.example.proyectoalerta.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class AlertViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()

    /**
     * Crea una nueva alerta en Firestore (desde la app o Arduino).
     * Se marca como "pendiente" y queda asociada al grupo seleccionado.
     */
    fun crearAlerta(
        grupoId: String,
        emisorUid: String,
        emisorNombre: String,
        origen: String = "app",
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (grupoId.isEmpty()) {
            onError("No hay grupo seleccionado")
            return
        }
        if (emisorUid.isEmpty()) {
            onError("Usuario no autenticado")
            return
        }

        val alertaData = mapOf(
            "grupoId" to grupoId,
            "emisorUid" to emisorUid,
            "emisorNombre" to emisorNombre,
            "timestamp" to Timestamp.now(),
            "estado" to "pendiente",
            "origen" to origen
        )

        db.collection("alertas").add(alertaData)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { e ->
                onError(e.localizedMessage ?: "Error al guardar la alerta")
            }
    }

    /**
     * Crea una nueva alerta en Firestore cuando el Arduino envía 0x01 por BLE.
     */
    fun crearAlertaDesdeArduino(
        grupoId: String,
        emisorUid: String,
        emisorNombre: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        crearAlerta(grupoId, emisorUid, emisorNombre, origen = "arduino", onSuccess, onError)
    }

    /**
     * Confirma una alerta existente (marca como confirmada).
     */
    fun confirmAlert(
        alertaId: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            onError("Usuario no autenticado")
            return
        }

        val alertaRef = db.collection("alertas").document(alertaId)

        // Actualizamos estado, quién confirmó y hora
        val updates = mapOf(
            "estado" to "confirmada",
            "confirmadoPor" to currentUser.uid,
            "horaConfirmacion" to Timestamp.now()
        )

        alertaRef.update(updates)
            .addOnSuccessListener {
                // Añadimos también al array de confirmaciones (opcional, para historial)
                val confirmacion = mapOf(
                    "uid" to currentUser.uid,
                    "timestamp" to Timestamp.now()
                )
                alertaRef.update("confirmaciones", FieldValue.arrayUnion(confirmacion))
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { e ->
                        // No es crítico si falla el array; ya quedó el estado principal
                        onSuccess()
                    }
            }
            .addOnFailureListener { e ->
                onError(e.localizedMessage ?: "Error al confirmar la alerta")
            }
    }
}