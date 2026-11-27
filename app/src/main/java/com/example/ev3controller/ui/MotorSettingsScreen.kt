package com.example.ev3controller.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
                Text("Для каждой кнопки выбери ДВА мотора (A/B/C/D). Включи «Реверс», если направление неверное.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                ButtonType.values().forEach { type ->
                    val cfg = ui.configs[type] ?: ButtonConfig()
                    ButtonSettingsBlock(type = type, cfg = cfg, onChange = { viewModel.updateConfig(type, it) })
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(16.dp))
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
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PortDropdown("Мотор 1", cfg.motorPorts.getOrNull(0), ports, { letter ->
            val list = cfg.motorPorts.toMutableList().also { while(it.size<2) it.add('A') }
            list[0] = letter; onChange(cfg.copy(motorPorts = list))
        }, Modifier.weight(1f))
        PortDropdown("Мотор 2", cfg.motorPorts.getOrNull(1), ports, { letter ->
            val list = cfg.motorPorts.toMutableList().also { while(it.size<2) it.add('A') }
            list[1] = letter; onChange(cfg.copy(motorPorts = list))
        }, Modifier.weight(1f))
    }
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = cfg.reverse, onCheckedChange = { onChange(cfg.copy(reverse = it)) })
        Text("Реверс (инвертировать вращение)")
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
