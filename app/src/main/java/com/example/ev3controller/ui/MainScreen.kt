package com.example.ev3controller.ui

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ev3controller.model.ButtonType
import com.example.ev3controller.model.ConnectionState
import com.example.ev3controller.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainViewModel) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val conn by viewModel.connectionState.collectAsStateWithLifecycle()
    var showDeviceDialog by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    val btEnableLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refreshBluetoothState()
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxHeight < 760.dp || maxWidth < 370.dp
        val stopHeight = if (isCompact) 50.dp else 64.dp
        val topGap = if (isCompact) 6.dp else 10.dp

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("EV3 Controller", fontSize = if (isCompact) 18.sp else 22.sp) },
                    actions = {
                        IconButton(onClick = { showSettings = true }) { Icon(Icons.Filled.Settings, "Настройки") }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .padding(horizontal = if (isCompact) 12.dp else 16.dp)
                    .fillMaxSize()
            ) {
                // Статус подключения
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when (conn) {
                            is ConnectionState.Connected -> Color(0xFF00C853)
                            ConnectionState.Connecting   -> Color(0xFFFFC107)
                            else                         -> Color(0xFFD50000)
                        },
                        modifier = Modifier.size(12.dp)
                    ) {}
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when (val c = conn) {
                            is ConnectionState.Connected -> "EV3: ${c.deviceName}"
                            ConnectionState.Connecting   -> "Подключение..."
                            ConnectionState.Disconnected -> "Не подключено"
                        },
                        fontSize = if (isCompact) 13.sp else 14.sp
                    )
                }

                Spacer(Modifier.height(topGap))

                if (!ui.bluetoothEnabled) {
                    Button(
                        onClick = { runCatching { btEnableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) } },
                        modifier = Modifier.fillMaxWidth().height(if (isCompact) 40.dp else 46.dp),
                        shape = RoundedCornerShape(50)
                    ) { Text("Включить Bluetooth", fontSize = if (isCompact) 13.sp else 14.sp) }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    permLauncher.launch(arrayOf(
                                        Manifest.permission.BLUETOOTH_CONNECT,
                                        Manifest.permission.BLUETOOTH_SCAN
                                    ))
                                }
                                showDeviceDialog = true
                            },
                            modifier = Modifier.weight(1f).height(if (isCompact) 40.dp else 46.dp),
                            shape = RoundedCornerShape(50)
                        ) { Text("Подключиться к EV3", fontSize = if (isCompact) 13.sp else 14.sp) }

                        if (conn is ConnectionState.Connected) {
                            OutlinedButton(
                                onClick = { viewModel.disconnect() },
                                modifier = Modifier.height(if (isCompact) 40.dp else 46.dp),
                                shape = RoundedCornerShape(50)
                            ) { Text("Отключить", fontSize = if (isCompact) 13.sp else 14.sp) }
                        }
                    }
                }

                Spacer(Modifier.height(topGap))

                // Кнопка СТОП
                Button(
                    onClick = { viewModel.stopAll() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD50000)),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(stopHeight)
                ) { Text("СТОП", fontSize = if (isCompact) 20.sp else 24.sp, fontWeight = FontWeight.Bold) }

                Spacer(Modifier.height(if (isCompact) 4.dp else 8.dp))

                // Две вкладки
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Пульт") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Моторы A-D") })
                }

                Spacer(Modifier.height(topGap))

                when (selectedTab) {
                    0 -> CombinedDriveTab(ui.speed, isCompact, viewModel)
                    1 -> HiEv3MotorsTab(isCompact, viewModel)
                }
            }
        }
    }

    if (showDeviceDialog) DeviceDialog(viewModel) { showDeviceDialog = false }
    if (showSettings)     MotorSettingsScreen(viewModel) { showSettings = false }
}

// ============================================================
// ВКЛАДКА 1: АДАПТИВНЫЙ ПУЛЬТ (Езда + Клешня по столбцам)
// ============================================================
@Composable
fun CombinedDriveTab(speed: Int, isCompact: Boolean, viewModel: MainViewModel) {
    val btnHeight = if (isCompact) 46.dp else 66.dp
    val btnFont = if (isCompact) 14.sp else 16.sp
    val rowGap = if (isCompact) 6.dp else 8.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
    ) {
        // Скорость
        Text(
            text = "Скорость: $speed%",
            fontSize = if (isCompact) 13.sp else 15.sp,
            modifier = Modifier.align(Alignment.Start)
        )
        Slider(
            value = speed.toFloat(),
            onValueChange = { viewModel.setSpeed(it.toInt()) },
            valueRange = 0f..100f,
            modifier = Modifier.height(if (isCompact) 32.dp else 44.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(25, 50, 75, 100).forEach { v ->
                OutlinedButton(
                    onClick = { viewModel.setSpeed(v) },
                    modifier = Modifier.weight(1f).height(if (isCompact) 32.dp else 40.dp),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Text("$v%", maxLines = 1, fontSize = if (isCompact) 12.sp else 13.sp)
                }
            }
        }

        Spacer(Modifier.height(if (isCompact) 8.dp else 14.dp))

        // Крест езды
        HoldButton("⬆ Вперёд", ButtonType.FORWARD, viewModel, btnHeight, btnFont)
        Spacer(Modifier.height(rowGap))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f)) { HoldButton("↺ Влево", ButtonType.TURN_LEFT, viewModel, btnHeight, btnFont) }
            Spacer(Modifier.width(if (isCompact) 8.dp else 12.dp))
            Box(modifier = Modifier.weight(1f)) { HoldButton("Вправо ↻", ButtonType.TURN_RIGHT, viewModel, btnHeight, btnFont) }
        }
        Spacer(Modifier.height(rowGap))
        HoldButton("⬇ Назад", ButtonType.BACKWARD, viewModel, btnHeight, btnFont)

        Spacer(Modifier.height(if (isCompact) 10.dp else 16.dp))
        HorizontalDivider()
        Spacer(Modifier.height(if (isCompact) 8.dp else 12.dp))

        // Доп. моторы (клешня): Мотор 1 ⬆ | Мотор 2 ⬆ сверху и Мотор 1 ⬇ | Мотор 2 ⬇ снизу
        Text(
            text = "Доп. моторы (клешня)",
            fontSize = if (isCompact) 13.sp else 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(rowGap))
        Row(horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp), modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f)) { HoldButton("Мотор 1 ⬆", ButtonType.M1_FWD, viewModel, btnHeight, btnFont) }
            Box(modifier = Modifier.weight(1f)) { HoldButton("Мотор 2 ⬆", ButtonType.M2_FWD, viewModel, btnHeight, btnFont) }
        }
        Spacer(Modifier.height(rowGap))
        Row(horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp), modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f)) { HoldButton("Мотор 1 ⬇", ButtonType.M1_BWD, viewModel, btnHeight, btnFont) }
            Box(modifier = Modifier.weight(1f)) { HoldButton("Мотор 2 ⬇", ButtonType.M2_BWD, viewModel, btnHeight, btnFont) }
        }
        Spacer(Modifier.height(12.dp))
    }
}

// ============================================================
// ВКЛАДКА 2: 4 КОЛОНКИ A B C D КАК В HI EV3
// ============================================================
@Composable
fun HiEv3MotorsTab(isCompact: Boolean, viewModel: MainViewModel) {
    val ports = listOf('A', 'B', 'C', 'D')
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
        modifier = Modifier.fillMaxSize().padding(bottom = 10.dp)
    ) {
        ports.forEach { port ->
            MotorColumnCard(
                port = port,
                isCompact = isCompact,
                viewModel = viewModel,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }
}

@Composable
fun MotorColumnCard(port: Char, isCompact: Boolean, viewModel: MainViewModel, modifier: Modifier = Modifier) {
    var reverse by remember { mutableStateOf(false) }
    var speed by remember { mutableIntStateOf(75) }
    var speedMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize().padding(vertical = 6.dp, horizontal = 3.dp)
        ) {
            DirectHoldArrow(
                symbol = "∧",
                isCompact = isCompact,
                onPress = {
                    val dir = if (reverse) -1 else 1
                    viewModel.runDirectMotor(port, dir * speed)
                },
                onRelease = { viewModel.stopDirectMotor(port) },
                modifier = Modifier.fillMaxWidth().weight(1f)
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Text(
                    text = port.toString(),
                    fontSize = if (isCompact) 26.sp else 32.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { reverse = !reverse }
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                ) {
                    RadioButton(
                        selected = reverse,
                        onClick = { reverse = !reverse },
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text("Rev", fontSize = if (isCompact) 11.sp else 12.sp, maxLines = 1)
                }
                Spacer(Modifier.height(2.dp))
                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { speedMenuExpanded = true }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text("$speed", fontSize = if (isCompact) 13.sp else 15.sp, fontWeight = FontWeight.Medium)
                        Icon(Icons.Filled.ArrowDropDown, null, modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(
                        expanded = speedMenuExpanded,
                        onDismissRequest = { speedMenuExpanded = false }
                    ) {
                        listOf(25, 50, 75, 100).forEach { s ->
                            DropdownMenuItem(
                                text = { Text("$s%") },
                                onClick = { speed = s; speedMenuExpanded = false }
                            )
                        }
                    }
                }
            }
            DirectHoldArrow(
                symbol = "∨",
                isCompact = isCompact,
                onPress = {
                    val dir = if (reverse) 1 else -1
                    viewModel.runDirectMotor(port, dir * speed)
                },
                onRelease = { viewModel.stopDirectMotor(port) },
                modifier = Modifier.fillMaxWidth().weight(1f)
            )
        }
    }
}

@Composable
fun DirectHoldArrow(
    symbol: String,
    isCompact: Boolean,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (pressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else Color.Transparent)
            .pointerInput(symbol) {
                awaitPointerEventScope {
                    var myPointer: androidx.compose.ui.input.pointer.PointerId? = null
                    while (true) {
                        val event = awaitPointerEvent()
                        if (myPointer == null) {
                            val down = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                            if (down != null) {
                                myPointer = down.id
                                pressed = true
                                onPress()
                                down.consume()
                            }
                        } else {
                            val change = event.changes.firstOrNull { it.id == myPointer }
                            if (change == null || !change.pressed) {
                                myPointer = null
                                pressed = false
                                onRelease()
                            } else {
                                change.consume()
                            }
                        }
                    }
                }
            }
    ) {
        Text(
            text = symbol,
            fontSize = if (isCompact) 36.sp else 44.sp,
            fontWeight = FontWeight.Bold,
            color = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun HoldButton(
    label: String,
    type: ButtonType,
    viewModel: MainViewModel,
    height: Dp = 66.dp,
    fontSize: TextUnit = 16.sp
) {
    var pressed by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(50),
        color = if (pressed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(type) {
                awaitPointerEventScope {
                    var myPointer: androidx.compose.ui.input.pointer.PointerId? = null
                    while (true) {
                        val event = awaitPointerEvent()
                        if (myPointer == null) {
                            val down = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                            if (down != null) {
                                myPointer = down.id
                                pressed = true
                                viewModel.pressButton(type)
                                down.consume()
                            }
                        } else {
                            val change = event.changes.firstOrNull { it.id == myPointer }
                            if (change == null || !change.pressed) {
                                myPointer = null
                                pressed = false
                                viewModel.releaseButton(type)
                            } else {
                                change.consume()
                            }
                        }
                    }
                }
            }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(text = label, textAlign = TextAlign.Center, fontSize = fontSize, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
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
