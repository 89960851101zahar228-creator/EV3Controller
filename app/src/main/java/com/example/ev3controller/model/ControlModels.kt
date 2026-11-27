package com.example.ev3controller.model

data class MotorPort(val letter: Char, val bit: Int)
data class ButtonConfig(val motorPorts: List<Char> = listOf('A', 'B'), val reverse: Boolean = false)

enum class ButtonType {
    FORWARD, BACKWARD, TURN_LEFT, TURN_RIGHT, EXTRA1, EXTRA2
}

val ButtonType.russianName: String
    get() = when (this) {
        ButtonType.FORWARD    -> "Вперёд"
        ButtonType.BACKWARD   -> "Назад"
        ButtonType.TURN_LEFT  -> "Поворот влево"
        ButtonType.TURN_RIGHT -> "Поворот вправо"
        ButtonType.EXTRA1     -> "Доп. кнопка 1 (2 мотора вперёд)"
        ButtonType.EXTRA2     -> "Доп. кнопка 2 (2 мотора назад)"
    }

sealed class ConnectionState {
    object Disconnected : ConnectionState()
    object Connecting : ConnectionState()
    data class Connected(val deviceName: String) : ConnectionState()
}

object Ev3Ports {
    val ALL = listOf(MotorPort('A', 0x01), MotorPort('B', 0x02), MotorPort('C', 0x04), MotorPort('D', 0x08))
    fun maskFor(letters: Collection<Char>): Int = ALL.filter { it.letter in letters }.fold(0) { acc, p -> acc or p.bit }
}
