package com.example.ev3controller.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.util.Log
import com.example.ev3controller.model.ConnectionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.util.UUID

class Ev3BluetoothManager {
    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private const val TAG = "Ev3BT"
        private const val DIRECT_CMD_NO_REPLY: Byte = 0x80.toByte()
        private const val opOutput_Stop  = 0xA3.toByte()
        private const val opOutput_Power = 0xA4.toByte()
        private const val opOutput_Start = 0xA6.toByte()
    }

    private val adapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()
    private var socket: BluetoothSocket? = null
    private var output: OutputStream? = null
    private var msgCounter: Short = 0

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    val isBluetoothEnabled: Boolean get() = adapter?.isEnabled == true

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
            true
        } catch (e: Exception) {
            Log.e(TAG, "Connect failed", e)
            disconnect()
            false
        }
    }

    fun disconnect() {
        runCatching { output?.close() }
        runCatching { socket?.close() }
        output = null
        socket = null
        _connectionState.value = ConnectionState.Disconnected
    }

    fun setMotorPower(ports: Int, power: Int) {
        if (output == null) return
        val p = power.coerceIn(-100, 100).toByte()
        sendCommand(byteArrayOf(opOutput_Power, 0x00, ports.toByte(), p))
        sendCommand(byteArrayOf(opOutput_Start, 0x00, ports.toByte()))
    }

    fun stopMotors(ports: Int) {
        if (output == null) return
        sendCommand(byteArrayOf(opOutput_Stop, 0x00, ports.toByte(), 0x00))
    }

    private fun sendCommand(cmd: ByteArray) {
        val out = output ?: return
        try {
            val length = cmd.size + 3
            val buffer = ByteArray(2 + length)
            buffer[0] = (length and 0xFF).toByte()
            buffer[1] = ((length shr 8) and 0xFF).toByte()
            buffer[2] = (msgCounter.toInt() and 0xFF).toByte()
            buffer[3] = ((msgCounter.toInt() shr 8) and 0xFF).toByte()
            buffer[4] = DIRECT_CMD_NO_REPLY
            System.arraycopy(cmd, 0, buffer, 5, cmd.size)
            msgCounter++
            out.write(buffer)
            out.flush()
        } catch (e: Exception) {
            Log.e(TAG, "Send failed", e)
            disconnect()
        }
    }
}
