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
        title = { Text("Настройки моторов") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Для кнопок езды выбери 2 мотора. Для кнопок клешни — по 1 мотору.", style = MaterialTheme.typography.bodySmall)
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
    
    // Для кнопок клешни (M1 и M2) показываем только один выбор мотора, для остальных - два
    val isSingleMotor = type.name.startsWith("M1") || type.name.startsWith("M2")
    
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PortDropdown(if(isSingleMotor) "Мотор" else "Мотор 1", cfg.motorPorts.getOrNull(0), ports, { letter ->
            val list = cfg.motorPorts.toMutableList().also { while(it.size<2) it.add('B') }
            list[0] = letter; onChange(cfg.copy(motorPorts = list))
        }, Modifier.weight(1f))
        
        if (!isSingleMotor) {
            PortDropdown("Мотор 2", cfg.motorPorts.getOrNull(1), ports, { letter ->
                val list = cfg.motorPorts.toMutableList().also { while(it.size<2) it.add('C') }
                list[1] = letter; onChange(cfg.copy(motorPorts = list))
            }, Modifier.weight(1f))
        }
    }
    
    Spacer(Modifier.height(6.dp))
    
    if (!isSingleMotor) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = cfg.reverseM1, onCheckedChange = { onChange(cfg.copy(reverseM1 = it)) })
            Text("Реверс (Мотор 1)", fontSize = 14.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = cfg.reverseM2, onCheckedChange = { onChange(cfg.copy(reverseM2 = it)) })
            Text("Реверс (Мотор 2)", fontSize = 14.sp)
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = cfg.reverseM1, onCheckedChange = { onChange(cfg.copy(reverseM1 = it)) })
            Text("Реверс", fontSize = 14.sp)
        }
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
