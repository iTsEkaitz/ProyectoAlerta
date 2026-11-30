package com.example.proyectoalerta.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

data class DispositivoBle(
    val nombre: String,
    val direccion: String,
    val rssi: Int,
    val device: BluetoothDevice
)

class BleManager(private val context: Context) {

    companion object {
        val SERVICIO_UUID: UUID = UUID.fromString("19b10000-e8f2-537e-4f6c-d104768a1214")
        val CMD_UUID: UUID      = UUID.fromString("19b10001-e8f2-537e-4f6c-d104768a1214")
        val ENTRADA_UUID: UUID  = UUID.fromString("19b10002-e8f2-537e-4f6c-d104768a1214")
        val CCCD_UUID: UUID     = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        const val NOMBRE_DISPOSITIVO = "PanicoBLE"

        const val CABECERA: Byte = 0xA5.toByte()
        const val TIPO_BOTON: Byte = 0x01
        const val TIPO_COMANDO_APP: Byte = 0x02
    }

    private var bluetoothGatt: BluetoothGatt? = null
    private var scanner: BluetoothLeScanner? = null
    private var conectando: Boolean = false

    private val _estado = MutableStateFlow<EstadoBle>(EstadoBle.Desconectado)
    val estado: StateFlow<EstadoBle> = _estado

    // Mantenemos alertaRecibida para compatibilidad con código existente
    private val _alertaRecibida = MutableStateFlow(false)
    val alertaRecibida: StateFlow<Boolean> = _alertaRecibida

    // NUEVO: contador de alertas. Cada nueva pulsación incrementa el valor.
    // AppNavigation observa este contador y guarda en Firestore cada vez que cambia.
    private val _contadorAlertas = MutableStateFlow(0)
    val contadorAlertas: StateFlow<Int> = _contadorAlertas

    private val _dispositivos = MutableStateFlow<List<DispositivoBle>>(emptyList())
    val dispositivos: StateFlow<List<DispositivoBle>> = _dispositivos

    private val _dispositivoConectado = MutableStateFlow<String?>(null)
    val dispositivoConectado: StateFlow<String?> = _dispositivoConectado

    // ----- Comprobar si el Bluetooth del teléfono está encendido -----
    @SuppressLint("MissingPermission")
    fun bluetoothEncendido(): Boolean {
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
        return adapter?.isEnabled == true
    }

    // ----- Escaneo: solo llena la lista, NO conecta automáticamente -----
    @SuppressLint("MissingPermission")
    fun iniciarEscaneo() {
        if (!tienePermisos()) {
            _estado.value = EstadoBle.SinPermisos
            return
        }
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
        if (adapter == null || !adapter.isEnabled) {
            _estado.value = EstadoBle.BluetoothApagado
            return
        }
        if (_estado.value is EstadoBle.Conectado) return

        scanner = adapter.bluetoothLeScanner ?: return
        _estado.value = EstadoBle.Escaneando
        _dispositivos.value = emptyList()

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        scanner?.startScan(null, settings, object : ScanCallback() {
            @SuppressLint("MissingPermission")
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val nombre = result.device.name
                    ?: result.scanRecord?.deviceName
                    ?: "(sin nombre)"

                val tieneNuestroServicio = result.scanRecord?.serviceUuids?.contains(
                    android.os.ParcelUuid(SERVICIO_UUID)
                ) == true

                if (nombre != "(sin nombre)" || tieneNuestroServicio) {
                    val nuevo = DispositivoBle(
                        nombre = nombre,
                        direccion = result.device.address,
                        rssi = result.rssi,
                        device = result.device
                    )
                    val actuales = _dispositivos.value.toMutableList()
                    val idx = actuales.indexOfFirst { it.direccion == nuevo.direccion }
                    if (idx >= 0) actuales[idx] = nuevo else actuales.add(nuevo)
                    _dispositivos.value = actuales.sortedByDescending { it.rssi }
                }
            }
        })
    }

    @SuppressLint("MissingPermission")
    fun detenerEscaneo() {
        try {
            scanner?.stopScan(object : ScanCallback() {})
        } catch (_: Exception) { }
        scanner = null
        if (_estado.value is EstadoBle.Escaneando) {
            _estado.value = EstadoBle.Desconectado
        }
    }

    // ----- Conectar al dispositivo elegido por el usuario -----
    @SuppressLint("MissingPermission")
    fun conectarA(dispositivo: DispositivoBle) {
        if (conectando) return
        conectando = true
        detenerEscaneo()
        _estado.value = EstadoBle.Conectando
        _dispositivoConectado.value = dispositivo.nombre
        bluetoothGatt = dispositivo.device.connectGatt(context, false, gattCallback)
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            conectando = false
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                _estado.value = EstadoBle.Conectado
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                _estado.value = EstadoBle.Desconectado
                _dispositivoConectado.value = null
                gatt.close()
                bluetoothGatt = null
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) return
            val servicio = gatt.getService(SERVICIO_UUID) ?: return
            val entrada = servicio.getCharacteristic(ENTRADA_UUID) ?: return

            gatt.setCharacteristicNotification(entrada, true)
            val descriptor = entrada.getDescriptor(CCCD_UUID) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
            } else {
                @Suppress("DEPRECATION")
                descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                @Suppress("DEPRECATION")
                gatt.writeDescriptor(descriptor)
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            procesarTrama(value)
        }

        @Deprecated("API < 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            @Suppress("DEPRECATION")
            procesarTrama(characteristic.value ?: return)
        }
    }

    private fun procesarTrama(datos: ByteArray) {
        if (datos.size < 4) return
        if (datos[0] != CABECERA) return
        val tipo = datos[1]
        val valor = datos[2]
        val checksum = datos[3]
        if ((tipo.toInt() xor valor.toInt()).toByte() != checksum) return

        if (tipo == TIPO_BOTON) {
            if (valor == 0x01.toByte()) {
                // Nueva alerta: incrementamos contador e informamos
                _alertaRecibida.value = true
                _contadorAlertas.value = _contadorAlertas.value + 1
            } else if (valor == 0x00.toByte()) {
                _alertaRecibida.value = false
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun enviarComando(valor: Byte): Boolean {
        val gatt = bluetoothGatt ?: return false
        val servicio = gatt.getService(SERVICIO_UUID) ?: return false
        val cmd = servicio.getCharacteristic(CMD_UUID) ?: return false

        val trama = byteArrayOf(
            CABECERA,
            TIPO_COMANDO_APP,
            valor,
            (TIPO_COMANDO_APP.toInt() xor valor.toInt()).toByte()
        )

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(cmd, trama, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) == BluetoothGatt.GATT_SUCCESS
        } else {
            @Suppress("DEPRECATION")
            cmd.value = trama
            @Suppress("DEPRECATION")
            cmd.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(cmd)
        }
    }

    fun apagarAlarma(): Boolean = enviarComando(0x00)
    fun confirmarRecepcion(): Boolean = enviarComando(0x03)

    @SuppressLint("MissingPermission")
    fun desconectar() {
        try {
            bluetoothGatt?.disconnect()
            bluetoothGatt?.close()
        } catch (_: Exception) { }
        bluetoothGatt = null
        _estado.value = EstadoBle.Desconectado
        _dispositivoConectado.value = null
    }

    fun tienePermisos(): Boolean {
        val permisos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        return permisos.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }
}

sealed class EstadoBle {
    object Desconectado : EstadoBle()
    object Escaneando : EstadoBle()
    object Conectando : EstadoBle()
    object Conectado : EstadoBle()
    object SinPermisos : EstadoBle()
    object BluetoothApagado : EstadoBle()
}