package com.example.ev3controller.model

data class MotorPort(val letter: Char, val bit: Int)
data class ButtonConfig(
    val motorPorts: List<Char> = listOf('B', 'C'),
    val reverseM1: Boolean = false,
    val reverseM2: Boolean = false
)

enum class ButtonType {
    FORWARD, BACKWARD, TURN_LEFT, TURN_RIGHT,
    M1_FWD, M1_BWD, M2_FWD, M2_BWD // Новые кнопки для клешни
}

val ButtonType.russianName: String
    get() = when (this) {
        ButtonType.FORWARD    -> "Вперёд (Езда)"
        ButtonType.BACKWARD   -> "Назад (Езда)"
        ButtonType.TURN_LEFT  -> "Поворот влево"
        ButtonType.TURN_RIGHT -> "Поворот вправо"
        ButtonType.M1_FWD     -> "Мотор 1: Вперёд/Вверх"
        ButtonType.M1_BWD     -> "Мотор 1: Назад/Вниз"
        ButtonType.M2_FWD     -> "Мотор 2: Вперёд/Сжать"
        ButtonType.M2_BWD     -> "Мотор 2: Назад/Разжать"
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
