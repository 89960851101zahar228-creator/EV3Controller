package com.example.ev3controller.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ev3controller.bluetooth.Ev3BluetoothManager
import com.example.ev3controller.data.SettingsRepository
import com.example.ev3controller.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class UiState(
    val speed: Int = 75,
    val configs: Map<ButtonType, ButtonConfig> = emptyMap(),
    val bluetoothEnabled: Boolean = false
)

class MainViewModel : ViewModel() {
    val bluetooth = Ev3BluetoothManager()
    private lateinit var repo: SettingsRepository
    private var initialized = false

    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()
    val connectionState: StateFlow<ConnectionState> = bluetooth.connectionState

    fun setup(context: Context) {
        if (initialized) return
        initialized = true
        repo = SettingsRepository(context)
        val configs = ButtonType.values().associateWith { repo.loadButtonConfig(it) }
        _ui.value = UiState(repo.loadSpeed(), configs, bluetooth.isBluetoothEnabled)
    }

    fun refreshBluetoothState() { _ui.value = _ui.value.copy(bluetoothEnabled = bluetooth.isBluetoothEnabled) }
    fun setSpeed(speed: Int) { _ui.value = _ui.value.copy(speed = speed.coerceIn(0, 100)); repo.saveSpeed(_ui.value.speed) }

    fun updateConfig(type: ButtonType, cfg: ButtonConfig) {
        val newConfigs = _ui.value.configs.toMutableMap()
        newConfigs[type] = cfg
        _ui.value = _ui.value.copy(configs = newConfigs)
        repo.saveButtonConfig(type, cfg)
    }

    fun connectTo(device: android.bluetooth.BluetoothDevice) {
        viewModelScope.launch { bluetooth.connect(device) }
    }

    fun disconnect() = bluetooth.disconnect()

    fun pressButton(type: ButtonType) {
        val cfg = _ui.value.configs[type] ?: return
        if (cfg.motorPorts.isEmpty()) return
        val speed = _ui.value.speed
        
        val rev1 = if (cfg.reverseM1) -1 else 1
        val rev2 = if (cfg.reverseM2) -1 else 1
        
        // Для кнопок клешни (M1, M2) мы всегда используем первый (единственный) выбранный порт
        val m1 = Ev3Ports.maskFor(listOf(cfg.motorPorts[0]))
        
        // Для езды берем два порта, если они есть
        val m2 = Ev3Ports.maskFor(listOf(if (cfg.motorPorts.size > 1) cfg.motorPorts[1] else cfg.motorPorts[0]))

        when (type) {
            // Езда (два мотора)
            ButtonType.FORWARD -> {
                bluetooth.setMotorPower(m1, rev1 * speed); bluetooth.setMotorPower(m2, rev2 * speed)
            }
            ButtonType.BACKWARD -> {
                bluetooth.setMotorPower(m1, rev1 * -speed); bluetooth.setMotorPower(m2, rev2 * -speed)
            }
            ButtonType.TURN_LEFT -> {
                bluetooth.setMotorPower(m1, rev1 * speed); bluetooth.setMotorPower(m2, rev2 * -speed)
            }
            ButtonType.TURN_RIGHT -> {
                bluetooth.setMotorPower(m1, rev1 * -speed); bluetooth.setMotorPower(m2, rev2 * speed)
            }
            
            // Клешня (используем m1 и rev1, так как в настройках выбирается только один порт)
            ButtonType.M1_FWD -> bluetooth.setMotorPower(m1, rev1 * speed)
            ButtonType.M1_BWD -> bluetooth.setMotorPower(m1, rev1 * -speed)
            ButtonType.M2_FWD -> bluetooth.setMotorPower(m1, rev1 * speed)
            ButtonType.M2_BWD -> bluetooth.setMotorPower(m1, rev1 * -speed)
        }
    }
    fun releaseAll() = bluetooth.stopMotors(0x0F)
    fun stopAll()    = bluetooth.stopMotors(0x0F)
}
