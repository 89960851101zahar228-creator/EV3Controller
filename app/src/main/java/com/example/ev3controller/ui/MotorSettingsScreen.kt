package com.example.ev3controller.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ev3controller.model.ButtonConfig
import com.example.ev3controller.model.ButtonType
import com.example.ev3controller.model.russianName
import com.example.ev3controller.viewmodel.MainViewModel

@Composable
fun MotorSettingsScreen(viewModel: MainViewModel, onDismiss: () -> Unit) {
    val ui by viewModel.ui.collectAsState()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Выбор моторов") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Для каждой кнопки выбери моторы (A/B/C/D). Если направление неверное — включи «Реверс».",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(12.dp))
                ButtonType.values().forEach { type ->
                    val cfg = ui.configs[type] ?: ButtonConfig()
                    ButtonSettingsBlock(type = type, cfg = cfg, onChange = { viewModel.updateConfig(type, it) })
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(14.dp))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Готово") } }
    )
}

@Composable
fun ButtonSettingsBlock(type: ButtonType, cfg: ButtonConfig, onChange: (ButtonConfig) -> Unit) {
    val ports = listOf('A', 'B', 'C', 'D')
    Text(type.russianName, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(6.dp))
    val isSingleMotor = type.name.startsWith("M1") || type.name.startsWith("M2")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PortDropdown(
            label = if (isSingleMotor) "Мотор" else "Мотор 1",
            current = cfg.motorPorts.getOrNull(0),
            ports = ports,
            onSelect = { letter ->
                val list = cfg.motorPorts.toMutableList().also { while (it.size < 2) it.add('B') }
                list[0] = letter
                onChange(cfg.copy(motorPorts = list))
            },
            modifier = Modifier.weight(1f)
        )
        if (!isSingleMotor) {
            PortDropdown(
                label = "Мотор 2",
                current = cfg.motorPorts.getOrNull(1),
                ports = ports,
                onSelect = { letter ->
                    val list = cfg.motorPorts.toMutableList().also { while (it.size < 2) it.add('C') }
                    list[1] = letter
                    onChange(cfg.copy(motorPorts = list))
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = cfg.reverseM1,
            onCheckedChange = { checked ->
                onChange(cfg.copy(reverseM1 = checked, reverseM2 = checked))
            }
        )
        Text("Реверс (инвертировать вращение)", fontSize = 14.sp)
    }
}

@Composable
fun PortDropdown(label: String, current: Char?, ports: List<Char>, onSelect: (Char) -> Unit, modifier: Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(current?.toString() ?: "—") }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ports.forEach { p -> DropdownMenuItem(text = { Text("Мотор $p") }, onClick = { onSelect(p); expanded = false }) }
        }
    }
}
