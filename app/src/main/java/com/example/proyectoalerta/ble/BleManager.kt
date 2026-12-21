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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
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

        // ---- Reconexión automática (3.1.1.3) ----
        const val MAX_INTENTOS = 5
        const val BASE_DELAY_MS = 2000L           // 2000 ms × n → 2s, 4s, 6s, 8s, 10s
        const val TIMEOUT_CONEXION_MS = 15000L

        private const val PREFS_BLE = "ble_prefs"
        private const val KEY_LAST_ADDRESS = "last_ble_device"
    }

    private val prefs = context.getSharedPreferences(PREFS_BLE, Context.MODE_PRIVATE)

    private var bluetoothGatt: BluetoothGatt? = null
    private var scanner: BluetoothLeScanner? = null
    // FIX: guardamos el callback real para poder detener el escaneo correctamente
    private var scanCallback: ScanCallback? = null
    private var conectando: Boolean = false

    // ---- Estado de reconexión ----
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var reintentoJob: Job? = null
    @Volatile private var reintentandoActivo: Boolean = false
    @Volatile private var desconexionIntencionada: Boolean = false
    private var conexionDeferred: CompletableDeferred<Boolean>? = null
    @Volatile private var ultimaDireccion: String? = null

    private val _estado = MutableStateFlow<EstadoBle>(EstadoBle.Desconectado)
    val estado: StateFlow<EstadoBle> = _estado

    private val _alertaRecibida = MutableStateFlow(false)
    val alertaRecibida: StateFlow<Boolean> = _alertaRecibida

    private val _contadorAlertas = MutableStateFlow(0)
    val contadorAlertas: StateFlow<Int> = _contadorAlertas

    private val _dispositivos = MutableStateFlow<List<DispositivoBle>>(emptyList())
    val dispositivos: StateFlow<List<DispositivoBle>> = _dispositivos

    private val _dispositivoConectado = MutableStateFlow<String?>(null)
    val dispositivoConectado: StateFlow<String?> = _dispositivoConectado

    init {
        ultimaDireccion = prefs.getString(KEY_LAST_ADDRESS, null)
    }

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
        // Si ya estamos escaneando, no lanzamos un segundo escaneo
        if (_estado.value is EstadoBle.Escaneando) return

        // FIX: si había una reconexión automática en curso, la cancelamos para poder escanear
        cancelarReconexion()

        scanner = adapter.bluetoothLeScanner ?: return
        _estado.value = EstadoBle.Escaneando
        _dispositivos.value = emptyList()

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        val callback = object : ScanCallback() {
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
        }
        scanCallback = callback
        scanner?.startScan(null, settings, callback)
    }

    @SuppressLint("MissingPermission")
    fun detenerEscaneo() {
        // FIX: pasamos el MISMO callback que usamos en startScan
        try {
            val cb = scanCallback
            if (cb != null) {
                scanner?.stopScan(cb)
            }
        } catch (_: Exception) { }
        scanCallback = null
        scanner = null
        if (_estado.value is EstadoBle.Escaneando) {
            _estado.value = EstadoBle.Desconectado
        }
    }

    // ----- Conectar al dispositivo elegido por el usuario -----
    @SuppressLint("MissingPermission")
    fun conectarA(dispositivo: DispositivoBle) {
        cancelarReconexion()
        if (conectando) return
        conectando = true
        desconexionIntencionada = false
        detenerEscaneo()

        ultimaDireccion = dispositivo.direccion
        prefs.edit().putString(KEY_LAST_ADDRESS, dispositivo.direccion).apply()

        _estado.value = EstadoBle.Conectando
        _dispositivoConectado.value = dispositivo.nombre
        try { bluetoothGatt?.close() } catch (_: Exception) { }
        bluetoothGatt = dispositivo.device.connectGatt(context, false, gattCallback)
    }

    // ----- Reconexión automática (criterio 3.1.1.3) -----
    @SuppressLint("MissingPermission")
    private fun iniciarReconexionAutomatica() {
        if (reintentandoActivo) return
        val direccion = ultimaDireccion ?: return

        reintentandoActivo = true
        reintentoJob?.cancel()
        reintentoJob = scope.launch {
            val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
            if (adapter == null || !adapter.isEnabled) {
                _estado.value = EstadoBle.Fallo("Bluetooth apagado. Enciéndelo y pulsa Reintentar.")
                reintentandoActivo = false
                return@launch
            }
            val device = adapter.getRemoteDevice(direccion)

            for (intento in 1..MAX_INTENTOS) {
                val esperaMs = BASE_DELAY_MS * intento      // 2000×1, 2000×2, ...
                _estado.value = EstadoBle.Reintentando(intento, MAX_INTENTOS, esperaMs)
                delay(esperaMs)

                val exito = intentarConectarUnaVez(device)
                if (exito) {
                    reintentandoActivo = false
                    return@launch
                }
            }

            _estado.value = EstadoBle.Fallo(
                "No se pudo reconectar tras $MAX_INTENTOS intentos. " +
                        "Verifica que el Arduino esté encendido y cerca, y pulsa Reintentar."
            )
            _dispositivoConectado.value = null
            reintentandoActivo = false
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun intentarConectarUnaVez(device: BluetoothDevice): Boolean {
        try { bluetoothGatt?.close() } catch (_: Exception) { }
        bluetoothGatt = null

        val deferred = CompletableDeferred<Boolean>()
        conexionDeferred = deferred
        try {
            val gatt = device.connectGatt(context, false, gattCallback) ?: return false
            bluetoothGatt = gatt

            val result = withTimeoutOrNull(TIMEOUT_CONEXION_MS) { deferred.await() }
            if (result == null) {
                try {
                    bluetoothGatt?.disconnect()
                    bluetoothGatt?.close()
                } catch (_: Exception) { }
                bluetoothGatt = null
                return false
            }
            return result
        } catch (e: CancellationException) {
            try {
                bluetoothGatt?.disconnect()
                bluetoothGatt?.close()
            } catch (_: Exception) { }
            bluetoothGatt = null
            throw e
        } catch (_: Exception) {
            try {
                bluetoothGatt?.disconnect()
                bluetoothGatt?.close()
            } catch (_: Exception) { }
            bluetoothGatt = null
            return false
        } finally {
            if (conexionDeferred === deferred) conexionDeferred = null
        }
    }

    /** Botón manual "Reintentar conexión" (criterio 3.1.1.3) */
    fun reintentarConexion() {
        if (ultimaDireccion == null) return
        cancelarReconexion()
        desconexionIntencionada = false
        iniciarReconexionAutomatica()
    }

    /** True si hay un dispositivo guardado para reconectar sin escanear */
    fun tieneUltimoDispositivo(): Boolean = ultimaDireccion != null

    private fun cancelarReconexion() {
        reintentoJob?.cancel()
        reintentoJob = null
        reintentandoActivo = false
        conexionDeferred?.complete(false)
        conexionDeferred = null
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            conectando = false
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                if (bluetoothGatt === gatt) {
                    _estado.value = EstadoBle.Conectado
                    gatt.discoverServices()
                    // Confirmamos el intento de reconexión en curso (si lo hay)
                    conexionDeferred?.complete(true)
                    conexionDeferred = null
                }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                try { gatt.close() } catch (_: Exception) { }
                val eraActual = bluetoothGatt === gatt
                if (!eraActual) return

                bluetoothGatt = null
                conexionDeferred?.complete(false)
                conexionDeferred = null

                if (desconexionIntencionada) {
                    _estado.value = EstadoBle.Desconectado
                    _dispositivoConectado.value = null
                    desconexionIntencionada = false
                } else if (reintentandoActivo) {
                    // Estamos en pleno reintento: no tocamos estado ni lanzamos nada
                } else if (ultimaDireccion != null) {
                    _estado.value = EstadoBle.Desconectado
                    iniciarReconexionAutomatica()
                } else {
                    _estado.value = EstadoBle.Desconectado
                    _dispositivoConectado.value = null
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) return
            val servicio = gatt.getService(SERVICIO_UUID) ?: return
            val entrada = servicio.getCharacteristic(ENTRADA_UUID) ?: return

            if (!gatt.readCharacteristic(entrada)) { gatt.disconnect() }
        }

        @SuppressLint("MissingPermission")
        private fun suscribir(gatt: BluetoothGatt, entrada: BluetoothGattCharacteristic) {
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

        @SuppressLint("MissingPermission")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            if (characteristic.uuid != ENTRADA_UUID) return
            if (status == BluetoothGatt.GATT_SUCCESS) suscribir(gatt, characteristic)
            else gatt.disconnect()
        }

        @SuppressLint("MissingPermission")
        @Deprecated("API < 33")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (characteristic.uuid != ENTRADA_UUID) return
            if (status == BluetoothGatt.GATT_SUCCESS) suscribir(gatt, characteristic)
            else gatt.disconnect()
        }

        @SuppressLint("MissingPermission")
        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (descriptor.uuid != CCCD_UUID) return
            if (status == BluetoothGatt.GATT_SUCCESS) {
                _estado.value = EstadoBle.Conectado
            } else {
                gatt.disconnect()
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
        if (datos.size != 4) return
        if (datos[0] != CABECERA) return
        val tipo = datos[1]
        val valor = datos[2]
        val checksum = datos[3]
        if ((tipo.toInt() xor valor.toInt()).toByte() != checksum) return

        if (tipo == TIPO_BOTON) {
            if (valor == 0x01.toByte()) {
                _alertaRecibida.value = true
                _contadorAlertas.value = _contadorAlertas.value + 1
            } else if (valor == 0x00.toByte()) {
                _alertaRecibida.value = false
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun enviarComando(valor: Byte): Boolean {
        if (_estado.value !is EstadoBle.Conectado) return false
        if (valor != 0x00.toByte() && valor != 0x03.toByte()) return false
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
            gatt.writeCharacteristic(
                cmd, trama, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            ) == BluetoothGatt.GATT_SUCCESS
        } else {
            @Suppress("DEPRECATION") cmd.value = trama
            @Suppress("DEPRECATION") cmd.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            @Suppress("DEPRECATION") gatt.writeCharacteristic(cmd)
        }
    }

    fun apagarAlarma(): Boolean = enviarComando(0x00)
    fun confirmarRecepcion(): Boolean = enviarComando(0x03)

    @SuppressLint("MissingPermission")
    fun desconectar() {
        cancelarReconexion()
        desconexionIntencionada = true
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
    // ---- Nuevos estados (3.1.1.3 / 3.1.4.13) ----
    data class Reintentando(val intento: Int, val max: Int, val esperaMs: Long) : EstadoBle()
    data class Fallo(val mensaje: String) : EstadoBle()
}