package dev.pycol.luna.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.pycol.luna.R
import kotlinx.coroutines.delay
import kotlin.math.abs

private const val COLS = 9
private const val ROWS = 9
private const val TOTAL = COLS * ROWS
private const val MINES = 10

private data class MineCell(
    val mine: Boolean = false,
    val revealed: Boolean = false,
    val flagged: Boolean = false,
    val adjacent: Int = 0,
)

private data class MineState(
    val cells: List<MineCell> = List(TOTAL) { MineCell() },
    val started: Boolean = false,
    val lost: Boolean = false,
    val won: Boolean = false,
)

@Composable
fun MinesweeperWindow(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var state by remember { mutableStateOf(MineState()) }
    var seconds by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var gameId by remember { mutableIntStateOf(0) }

    LaunchedEffect(gameId, running, state.lost, state.won) {
        if (running && !state.lost && !state.won) {
            while (true) {
                delay(1000)
                seconds = (seconds + 1).coerceAtMost(999)
            }
        }
    }

    fun reset() {
        state = MineState()
        seconds = 0
        running = false
        gameId++
    }

    fun placeMines(firstIndex: Int): MineState {
        val candidates = (0 until TOTAL).filter { it != firstIndex }.shuffled()
        val mineIndices = candidates.take(MINES).toSet()
        val fresh = List(TOTAL) { i ->
            val adjacent = if (i in mineIndices) 0 else {
                neighbors(i).count { it in mineIndices }
            }
            MineCell(
                mine = i in mineIndices,
                flagged = state.cells[i].flagged,
                adjacent = adjacent,
            )
        }
        return MineState(cells = fresh, started = true)
    }

    fun open(index: Int) {
        if (state.lost || state.won) return
        val cell = state.cells[index]
        if (cell.flagged || cell.revealed) return

        var working = if (!state.started) placeMines(index) else state
        val cells = working.cells.toMutableList()
        var lost = working.lost

        if (cells[index].mine) {
            lost = true
            for (i in cells.indices) {
                if (cells[i].mine) cells[i] = cells[i].copy(revealed = true)
            }
        } else {
            val queue = ArrayDeque<Int>()
            queue.add(index)
            while (queue.isNotEmpty()) {
                val i = queue.removeFirst()
                val current = cells[i]
                if (current.revealed || current.flagged || current.mine) continue
                cells[i] = current.copy(revealed = true)
                if (current.adjacent == 0) {
                    neighbors(i).forEach { queue.add(it) }
                }
            }
        }

        val won = !lost && cells.all { it.mine || it.revealed }
        state = working.copy(cells = cells, lost = lost, won = won)
        if (!lost && state.started) running = true
        if (lost || won) {
            running = false
            state = state.copy(won = won)
        }
    }

    fun flag(index: Int) {
        if (state.lost || state.won) return
        val cell = state.cells[index]
        if (cell.revealed) return
        val cells = state.cells.toMutableList()
        cells[index] = cell.copy(flagged = !cell.flagged)
        state = state.copy(cells = cells)
    }

    val flags = state.cells.count { it.flagged }
    val counter = MINES - flags
    val face = when {
        state.lost -> SmileyFace.DEAD
        state.won -> SmileyFace.WON
        else -> SmileyFace.HAPPY
    }

    XpWindow(
        title = "Minesweeper",
        onClose = onClose,
        modifier = modifier,
        bodyColor = Xp.windowBody,
        titleIcon = { XpAssetIcon(R.drawable.ic_xp_menu_minesweeper, null, 16.dp) },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Game", color = Color(0xFF101010), fontSize = 10.sp)
                Text("Help", color = Color(0xFF101010), fontSize = 10.sp)
            }
            Spacer(Modifier.size(6.dp))

            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFC0C0C0))
                    .border(1.dp, Color(0xFF808080))
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LedCounter(counter)
                Smiley(face, onReset = ::reset)
                LedCounter(seconds)
            }

            Spacer(Modifier.size(6.dp))

            Box(
                Modifier
                    .background(Color(0xFFC0C0C0))
                    .border(2.dp, Color(0xFF808080))
                    .padding(4.dp),
            ) {
                Column {
                    for (row in 0 until ROWS) {
                        Row {
                            for (col in 0 until COLS) {
                                val index = row * COLS + col
                                MineCellView(
                                    cell = state.cells[index],
                                    gameOver = state.lost || state.won,
                                    onOpen = { open(index) },
                                    onFlag = { flag(index) },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.size(6.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Beginner · $MINES mines",
                    color = Color(0xFF333333),
                    fontSize = 9.sp,
                )
                XpButton("New game", onClick = ::reset)
            }
        }
    }
}

private fun neighbors(index: Int): List<Int> {
    val row = index / COLS
    val col = index % COLS
    val result = mutableListOf<Int>()
    for (dr in -1..1) {
        for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val r = row + dr
            val c = col + dc
            if (r in 0 until ROWS && c in 0 until COLS) {
                result.add(r * COLS + c)
            }
        }
    }
    return result
}

private enum class SmileyFace { HAPPY, WON, DEAD }

@Composable
private fun LedCounter(value: Int) {
    Box(
        Modifier
            .width(54.dp)
            .background(Color.Black)
            .border(1.dp, Color(0x66000000))
            .padding(horizontal = 4.dp, vertical = 3.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Text(
            text = if (value < 0) "-${abs(value).toString().padStart(2, '0')}"
            else value.toString().padStart(3, '0'),
            color = Color(0xFFFF4040),
            fontSize = 18.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun Smiley(face: SmileyFace, onReset: () -> Unit) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        Modifier
            .size(30.dp)
            .background(Color(0xFFC0C0C0))
            .border(1.dp, Color(0xFF808080))
            .clickable(onClick = onReset),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(22.dp)) {
            drawCircle(Color(0xFFFFD84A))
            drawCircle(Color(0xFF8B6A00), radius = size.minDimension / 2f, style = Stroke(1.dp.toPx()))
            when (face) {
                SmileyFace.DEAD -> {
                    drawLine(Color.Black, Offset(size.width * 0.28f, size.height * 0.32f), Offset(size.width * 0.42f, size.height * 0.46f), 1.2.dp.toPx())
                    drawLine(Color.Black, Offset(size.width * 0.42f, size.height * 0.32f), Offset(size.width * 0.28f, size.height * 0.46f), 1.2.dp.toPx())
                    drawLine(Color.Black, Offset(size.width * 0.58f, size.height * 0.32f), Offset(size.width * 0.72f, size.height * 0.46f), 1.2.dp.toPx())
                    drawLine(Color.Black, Offset(size.width * 0.72f, size.height * 0.32f), Offset(size.width * 0.58f, size.height * 0.46f), 1.2.dp.toPx())
                    drawArc(Color.Black, 205f, 130f, false, topLeft = Offset(size.width * 0.3f, size.height * 0.55f), size = Size(size.width * 0.4f, size.height * 0.25f), style = Stroke(1.2.dp.toPx()))
                }

                SmileyFace.WON -> {
                    drawRect(Color.Black, Offset(size.width * 0.24f, size.height * 0.3f), Size(size.width * 0.22f, size.height * 0.1f))
                    drawRect(Color.Black, Offset(size.width * 0.54f, size.height * 0.3f), Size(size.width * 0.22f, size.height * 0.1f))
                    drawArc(Color.Black, 20f, 140f, false, topLeft = Offset(size.width * 0.3f, size.height * 0.52f), size = Size(size.width * 0.4f, size.height * 0.3f), style = Stroke(1.2.dp.toPx()))
                }

                SmileyFace.HAPPY -> {
                    drawCircle(Color.Black, radius = size.width * 0.045f, center = Offset(size.width * 0.35f, size.height * 0.35f))
                    drawCircle(Color.Black, radius = size.width * 0.045f, center = Offset(size.width * 0.65f, size.height * 0.35f))
                    drawArc(Color.Black, 20f, 140f, false, topLeft = Offset(size.width * 0.3f, size.height * 0.5f), size = Size(size.width * 0.4f, size.height * 0.3f), style = Stroke(1.2.dp.toPx()))
                }
            }
        }
    }
}

@Composable
private fun MineCellView(
    cell: MineCell,
    gameOver: Boolean,
    onOpen: () -> Unit,
    onFlag: () -> Unit,
) {
    val revealed = cell.revealed
    Box(
        Modifier
            .size(28.dp)
            .pointerInput(cell) {
                detectTapGestures(
                    onTap = { if (!revealed) onOpen() },
                    onLongPress = { if (!revealed) onFlag() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (revealed) {
                drawRect(Color(0xFFD6D6D6))
                drawRect(Color(0xFF9A9A9A), style = Stroke(1.dp.toPx()))
            } else {
                drawRect(Color(0xFFC0C0C0))
                drawLine(Color.White, Offset(0f, 0f), Offset(size.width, 0f), 2.dp.toPx())
                drawLine(Color.White, Offset(0f, 0f), Offset(0f, size.height), 2.dp.toPx())
                drawLine(Color(0xFF7A7A7A), Offset(0f, size.height), Offset(size.width, size.height), 2.dp.toPx())
                drawLine(Color(0xFF7A7A7A), Offset(size.width, 0f), Offset(size.width, size.height), 2.dp.toPx())
            }

            if (cell.flagged && !revealed) {
                drawLine(Color.Black, Offset(size.width * 0.38f, size.height * 0.72f), Offset(size.width * 0.38f, size.height * 0.28f), 1.2.dp.toPx())
                val flag = Path().apply {
                    moveTo(size.width * 0.38f, size.height * 0.28f)
                    lineTo(size.width * 0.68f, size.height * 0.38f)
                    lineTo(size.width * 0.38f, size.height * 0.5f)
                    close()
                }
                drawPath(flag, Color(0xFFE02020))
                drawLine(Color.Black, Offset(size.width * 0.25f, size.height * 0.72f), Offset(size.width * 0.52f, size.height * 0.72f), 1.2.dp.toPx())
            }

            if (cell.mine && cell.revealed) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val r = size.width * 0.22f
                drawCircle(Color.Black, radius = r, center = Offset(cx, cy))
                for (i in 0 until 8) {
                    val angle = Math.toRadians((i * 45).toDouble())
                    drawLine(
                        color = Color.Black,
                        start = Offset(cx + (r * 0.7f * kotlin.math.cos(angle)).toFloat(), cy + (r * 0.7f * kotlin.math.sin(angle)).toFloat()),
                        end = Offset(cx + (r * 1.55f * kotlin.math.cos(angle)).toFloat(), cy + (r * 1.55f * kotlin.math.sin(angle)).toFloat()),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                drawCircle(Color.White, radius = r * 0.28f, center = Offset(cx - r * 0.35f, cy - r * 0.35f))
            }
        }

        if (revealed && !cell.mine && cell.adjacent > 0) {
            Text(
                text = cell.adjacent.toString(),
                color = numberColor(cell.adjacent),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun numberColor(number: Int): Color = when (number) {
    1 -> Color(0xFF0000FF)
    2 -> Color(0xFF008000)
    3 -> Color(0xFFC00000)
    4 -> Color(0xFF000080)
    5 -> Color(0xFF800000)
    6 -> Color(0xFF008080)
    7 -> Color(0xFF000000)
    else -> Color(0xFF808080)
}
