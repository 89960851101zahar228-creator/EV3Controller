package com.example.ev3controller.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import com.example.ev3controller.model.ConnectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.util.UUID

class Ev3BluetoothManager {
    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private const val DIRECT_CMD_NO_REPLY: Byte = 0x80.toByte()
    }

    private val adapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()
    private var socket: BluetoothSocket? = null
    private var output: OutputStream? = null
    private var msgCounter: Int = 1

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val commandQueue = Channel<ByteArray>(Channel.UNLIMITED)

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    val isBluetoothEnabled: Boolean get() = adapter?.isEnabled == true

    init {
        ioScope.launch {
            for (cmd in commandQueue) {
                val out = output ?: continue
                try {
                    val length = cmd.size + 5
                    val header = byteArrayOf(
                        (length and 0xFF).toByte(),
                        ((length shr 8) and 0xFF).toByte(),
                        (msgCounter and 0xFF).toByte(),
                        ((msgCounter shr 8) and 0xFF).toByte(),
                        DIRECT_CMD_NO_REPLY,
                        0x00,
                        0x00
                    )
                    msgCounter++
                    out.write(header + cmd)
                    out.flush()
                } catch (e: Exception) {
                    disconnect()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun getBondedDevices(): List<BluetoothDevice> =
        try { adapter?.bondedDevices?.toList() ?: emptyList() }
        catch (e: SecurityException) { emptyList() }

    @SuppressLint("MissingPermission")
    suspend fun connect(device: BluetoothDevice): Boolean = withContext(Dispatchers.IO) {
        try {
            _connectionState.value = ConnectionState.Connecting
            adapter?.cancelDiscovery()
            socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket?.connect()
            output = socket?.outputStream
            _connectionState.value = ConnectionState.Connected(device.name ?: device.address)
            sendCommand(byteArrayOf(0x94.toByte(), 0x01, 0x81.toByte(), 50, 0x82.toByte(), 0xE8.toByte(), 0x03, 0x82.toByte(), 0xC8.toByte(), 0x00))
            true
        } catch (e: Exception) {
            try {
                val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                socket = method.invoke(device, 1) as BluetoothSocket
                socket?.connect()
                output = socket?.outputStream
                _connectionState.value = ConnectionState.Connected(device.name ?: device.address)
                sendCommand(byteArrayOf(0x94.toByte(), 0x01, 0x81.toByte(), 50, 0x82.toByte(), 0xE8.toByte(), 0x03, 0x82.toByte(), 0xC8.toByte(), 0x00))
                true
            } catch (e2: Exception) {
                disconnect()
                false
            }
        }
    }

    fun disconnect() {
        runCatching { output?.close() }
        runCatching { socket?.close() }
        output = null
        socket = null
        _connectionState.value = ConnectionState.Disconnected
    }

    // Как в Hi EV3: LC2 (0x82) для точной передачи значений от -100 до +100 + opOutput_Power (0xA4) + opOutput_Start (0xA6)
    fun setMotorPower(ports: Int, power: Int) {
        val clamped = power.coerceIn(-100, 100)
        val lowByte = (clamped and 0xFF).toByte()
        val highByte = ((clamped shr 8) and 0xFF).toByte()
        val portByte = ports.toByte()

        sendCommand(byteArrayOf(
            0xA4.toByte(), 0x00, portByte, 0x82.toByte(), lowByte, highByte,
            0xA6.toByte(), 0x00, portByte
        ))
    }

    fun stopMotors(ports: Int, brake: Boolean = true) {
        val portByte = ports.toByte()
        val brakeByte: Byte = if (brake) 0x01 else 0x00
        sendCommand(byteArrayOf(0xA3.toByte(), 0x00, portByte, brakeByte))
    }

    private fun sendCommand(cmd: ByteArray) {
        if (output != null) {
            commandQueue.trySend(cmd)
        }
    }
}
