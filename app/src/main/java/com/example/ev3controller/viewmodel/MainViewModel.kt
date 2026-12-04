package com.example.ev3controller.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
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

    private val activeButtons = mutableSetOf<ButtonType>()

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
        repo.saveButtonConfig(type, cfg)
        _ui.value = _ui.value.copy(configs = _ui.value.configs + (type to cfg))
    }

    fun connectTo(device: android.bluetooth.BluetoothDevice) {
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            bluetooth.connect(device)
        }
    }

    fun disconnect() = bluetooth.disconnect()

    private fun portsFor(type: ButtonType): Pair<Int, Int> {
        val cfg = _ui.value.configs[type] ?: ButtonConfig()
        val m1 = Ev3Ports.maskFor(listOf(cfg.motorPorts.getOrElse(0) { 'B' }))
        val m2 = Ev3Ports.maskFor(listOf(cfg.motorPorts.getOrElse(1) { 'C' }))
        return Pair(m1, m2)
    }

    private fun applyButtonPower(type: ButtonType) {
        val speed = _ui.value.speed
        val cfg = _ui.value.configs[type] ?: ButtonConfig()
        val isRev = runCatching {
            val f = cfg.javaClass.getDeclaredField("reverse").apply { isAccessible = true }
            f.getBoolean(cfg)
        }.getOrElse {
            runCatching {
                val f1 = cfg.javaClass.getDeclaredField("reverseM1").apply { isAccessible = true }
                f1.getBoolean(cfg)
            }.getOrDefault(false)
        }
        val rev = if (isRev) -1 else 1
        val (m1, m2) = portsFor(type)

        when (type) {
            ButtonType.FORWARD -> bluetooth.setMotorPower(m1 or m2, rev * speed)
            ButtonType.BACKWARD -> bluetooth.setMotorPower(m1 or m2, rev * -speed)
            ButtonType.TURN_LEFT -> {
                bluetooth.setMotorPower(m1, rev * speed)
                bluetooth.setMotorPower(m2, rev * -speed)
            }
            ButtonType.TURN_RIGHT -> {
                bluetooth.setMotorPower(m1, rev * -speed)
                bluetooth.setMotorPower(m2, rev * speed)
            }
            ButtonType.M1_FWD -> bluetooth.setMotorPower(m1, rev * speed)
            ButtonType.M1_BWD -> bluetooth.setMotorPower(m1, rev * -speed)
            ButtonType.M2_FWD -> bluetooth.setMotorPower(m2, rev * speed)
            ButtonType.M2_BWD -> bluetooth.setMotorPower(m2, rev * -speed)
        }
    }

    fun pressButton(type: ButtonType) {
        activeButtons.add(type)
        applyButtonPower(type)
    }

    fun releaseButton(type: ButtonType) {
        activeButtons.remove(type)
        val (m1, m2) = portsFor(type)

        // Если осталась зажата другая кнопка (например, ехали вперёд + поворот, и отпустили поворот) — восстанавливаем её работу!
        val remainingDrive = activeButtons.lastOrNull {
            it == ButtonType.FORWARD || it == ButtonType.BACKWARD ||
            it == ButtonType.TURN_LEFT || it == ButtonType.TURN_RIGHT
        }

        when (type) {
            ButtonType.FORWARD, ButtonType.BACKWARD,
            ButtonType.TURN_LEFT, ButtonType.TURN_RIGHT -> {
                if (remainingDrive != null) {
                    applyButtonPower(remainingDrive)
                } else {
                    bluetooth.stopMotors(m1 or m2, brake = true)
                }
            }
            ButtonType.M1_FWD, ButtonType.M1_BWD -> {
                val stillM1 = activeButtons.lastOrNull { it == ButtonType.M1_FWD || it == ButtonType.M1_BWD }
                if (stillM1 != null) applyButtonPower(stillM1) else bluetooth.stopMotors(m1, brake = true)
            }
            ButtonType.M2_FWD, ButtonType.M2_BWD -> {
                val stillM2 = activeButtons.lastOrNull { it == ButtonType.M2_FWD || it == ButtonType.M2_BWD }
                if (stillM2 != null) applyButtonPower(stillM2) else bluetooth.stopMotors(m2, brake = true)
            }
        }
    }

    fun runDirectMotor(portLetter: Char, power: Int) {
        val mask = Ev3Ports.maskFor(listOf(portLetter))
        bluetooth.setMotorPower(mask, power)
    }

    fun stopDirectMotor(portLetter: Char) {
        val mask = Ev3Ports.maskFor(listOf(portLetter))
        bluetooth.stopMotors(mask, brake = true)
    }

    fun releaseAll() {
        activeButtons.clear()
        bluetooth.stopMotors(0x0F, brake = true)
    }

    fun stopAll() = releaseAll()
}
