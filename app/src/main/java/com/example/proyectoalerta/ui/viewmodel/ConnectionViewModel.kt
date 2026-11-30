package com.example.proyectoalerta.ui.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import androidx.lifecycle.ViewModel
import com.example.proyectoalerta.data.BleIoT
import com.example.proyectoalerta.data.Pendientes
import com.example.proyectoalerta.ui.screens.GroupSession
import android.util.Log

@SuppressLint("StaticFieldLeak") // Evita el warning de "leaks a context object"
class ConnectionViewModel(
    val context: Context,
    private val alertViewModel: AlertViewModel = AlertViewModel()
) : ViewModel() {

    val ble = BleIoT(context.applicationContext)
    private val pendientes = Pendientes(context.applicationContext)

    init {
        ble.alRecibir = { bytes ->
            if (esTramaValida(bytes)) {
                val tipo = bytes[1].toInt() and 0xFF
                val valor = bytes[2].toInt() and 0xFF

                if (tipo == 0x01 && valor == 0x01) {
                    val targetGroupId = GroupSession.selectedGroupId.ifEmpty { "RIV-8K2M" }

                    alertViewModel.sendPanicAlert(
                        emisorNombreDefault = "Botón Físico Arduino",
                        grupoId = targetGroupId,
                        onSuccess = {
                            // Se envió bien
                        },
                        onError = { _ -> // Usamos "_" para quitar el warning de "parameter error is never used"
                            // Si falla, lo guardamos localmente
                            val alertaLocal = "Botón Arduino|${System.currentTimeMillis()}|$targetGroupId"
                            pendientes.guardar(alertaLocal)
                        }
                    )
                }
            }
        }
    }

    fun sincronizarPendientes() {
        pendientes.sincronizar { linea ->
            Log.d("Sync", "Sincronizando: $linea") // Para el Checkpoint 2 de la guía
            val partes = linea.split("|")
            if (partes.size == 3) {
                val nombre = partes[0]
                val grupoId = partes[2]

                alertViewModel.sendPanicAlert(
                    emisorNombreDefault = nombre,
                    grupoId = grupoId,
                    onSuccess = { },
                    onError = { }
                )
                return@sincronizar true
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

    fun enviarComandoArduino(comando: Int) {
        if (ble.estado == com.example.proyectoalerta.data.EstadoBle.LISTO) {
            val tipo = 0x02
            val firma = tipo xor comando
            val trama = byteArrayOf(0xA5.toByte(), tipo.toByte(), comando.toByte(), firma.toByte())
            ble.enviarBytes(trama)
        }
    }
}