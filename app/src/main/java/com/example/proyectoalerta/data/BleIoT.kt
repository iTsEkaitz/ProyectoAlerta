package com.example.proyectoalerta.data

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.UUID

enum class EstadoBle { INACTIVO, ESCANEANDO, CONECTANDO, LISTO, DESCONECTADO, ERROR }

@SuppressLint("MissingPermission")
class BleIoT(private val context: Context) {

    companion object {
        val SERVICIO: UUID = UUID.fromString("19b10000-e8f2-537e-4f6c-d104768a1214")
        val COMANDO: UUID = UUID.fromString("19b10001-e8f2-537e-4f6c-d104768a1214")
        val ENTRADA: UUID = UUID.fromString("19b10002-e8f2-537e-4f6c-d104768a1214")
        val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }

    var estado by mutableStateOf(EstadoBle.INACTIVO); private set
    var mensaje by mutableStateOf("Sin conexión"); private set
    val encontrados = mutableStateListOf<ScanResult>()
    var alRecibir: ((ByteArray) -> Unit)? = null

    private val adapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    private val handler = Handler(Looper.getMainLooper())
    private var gatt: BluetoothGatt? = null
    private var caracteristica: BluetoothGattCharacteristic? = null

    // --- CAMPOS PARA RECONEXIÓN AUTOMÁTICA (Checkpoint 1) ---
    private var ultimoDispositivo: BluetoothDevice? = null
    private var desconexionManual = false
    private var intentos = 0
    private val maxIntentos = 5

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            if (encontrados.none { it.device.address == result.device.address }) {
                encontrados.add(result)
            }
        }
        override fun onScanFailed(errorCode: Int) {
            estado = EstadoBle.ERROR
            mensaje = "Falló el escaneo (código $errorCode)"
        }
    }

    fun escanear() {
        if (adapter == null || !adapter.isEnabled) {
            estado = EstadoBle.ERROR
            mensaje = "Active el Bluetooth del celular"
            return
        }
        encontrados.clear()

        // --- SOLUCIÓN AL ERROR DE NULL ---
        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            estado = EstadoBle.ERROR
            mensaje = "El escáner Bluetooth no está disponible"
            return
        }

        val filtro = ScanFilter.Builder().setServiceUuid(ParcelUuid(SERVICIO)).build()
        val ajustes = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()

        scanner.startScan(listOf(filtro), ajustes, scanCallback)
        estado = EstadoBle.ESCANEANDO
        mensaje = "Buscando dispositivos…"
        handler.postDelayed({ detenerEscaneo() }, 10_000)
    }

    fun detenerEscaneo() {
        if (estado == EstadoBle.ESCANEANDO) {
            adapter?.bluetoothLeScanner?.stopScan(scanCallback)
            estado = EstadoBle.INACTIVO
            mensaje = if (encontrados.isEmpty()) "No se encontró ningún dispositivo"
            else "Elija su dispositivo"
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    mensaje = "Conectado. Descubriendo servicios…"
                    g.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    caracteristica = null
                    estado = EstadoBle.DESCONECTADO

                    // Lógica de reconexión del Checkpoint 1
                    val d = ultimoDispositivo
                    if (!desconexionManual && d != null && intentos < maxIntentos) {
                        intentos++
                        mensaje = "Conexión perdida. Reintento $intentos de $maxIntentos..."
                        handler.postDelayed({ if (!desconexionManual) abrirGatt(d) }, 2000L * intentos)
                    } else if (intentos >= maxIntentos) {
                        mensaje = "Conexión perdida. Se agotaron los intentos."
                    } else {
                        mensaje = "Desconectado"
                    }
                    g.close()
                }
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            val servicio = g.getService(SERVICIO)
            val c = servicio?.getCharacteristic(COMANDO)
            if (status == BluetoothGatt.GATT_SUCCESS && servicio != null && c != null) {
                caracteristica = c
                val entrada = servicio.getCharacteristic(ENTRADA)
                if (entrada != null) {
                    suscribir(g, entrada)
                } else {
                    estado = EstadoBle.LISTO
                    mensaje = "Listo para enviar comandos"
                }
            } else {
                estado = EstadoBle.ERROR
                mensaje = "No se encontró la característica"
            }
        }

        override fun onDescriptorWrite(g: BluetoothGatt, d: BluetoothGattDescriptor, status: Int) {
            if (d.uuid == CCCD) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    estado = EstadoBle.LISTO
                    mensaje = "Listo: enviando y escuchando"
                    intentos = 0 // Reiniciamos intentos al conectar exitosamente
                } else {
                    estado = EstadoBle.ERROR
                    mensaje = "No se pudo activar la escucha (código $status)"
                }
            }
        }

        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray) {
            entregar(c, value)
        }

        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                entregar(c, c.value ?: ByteArray(0))
            }
        }
    }

    private fun entregar(c: BluetoothGattCharacteristic, value: ByteArray) {
        if (c.uuid == ENTRADA) {
            val copia = value.copyOf()
            handler.post { alRecibir?.invoke(copia) }
        }
    }

    private fun suscribir(g: BluetoothGatt, entrada: BluetoothGattCharacteristic) {
        g.setCharacteristicNotification(entrada, true)
        val cccd = entrada.getDescriptor(CCCD)
        if (cccd == null) {
            estado = EstadoBle.ERROR
            mensaje = "La característica no admite notificaciones"
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            g.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
        } else {
            @Suppress("DEPRECATION")
            run {
                cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                g.writeDescriptor(cccd)
            }
        }
    }

    fun conectar(dispositivo: BluetoothDevice) {
        detenerEscaneo()
        ultimoDispositivo = dispositivo
        desconexionManual = false
        intentos = 0
        mensaje = "Conectando..."
        abrirGatt(dispositivo)
    }

    private fun abrirGatt(d: BluetoothDevice) {
        estado = EstadoBle.CONECTANDO
        gatt = d.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
    }

    fun desconectar() {
        desconexionManual = true
        gatt?.disconnect()
    }

    fun cerrar() {
        desconexionManual = true
        alRecibir = null
        handler.removeCallbacksAndMessages(null)
        adapter?.bluetoothLeScanner?.stopScan(scanCallback)
        gatt?.close()
        gatt = null
    }

    fun enviarBytes(datos: ByteArray) {
        val g = gatt ?: return
        val c = caracteristica ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            g.writeCharacteristic(c, datos, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
        } else {
            @Suppress("DEPRECATION")
            run {
                c.value = datos
                c.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                g.writeCharacteristic(c)
            }
        }
    }
}
