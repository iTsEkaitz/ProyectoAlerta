package com.example.proyectoalerta.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import com.example.proyectoalerta.data.BleIoT
import com.example.proyectoalerta.data.Pendientes
import com.example.proyectoalerta.ui.screens.GroupSession

class ConnectionViewModel(
    private val context: Context,
    private val alertViewModel: AlertViewModel = AlertViewModel()
) : ViewModel() {

    val ble = BleIoT(context.applicationContext)
    private val pendientes = Pendientes(context)

    init {
        ble.alRecibir = { bytes ->
            // Verificamos que la trama sea válida y segura
            if (esTramaValida(bytes)) {
                val tipo = bytes[1].toInt() and 0xFF
                val valor = bytes[2].toInt() and 0xFF

                // TIPO_BOTON es 0x01 (definido en el .ino)
                if (tipo == 0x01 && valor == 0x01) {
                    // ¡BOTÓN PRESIONADO!
                    val targetGroupId = GroupSession.selectedGroupId.ifEmpty { "RIV-8K2M" }

                    alertViewModel.sendPanicAlert(
                        emisorNombreDefault = "Botón Físico Arduino",
                        grupoId = targetGroupId,
                        onSuccess = {
                            // Se envió a Firestore correctamente
                        },
                        onError = { error ->
                            // Hubo un error (probablemente no hay internet)
                            // Guardamos la alerta en la cola local
                            val alertaLocal = "Botón Arduino|${System.currentTimeMillis()}|$targetGroupId"
                            pendientes.guardar(alertaLocal)
                        }
                    )
                }
            }
        }
    }

    // Función para intentar enviar lo que quedó pendiente
    fun sincronizarPendientes() {
        pendientes.sincronizar { linea ->
            val partes = linea.split("|")
            if (partes.size == 3) {
                val nombre = partes[0]
                val grupoId = partes[2]
                var exito = false

                // Nota: sendPanicAlert de Firebase es asíncrono, para hacerlo sincrónico
                // con esta función simple, usamos un truco rápido de Callback -> Boolean
                // (Si falla, se queda en la lista, si funciona, se borra)
                // Como es un ViewModel, lo ideal sería usar Corrutinas, pero mantengamos
                // la simplicidad de la guía:
                var yaTermino = false
                alertViewModel.sendPanicAlert(
                    emisorNombreDefault = nombre,
                    grupoId = grupoId,
                    onSuccess = { exito = true; yaTermino = true },
                    onError = { exito = false; yaTermino = true }
                )

                // Simulación de espera para el callback
                Thread.sleep(1000)
                return@sincronizar exito
            }
            false
        }
    }

    private fun esTramaValida(bytes: ByteArray): Boolean {
        if (bytes.size != 4) return false
        if ((bytes[0].toInt() and 0xFF) != 0xA5) return false

        val tipo = bytes[1].toInt() and 0xFF
        val valor = bytes[2].toInt() and 0xFF
        val firmaRecibida = bytes[3].toInt() and 0xFF

        val firmaCalculada = tipo xor valor

        return firmaRecibida == firmaCalculada
    }

    override fun onCleared() {
        super.onCleared()
        ble.cerrar()
    }
}