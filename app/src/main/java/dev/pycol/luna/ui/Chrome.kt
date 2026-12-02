package dev.pycol.luna.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.pycol.luna.R
import dev.pycol.luna.data.DeskFolder
import kotlin.math.roundToInt

const val LUNA_VERSION = "0.3.0"

object Xp {
    val taskbarTop = Color(0xFF3F8CF3)
    val taskbarMid = Color(0xFF245EDB)
    val taskbarBottom = Color(0xFF1941A5)
    val taskbarEdge = Color(0xFF0B2E86)

    val startTop = Color(0xFF5FBF4A)
    val startMid = Color(0xFF3C9A2E)
    val startBottom = Color(0xFF2A7A1E)
    val startEdge = Color(0xFF1B5C13)

    val menuHeaderTop = Color(0xFF1B5AC2)
    val menuHeaderBottom = Color(0xFF3F8CF3)
    val menuBody = Color(0xFFFDFDFB)
    val menuBorder = Color(0xFF0A246A)
    val menuText = Color(0xFF111111)
    val menuMuted = Color(0xFF5B5B5B)
    val highlight = Color(0xFF316AC5)

    val clockTop = Color(0xFF2B71E0)
    val clockBottom = Color(0xFF16409E)

    val windowBody = Color(0xFFECE9D8)
    val windowBorder = Color(0xFF0831A8)
    val windowTitleTop = Color(0xFF0058E6)
    val windowTitleBottom = Color(0xFF3B8CF5)
    val windowText = Color(0xFF151515)

    val buttonFaceTop = Color(0xFFFFFDF8)
    val buttonFaceBottom = Color(0xFFDCD8C8)
    val buttonBorder = Color(0xFF7A7A70)

    val closeTop = Color(0xFFF0917E)
    val closeBottom = Color(0xFFC3351F)
    val closeBorder = Color(0xFF7A1608)
}

/* --------------------------------------------------------------- moon / folders */

/** Original Luna mark: a warm crescent on a deep blue gradient. */
@Composable
fun LunaMark(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF8EC4FF), Color(0xFF0B368F)),
                start = Offset.Zero,
                end = Offset(this.size.width, this.size.height),
            ),
            radius = radius,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.5f),
            radius = radius,
            style = Stroke(width = 1.dp.toPx()),
        )
        val moon = Path().apply {
            fillType = PathFillType.EvenOdd
            addOval(Rect(center = center, radius = radius * 0.62f))
            addOval(
                Rect(
                    center = center + Offset(radius * 0.28f, -radius * 0.16f),
                    radius = radius * 0.54f,
                )
            )
        }
        drawPath(moon, Color(0xFFFFD75E))
        drawCircle(
            color = Color(0xFFFFF4C2),
            radius = radius * 0.055f,
            center = center + Offset(-radius * 0.38f, radius * 0.42f),
        )
        drawCircle(
            color = Color(0xFFFFF4C2).copy(alpha = 0.85f),
            radius = radius * 0.035f,
            center = center + Offset(-radius * 0.6f, -radius * 0.32f),
        )
    }
}

/** Display one of the user-supplied XP PNG icons. */
@Composable
fun XpAssetIcon(
    resId: Int,
    description: String?,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(resId),
        contentDescription = description,
        modifier = modifier.size(size),
        contentScale = ContentScale.Fit,
    )
}

@Composable
fun FolderIcon(size: Dp, modifier: Modifier = Modifier) {
    XpAssetIcon(R.drawable.ic_xp_folder_closed, null, size, modifier)
}

@Composable
fun FolderOpenIcon(size: Dp, modifier: Modifier = Modifier) {
    XpAssetIcon(R.drawable.ic_xp_folder_open, null, size, modifier)
}

@Composable
fun MissingAppIcon(size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.12f))
            .background(Color(0xFFB9C5D6))
            .border(1.dp, Color(0xFF8794A6), RoundedCornerShape(size * 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "?",
            color = Color(0xFF44546A),
            fontSize = (size.value * 0.45f).sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun TrashIcon(size: Dp, modifier: Modifier = Modifier) {
    XpAssetIcon(R.drawable.ic_xp_paperbin, "Recycle Bin", size, modifier)
}

@Composable
fun DocumentsIcon(size: Dp, modifier: Modifier = Modifier) {
    XpAssetIcon(R.drawable.ic_xp_documents, "My Documents", size, modifier)
}

@Composable
fun NetworkIcon(size: Dp, modifier: Modifier = Modifier) {
    XpAssetIcon(R.drawable.ic_xp_network, "Internet Connection", size, modifier)
}

/* ------------------------------------------------------------------- window chrome */

@Composable
fun XpWindow(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    bodyColor: Color = Xp.menuBody,
    titleIcon: (@Composable () -> Unit)? = null,
    titleActions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
    Column(
        modifier
            .shadow(16.dp, shape, clip = false)
            .clip(shape)
            .background(Xp.windowBorder)
            .padding(2.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                .background(bodyColor),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Xp.windowTitleTop, Xp.windowTitleBottom)
                        )
                    )
                    .padding(start = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                titleIcon?.let {
                    it()
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        shadow = androidx.compose.ui.graphics.Shadow(
                            Color(0x99000000),
                            Offset(1f, 1f),
                            1f,
                        )
                    ),
                    modifier = Modifier.weight(1f),
                )
                titleActions()
                Spacer(Modifier.width(6.dp))
                XpCloseButton(onClose)
            }
            content()
        }
    }
}

@Composable
private fun XpCloseButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        Modifier
            .size(21.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(
                Brush.verticalGradient(
                    if (pressed) {
                        listOf(Xp.closeBottom, Xp.closeTop)
                    } else {
                        listOf(Xp.closeTop, Xp.closeBottom)
                    }
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(3.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(9.dp)) {
            val stroke = 1.6.dp.toPx()
            drawLine(Color.White, Offset(0f, 0f), Offset(size.width, size.height), stroke, StrokeCap.Round)
            drawLine(Color.White, Offset(size.width, 0f), Offset(0f, size.height), stroke, StrokeCap.Round)
        }
    }
}

@Composable
fun XpButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(3.dp)
    val face = when {
        primary -> Brush.verticalGradient(
            if (pressed) {
                listOf(Color(0xFF1F4FA8), Color(0xFF3B78D8))
            } else {
                listOf(Color(0xFF4C8BF5), Color(0xFF2C63C8))
            }
        )
        pressed -> Brush.verticalGradient(listOf(Xp.buttonFaceBottom, Xp.buttonFaceTop))
        else -> Brush.verticalGradient(listOf(Xp.buttonFaceTop, Xp.buttonFaceBottom))
    }
    Box(
        modifier
            .heightIn(min = 28.dp)
            .clip(shape)
            .background(face)
            .border(
                1.dp,
                if (primary) Color(0xFF0A246A) else Xp.buttonBorder,
                shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            maxLines = 1,
            color = when {
                !enabled -> Color(0xFF8A8A8A)
                primary -> Color.White
                else -> Color(0xFF101010)
            },
        )
    }
}

@Composable
fun XpCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
) {
    Row(
        Modifier
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(14.dp)
                .background(Color.White)
                .border(1.dp, Color(0xFF6E7B8B)),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Canvas(Modifier.size(10.dp)) {
                    val path = Path().apply {
                        moveTo(0f, size.height * 0.52f)
                        lineTo(size.width * 0.36f, size.height)
                        lineTo(size.width, 0f)
                    }
                    drawPath(
                        path = path,
                        color = Xp.highlight,
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 12.sp, color = Xp.windowText)
    }
}

@Composable
fun XpTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = Color(0xFF101010), fontSize = 12.sp),
        cursorBrush = SolidColor(Color(0xFF0A246A)),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        modifier = modifier,
        decorationBox = { inner ->
            Box(
                Modifier
                    .heightIn(min = 28.dp)
                    .background(Color.White)
                    .border(1.dp, Color(0xFF7F9DB9))
                    .padding(horizontal = 7.dp, vertical = 6.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, color = Color(0xFF7A7A7A), fontSize = 12.sp)
                }
                inner()
            }
        },
    )
}

@Composable
fun HorizontalRule(color: Color = Color(0xFFB6BDC8), modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color)
    )
}

/* --------------------------------------------------------------- context menus */

data class MenuEntry(
    val label: String,
    val danger: Boolean = false,
    val dividerBefore: Boolean = false,
    val enabled: Boolean = true,
    val action: () -> Unit,
)

sealed interface MenuTarget {
    data class App(val app: dev.pycol.luna.AppEntry, val folderId: String? = null) : MenuTarget
    data class Missing(val packageName: String, val folderId: String? = null) : MenuTarget
    data class Folder(val folder: DeskFolder) : MenuTarget
    data object Trash : MenuTarget
    data object Documents : MenuTarget
    data object Network : MenuTarget
}

/**
 * The little white XP context menu. [anchor] is in root coordinates. A full-size
 * transparent scrim catches taps outside the menu.
 */
@Composable
fun XpContextMenu(
    anchor: Offset,
    entries: List<MenuEntry>,
    onDismiss: () -> Unit,
) {
    if (entries.isEmpty()) return
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val menuWidth = 226.dp
        val rowHeight = 34.dp
        val widthPx = with(density) { menuWidth.toPx() }
        val heightPx = with(density) { (rowHeight * entries.size + 6.dp).toPx() }
        val margin = with(density) { 8.dp.toPx() }
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }

        val x = anchor.x.coerceIn(margin, (maxWidthPx - widthPx - margin).coerceAtLeast(margin))
        val y = if (anchor.y + heightPx > maxHeightPx - margin) {
            (anchor.y - heightPx).coerceAtLeast(margin)
        } else {
            anchor.y.coerceAtLeast(margin)
        }

        Box(
            Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
        )
        Column(
            Modifier
                .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                .width(menuWidth)
                .shadow(12.dp)
                .background(Xp.menuBody)
                .border(1.dp, Xp.menuBorder)
                .padding(vertical = 3.dp),
        ) {
            entries.forEach { entry ->
                if (entry.dividerBefore) {
                    HorizontalRule(
                        color = Color(0xFFD2D7DF),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
                ContextMenuRow(entry, onDismiss)
            }
        }
    }
}

@Composable
private fun ContextMenuRow(entry: MenuEntry, onDismiss: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 30.dp)
            .background(if (pressed && entry.enabled) Xp.highlight else Color.Transparent)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = entry.enabled,
            ) {
                onDismiss()
                entry.action()
            }
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = entry.label,
            fontSize = 12.sp,
            color = when {
                !entry.enabled -> Color(0xFF9A9A9A)
                pressed -> Color.White
                entry.danger -> Color(0xFF9B1B1B)
                else -> Xp.menuText
            },
        )
    }
}

/* ----------------------------------------------------------------------- icons */

@Composable
fun SearchGlyph(modifier: Modifier = Modifier, color: Color = Color(0xFF5A6472)) {
    Canvas(modifier.size(12.dp)) {
        val stroke = 1.4.dp.toPx()
        drawCircle(
            color = color,
            radius = size.minDimension * 0.34f,
            center = Offset(size.width * 0.42f, size.height * 0.42f),
            style = Stroke(stroke),
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.66f, size.height * 0.66f),
            end = Offset(size.width * 0.95f, size.height * 0.95f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun SlidersGlyph(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier.size(12.dp)) {
        val stroke = 1.2.dp.toPx()
        val ys = listOf(0.2f, 0.5f, 0.8f)
        val knobs = listOf(0.68f, 0.34f, 0.58f)
        ys.forEachIndexed { index, y ->
            drawLine(
                color = color,
                start = Offset(0f, size.height * y),
                end = Offset(size.width, size.height * y),
                strokeWidth = stroke,
            )
            drawCircle(
                color = color,
                radius = size.width * 0.13f,
                center = Offset(size.width * knobs[index], size.height * y),
            )
        }
    }
}

@Composable
fun InfoGlyph(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier.size(12.dp)) {
        val stroke = 1.2.dp.toPx()
        drawCircle(color = color, radius = size.minDimension / 2f - stroke / 2f, style = Stroke(stroke))
        drawCircle(color = color, radius = size.width * 0.06f, center = Offset(size.width / 2f, size.height * 0.31f))
        drawLine(
            color = color,
            start = Offset(size.width / 2f, size.height * 0.48f),
            end = Offset(size.width / 2f, size.height * 0.72f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun MonitorGlyph(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier.size(16.dp)) {
        val stroke = 1.1.dp.toPx()
        drawRoundRect(
            color = color.copy(alpha = 0.35f),
            topLeft = Offset(size.width * 0.06f, size.height * 0.12f),
            size = Size(size.width * 0.88f, size.height * 0.6f),
            cornerRadius = CornerRadius(1.dp.toPx()),
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width * 0.06f, size.height * 0.12f),
            size = Size(size.width * 0.88f, size.height * 0.6f),
            cornerRadius = CornerRadius(1.dp.toPx()),
            style = Stroke(stroke),
        )
        drawRect(
            color = color,
            topLeft = Offset(size.width * 0.43f, size.height * 0.72f),
            size = Size(size.width * 0.14f, size.height * 0.14f),
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.26f, size.height * 0.9f),
            end = Offset(size.width * 0.74f, size.height * 0.9f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun ChevronGlyph(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    pointsRight: Boolean = true,
) {
    Canvas(modifier.size(10.dp)) {
        val stroke = 1.6.dp.toPx()
        if (pointsRight) {
            drawLine(color, Offset(size.width * 0.3f, 0f), Offset(size.width * 0.75f, size.height / 2f), stroke, StrokeCap.Round)
            drawLine(color, Offset(size.width * 0.75f, size.height / 2f), Offset(size.width * 0.3f, size.height), stroke, StrokeCap.Round)
        } else {
            drawLine(color, Offset(size.width * 0.7f, 0f), Offset(size.width * 0.25f, size.height / 2f), stroke, StrokeCap.Round)
            drawLine(color, Offset(size.width * 0.25f, size.height / 2f), Offset(size.width * 0.7f, size.height), stroke, StrokeCap.Round)
        }
    }
}

@Composable
fun MineIcon(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.25f
        for (i in 0 until 8) {
            val angle = Math.toRadians((i * 45).toDouble())
            drawLine(
                color = Color(0xFF2B2B2B),
                start = Offset(cx + (r * 0.55f * kotlin.math.cos(angle)).toFloat(), cy + (r * 0.55f * kotlin.math.sin(angle)).toFloat()),
                end = Offset(cx + (r * 1.55f * kotlin.math.cos(angle)).toFloat(), cy + (r * 1.55f * kotlin.math.sin(angle)).toFloat()),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        drawCircle(Color(0xFF303030), radius = r, center = Offset(cx, cy))
        drawCircle(Color(0xFF777777), radius = r * 0.55f, center = Offset(cx - r * 0.25f, cy - r * 0.25f))
        drawCircle(Color.White.copy(alpha = 0.65f), radius = r * 0.16f, center = Offset(cx - r * 0.35f, cy - r * 0.35f))
    }
}

@Composable
fun PictureGlyph(modifier: Modifier = Modifier, color: Color = Color(0xFF0A246A)) {
    Canvas(modifier.size(18.dp)) {
        val stroke = 1.dp.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width * 0.1f, size.height * 0.18f),
            size = Size(size.width * 0.8f, size.height * 0.64f),
            cornerRadius = CornerRadius(1.5.dp.toPx()),
            style = Stroke(stroke),
        )
        drawCircle(
            color = color,
            radius = size.width * 0.08f,
            center = Offset(size.width * 0.32f, size.height * 0.35f),
        )
        val mountains = Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.7f)
            lineTo(size.width * 0.42f, size.height * 0.45f)
            lineTo(size.width * 0.58f, size.height * 0.62f)
            lineTo(size.width * 0.7f, size.height * 0.52f)
            lineTo(size.width * 0.82f, size.height * 0.7f)
        }
        drawPath(mountains, color, style = Stroke(stroke, cap = StrokeCap.Round))
    }
}

@Composable
fun MusicGlyph(modifier: Modifier = Modifier, color: Color = Color(0xFF0A246A)) {
    Canvas(modifier.size(18.dp)) {
        val stroke = 1.2.dp.toPx()
        drawOval(
            color = color,
            topLeft = Offset(size.width * 0.12f, size.height * 0.6f),
            size = Size(size.width * 0.36f, size.height * 0.28f),
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.48f, size.height * 0.74f),
            end = Offset(size.width * 0.48f, size.height * 0.18f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.48f, size.height * 0.18f),
            end = Offset(size.width * 0.78f, size.height * 0.3f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawOval(
            color = color,
            topLeft = Offset(size.width * 0.52f, size.height * 0.42f),
            size = Size(size.width * 0.3f, size.height * 0.22f),
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.78f, size.height * 0.53f),
            end = Offset(size.width * 0.78f, size.height * 0.3f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun RunGlyph(modifier: Modifier = Modifier, color: Color = Color(0xFF0A246A)) {
    Canvas(modifier.size(18.dp)) {
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width * 0.08f, size.height * 0.2f),
            size = Size(size.width * 0.84f, size.height * 0.6f),
            cornerRadius = CornerRadius(1.5.dp.toPx()),
            style = Stroke(1.dp.toPx()),
        )
        val x = size.width * 0.3f
        val y = size.height * 0.52f
        drawLine(color, Offset(x - size.width * 0.08f, y - size.height * 0.1f), Offset(x, y), 1.3.dp.toPx(), StrokeCap.Round)
        drawLine(color, Offset(x, y), Offset(x - size.width * 0.08f, y + size.height * 0.1f), 1.3.dp.toPx(), StrokeCap.Round)
        drawLine(color, Offset(x + size.width * 0.08f, y), Offset(x + size.width * 0.3f, y), 1.3.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
fun KeyGlyph(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier.size(14.dp)) {
        val stroke = 1.2.dp.toPx()
        drawCircle(color, radius = size.width * 0.18f, center = Offset(size.width * 0.35f, size.height * 0.35f), style = Stroke(stroke))
        drawLine(
            color,
            Offset(size.width * 0.45f, size.height * 0.45f),
            Offset(size.width * 0.85f, size.height * 0.82f),
            stroke,
            StrokeCap.Round,
        )
        drawLine(color, Offset(size.width * 0.64f, size.height * 0.66f), Offset(size.width * 0.78f, size.height * 0.55f), stroke, StrokeCap.Round)
    }
}

@Composable
fun PowerGlyph(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier.size(14.dp)) {
        val stroke = 1.4.dp.toPx()
        drawArc(
            color = color,
            startAngle = -55f,
            sweepAngle = 290f,
            useCenter = false,
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
        drawLine(
            color = color,
            start = Offset(size.width / 2f, 0f),
            end = Offset(size.width / 2f, size.height * 0.48f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun RecentGlyph(modifier: Modifier = Modifier, color: Color = Color(0xFF0A246A)) {
    Canvas(modifier.size(18.dp)) {
        val stroke = 1.dp.toPx()
        drawCircle(color, radius = size.minDimension * 0.4f, style = Stroke(stroke))
        drawLine(color, center, Offset(size.width * 0.5f, size.height * 0.28f), 1.2.dp.toPx(), StrokeCap.Round)
        drawLine(color, center, Offset(size.width * 0.7f, size.height * 0.52f), 1.2.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
fun CheckCircleGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier.size(18.dp)) {
        drawCircle(Color(0xFF3F9B32))
        drawCircle(Color(0xFF8ED37E), radius = size.minDimension * 0.38f, style = Stroke(1.dp.toPx()))
        val check = Path().apply {
            moveTo(size.width * 0.25f, size.height * 0.52f)
            lineTo(size.width * 0.43f, size.height * 0.70f)
            lineTo(size.width * 0.76f, size.height * 0.30f)
        }
        drawPath(check, Color.White, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun PrinterGlyph(modifier: Modifier = Modifier, color: Color = Color(0xFF0A246A)) {
    Canvas(modifier.size(18.dp)) {
        val stroke = 1.dp.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width * 0.25f, size.height * 0.12f),
            size = Size(size.width * 0.5f, size.height * 0.26f),
            cornerRadius = CornerRadius(1.dp.toPx()),
            style = Stroke(stroke),
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width * 0.12f, size.height * 0.38f),
            size = Size(size.width * 0.76f, size.height * 0.3f),
            cornerRadius = CornerRadius(2.dp.toPx()),
            style = Stroke(stroke),
        )
        drawRect(
            color = color,
            topLeft = Offset(size.width * 0.25f, size.height * 0.62f),
            size = Size(size.width * 0.5f, size.height * 0.26f),
            style = Stroke(stroke),
        )
        drawCircle(color, radius = size.width * 0.045f, center = Offset(size.width * 0.7f, size.height * 0.52f))
    }
}

/** Small XP-style landscape avatar for the Start panel header. */
@Composable
fun XpUserAvatar(avatarSize: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(avatarSize)) {
        drawRect(
            Brush.verticalGradient(
                listOf(Color(0xFFF3A63B), Color(0xFFF8D38A), Color(0xFF8FC9EE))
            )
        )
        drawCircle(
            color = Color(0xFFFFF0B8),
            radius = size.minDimension * 0.13f,
            center = Offset(size.width * 0.72f, size.height * 0.22f),
        )
        val hill = Path().apply {
            moveTo(0f, size.height * 0.58f)
            quadraticBezierTo(
                size.width * 0.28f,
                size.height * 0.40f,
                size.width * 0.55f,
                size.height * 0.58f,
            )
            quadraticBezierTo(
                size.width * 0.80f,
                size.height * 0.75f,
                size.width,
                size.height * 0.58f,
            )
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(
            hill,
            Brush.verticalGradient(listOf(Color(0xFF91C84A), Color(0xFF3F7B2B))),
        )
        drawRect(
            color = Color(0xFF2C5A9C),
            topLeft = Offset(0f, size.height * 0.91f),
            size = Size(size.width, size.height * 0.09f),
        )
    }
}
