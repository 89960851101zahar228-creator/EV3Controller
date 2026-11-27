package com.example.ev3controller.ui

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ev3controller.model.ButtonType
import com.example.ev3controller.model.ConnectionState
import com.example.ev3controller.viewmodel.MainViewModel

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val ui by viewModel.ui.collectAsState()
    val conn by viewModel.connectionState.collectAsState()
    var showDeviceDialog by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    val btEnableLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { viewModel.refreshBluetoothState() }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // ===== ШАПКА =====
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(14.dp), shape = CircleShape,
                color = when (conn) {
                    is ConnectionState.Connected -> Color(0xFF00C853)
                    ConnectionState.Connecting   -> Color(0xFFFFC107)
                    else                         -> Color(0xFFD50000)
                }
            ) {}
            Spacer(Modifier.width(8.dp))
            Text(
                text = when (val c = conn) {
                    is ConnectionState.Connected -> "EV3: ${c.deviceName}"
                    ConnectionState.Connecting   -> "Подключение..."
                    ConnectionState.Disconnected -> "Не подключено"
                },
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { showSettings = true }) { Icon(Icons.Filled.MoreVert, "Настройки") }
        }

        Spacer(Modifier.height(8.dp))

        // ===== BLUETOOTH =====
        if (!ui.bluetoothEnabled) {
            Button(onClick = { runCatching { btEnableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) } },
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50)
            ) { Text("Включить Bluetooth") }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) permLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN))
                    showDeviceDialog = true
                }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(50)) { Text("Подключиться к EV3") }
                if (conn is ConnectionState.Connected) {
                    OutlinedButton(onClick = { viewModel.disconnect() }, shape = RoundedCornerShape(50)) { Text("Отключить") }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // ===== СКОРОСТЬ =====
        Text("Скорость: ${ui.speed}%", fontSize = 16.sp)
        Slider(value = ui.speed.toFloat(), onValueChange = { viewModel.setSpeed(it.toInt()) }, valueRange = 0f..100f)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(25, 50, 75, 100).forEach { v ->
                OutlinedButton(onClick = { viewModel.setSpeed(v) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(50), contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text("$v%", maxLines = 1, fontSize = 14.sp)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ===== КНОПКА СТОП =====
        Button(onClick = { viewModel.stopAll() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD50000)),
            shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().height(80.dp)
        ) { Text("СТОП", fontSize = 28.sp, fontWeight = FontWeight.Bold) }

        Spacer(Modifier.height(24.dp))

        // ===== КРЕСТ (АДАПТИВНЫЙ, БЕЗ НАДПИСИ EV3) =====
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            
            PillButton("⬆ Вперёд", ButtonType.FORWARD, viewModel)
            
            Spacer(Modifier.height(12.dp))
            
            // Ряд Влево - Пустота - Вправо
            Row(
                verticalAlignment = Alignment.CenterVertically, 
                horizontalArrangement = Arrangement.Center, 
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    PillButton("↺ Влево", ButtonType.TURN_LEFT, viewModel)
                }
                
                Spacer(Modifier.width(16.dp)) // Отступ между кнопками (вместо надписи EV3)
                
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    PillButton("Вправо ↻", ButtonType.TURN_RIGHT, viewModel)
                }
            }
            
            Spacer(Modifier.height(12.dp))
            
            PillButton("⬇ Назад", ButtonType.BACKWARD, viewModel)
        }

        Spacer(Modifier.height(24.dp))

        // ===== 2 МОТОРА ВНИЗУ =====
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { HoldButton("2 мотора\nвперёд") { viewModel.pressButton(ButtonType.EXTRA1) } }
            Box(Modifier.weight(1f)) { HoldButton("2 мотора\nназад") { viewModel.pressButton(ButtonType.EXTRA2) } }
        }
        Spacer(Modifier.height(20.dp))
    }

    if (showDeviceDialog) DeviceDialog(viewModel) { showDeviceDialog = false }
    if (showSettings)     MotorSettingsScreen(viewModel) { showSettings = false }
}

// Универсальная кнопка-таблетка (растягивается по ширине контейнера)
@Composable
fun PillButton(label: String, type: ButtonType, viewModel: MainViewModel) {
    Button(
        onClick = {}, 
        shape = RoundedCornerShape(50), // Таблетка
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .fillMaxWidth() // Занимает всю доступную ширину в контейнере
            .height(65.dp)  // Одинаковая высота
            .pointerInput(Unit) {
                detectTapGestures(onPress = { viewModel.pressButton(type); tryAwaitRelease(); viewModel.releaseAll() })
            }
    ) {
        Text(text = label, textAlign = TextAlign.Center, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
fun HoldButton(label: String, onPress: () -> Unit) {
    Button(
        onClick = {}, shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().height(72.dp).pointerInput(Unit) {
            detectTapGestures(onPress = { onPress(); tryAwaitRelease() })
        }
    ) { Text(label, textAlign = TextAlign.Center, fontSize = 15.sp) }
}

@Composable
fun DeviceDialog(viewModel: MainViewModel, onDismiss: () -> Unit) {
    val devices = remember { viewModel.bluetooth.getBondedDevices() }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text("Выберите EV3") },
        text = {
            Column {
                if (devices.isEmpty()) Text("Нет сопряжённых устройств.\nСначала сопрягите EV3 в настройках Bluetooth.")
                else devices.forEach { d -> TextButton(onClick = { viewModel.connectTo(d); onDismiss() }) { Text("${d.name ?: "?"}  (${d.address})") } }
            }
        }, confirmButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}
