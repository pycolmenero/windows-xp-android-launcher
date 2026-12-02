package dev.pycol.luna.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.pycol.luna.data.LunaSettings
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

val TASKBAR_HEIGHT = 40.dp

/* ------------------------------------------------------------------ taskbar */

@Composable
fun Taskbar(
    menuOpen: Boolean,
    onStart: () -> Unit,
    onDesktop: () -> Unit,
    onClockClick: () -> Unit,
    settings: LunaSettings,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Xp.taskbarTop, Xp.taskbarMid, Xp.taskbarBottom)
                )
            )
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(TASKBAR_HEIGHT),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StartButton(pressed = menuOpen, onClick = onStart)

            Box(
                Modifier
                    .padding(start = 5.dp)
                    .width(1.dp)
                    .fillMaxHeight()
                    .padding(vertical = 5.dp)
                    .background(Color(0x33000000))
            )

            TaskbarButton(label = "Desktop", onClick = onDesktop)

            Spacer(Modifier.weight(1f))

            Box(
                Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .padding(vertical = 5.dp)
                    .background(Color(0x22000000))
            )

            Tray(settings = settings, onClockClick = onClockClick)
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Xp.taskbarBottom, Xp.taskbarEdge)
                    )
                )
        )
    }
}

@Composable
private fun StartButton(pressed: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
            .background(
                Brush.verticalGradient(
                    if (pressed) {
                        listOf(Xp.startBottom, Xp.startMid, Xp.startTop)
                    } else {
                        listOf(Xp.startTop, Xp.startMid, Xp.startBottom)
                    }
                )
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        StartFlag()
        Text(
            text = "start",
            color = Color.White,
            fontSize = 17.sp,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Bold,
            style = TextStyle(
                shadow = Shadow(Color(0x90000000), Offset(1f, 1f), blurRadius = 1f),
            ),
        )
    }
}

/** Four-square approximation of the old flag, no trademark artwork. */
@Composable
private fun StartFlag() {
    Canvas(Modifier.size(17.dp)) {
        val w = size.width
        val gap = w * 0.06f
        val cell = (w - gap) / 2f
        drawRect(Color(0xFFF35325), Offset(0f, 0f), Size(cell, cell))
        drawRect(Color(0xFF81BC06), Offset(cell + gap, 0f), Size(cell, cell))
        drawRect(Color(0xFF05A6F0), Offset(0f, cell + gap), Size(cell, cell))
        drawRect(Color(0xFFFFBA08), Offset(cell + gap, cell + gap), Size(cell, cell))
    }
}

@Composable
private fun TaskbarButton(label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(3.dp)
    Row(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .height(30.dp)
            .widthIn(min = 104.dp, max = 164.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (pressed) {
                        listOf(Color(0xFF17439E), Color(0xFF2E6ED8))
                    } else {
                        listOf(Color(0xFF3A7BE8), Color(0xFF245EDB))
                    }
                )
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MonitorGlyph(Modifier.size(16.dp), Color(0xFFCDE4FF))
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/* --------------------------------------------------------------------- tray */

@Composable
private fun Tray(settings: LunaSettings, onClockClick: () -> Unit) {
    val battery = rememberBatteryState()

    Row(
        modifier = Modifier
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    listOf(Xp.clockTop, Xp.clockBottom)
                )
            )
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        BatteryIndicator(level = battery.level, charging = battery.charging)
        Clock(use24Hour = settings.use24HourClock, onClick = onClockClick)
    }
}

private data class BatteryState(val level: Int = 0, val charging: Boolean = false)

@Composable
private fun rememberBatteryState(): BatteryState {
    val context = LocalContext.current
    var state by remember { mutableStateOf(readBatteryState(context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))) }

    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                state = parseBattery(intent)
            }
        }
        val sticky = runCatching {
            context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        if (sticky != null) state = parseBattery(sticky)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    return state
}

private fun readBatteryState(intent: Intent?): BatteryState = parseBattery(intent)

private fun parseBattery(intent: Intent?): BatteryState {
    if (intent == null) return BatteryState()
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    return BatteryState(
        level = (level * 100 / scale).coerceIn(0, 100),
        charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL,
    )
}

@Composable
private fun BatteryIndicator(level: Int, charging: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Canvas(Modifier.width(18.dp).height(9.dp)) {
            val bodyWidth = size.width - 2.dp.toPx()
            val bodyHeight = size.height
            val stroke = 1.dp.toPx()
            val radius = CornerRadius(1.5.dp.toPx())

            drawRoundRect(
                color = Color.White.copy(alpha = 0.85f),
                size = Size(bodyWidth, bodyHeight),
                cornerRadius = radius,
                style = Stroke(stroke),
            )
            drawRect(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = Offset(bodyWidth + 1.dp.toPx(), bodyHeight * 0.28f),
                size = Size(2.dp.toPx(), bodyHeight * 0.44f),
            )

            val inner = 2.dp.toPx()
            val fillWidth = (bodyWidth - inner * 2) * (level / 100f)
            if (fillWidth > 0f) {
                drawRect(
                    color = if (level <= 15) Color(0xFFFF7A6B) else Color(0xFF8CF07C),
                    topLeft = Offset(inner, inner),
                    size = Size(fillWidth, (bodyHeight - inner * 2).coerceAtLeast(1f)),
                )
            }

            if (charging) {
                val bolt = Path().apply {
                    moveTo(size.width * 0.54f, size.height * 0.14f)
                    lineTo(size.width * 0.33f, size.height * 0.55f)
                    lineTo(size.width * 0.5f, size.height * 0.55f)
                    lineTo(size.width * 0.42f, size.height * 0.86f)
                    lineTo(size.width * 0.68f, size.height * 0.42f)
                    lineTo(size.width * 0.51f, size.height * 0.42f)
                    close()
                }
                drawPath(bolt, Color(0xFFFFF27A))
            }
        }
        Text(
            text = "$level%",
            color = Color.White,
            fontSize = 9.sp,
        )
    }
}

@Composable
private fun Clock(use24Hour: Boolean, onClick: () -> Unit) {
    val time by produceState(
        initialValue = clockNow(use24Hour),
        use24Hour,
    ) {
        while (true) {
            delay(1000)
            value = clockNow(use24Hour)
        }
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 2.dp, vertical = 1.dp),
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            text = time.first,
            color = Color.White,
            fontSize = 13.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = time.second,
            color = Color(0xFFD7E6FF),
            fontSize = 10.sp,
            lineHeight = 11.sp,
        )
    }
}

private fun clockNow(use24Hour: Boolean): Pair<String, String> {
    val now = LocalDateTime.now()
    val time = now.format(DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm"))
    val date = now.format(DateTimeFormatter.ofPattern("dd/MM/yy"))
    return time to date
}
