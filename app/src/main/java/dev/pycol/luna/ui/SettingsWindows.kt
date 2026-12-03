package dev.pycol.luna.ui

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.pycol.luna.R
import dev.pycol.luna.AppEntry
import dev.pycol.luna.applyXpLockWallpaper
import dev.pycol.luna.data.DeskFolder
import dev.pycol.luna.data.IconSize
import dev.pycol.luna.data.LunaSettings
import dev.pycol.luna.data.WallpaperMode

private val IconSize.label: String
    get() = when (this) {
        IconSize.SMALL -> "Small"
        IconSize.NORMAL -> "Normal"
        IconSize.LARGE -> "Large"
    }

private val IconSize.preview: androidx.compose.ui.unit.Dp
    get() = when (this) {
        IconSize.SMALL -> 14.dp
        IconSize.NORMAL -> 18.dp
        IconSize.LARGE -> 22.dp
    }

@Composable
fun SettingsWindow(
    current: LunaSettings,
    onApply: (LunaSettings) -> Unit,
    onClose: () -> Unit,
    onResetDesktop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember { mutableStateOf(current) }
    var confirmReset by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            draft = draft.copy(
                wallpaper = WallpaperMode.CUSTOM,
                customWallpaperUri = uri.toString(),
            )
        }
    }

    val customPreview = rememberUriImage(
        uri = draft.customWallpaperUri,
        enabled = draft.customWallpaperUri != null,
    )
    val chooseImage = { pickImage.launch(arrayOf("image/*")) }

    XpWindow(
        title = "Display Properties",
        onClose = onClose,
        modifier = modifier,
        bodyColor = Xp.windowBody,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
        ) {
            SectionLabel("Desktop background")
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WallpaperChoice(
                    label = "Bliss",
                    selected = draft.wallpaper == WallpaperMode.BLISS,
                    onClick = { draft = draft.copy(wallpaper = WallpaperMode.BLISS) },
                ) {
                    Image(
                        painter = painterResource(R.drawable.wallpaper),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
                WallpaperChoice(
                    label = "Custom image",
                    selected = draft.wallpaper == WallpaperMode.CUSTOM,
                    onClick = {
                        if (draft.customWallpaperUri == null) chooseImage()
                        else draft = draft.copy(wallpaper = WallpaperMode.CUSTOM)
                    },
                ) {
                    if (customPreview != null) {
                        Image(
                            bitmap = customPreview,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF2B5EA8), Color(0xFF102D5E))
                                    )
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "CHOOSE IMAGE",
                                color = Color(0xFFBFD6FF),
                                fontSize = 9.sp,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(5.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Choose image…",
                    color = Color(0xFF0A47A8),
                    fontSize = 10.sp,
                    modifier = Modifier
                        .clickable { chooseImage() }
                        .padding(vertical = 2.dp),
                )
                if (draft.customWallpaperUri != null) {
                    Text(
                        text = "Remove",
                        color = Color(0xFF7A3A00),
                        fontSize = 10.sp,
                        modifier = Modifier
                            .clickable {
                                draft = draft.copy(
                                    wallpaper = WallpaperMode.BLISS,
                                    customWallpaperUri = null,
                                )
                            }
                            .padding(vertical = 2.dp),
                    )
                }
            }
            if (draft.wallpaper == WallpaperMode.CUSTOM && draft.customWallpaperUri == null) {
                Text(
                    text = "No image selected yet.",
                    color = Color(0xFF7A3A00),
                    fontSize = 9.sp,
                    lineHeight = 12.sp,
                )
            }

            Spacer(Modifier.height(12.dp))
            HorizontalRule(color = Color(0xFFC9C4B4))
            Spacer(Modifier.height(10.dp))
            SectionLabel("Lock screen")
            Spacer(Modifier.height(6.dp))
            XpButton(
                text = "Use XP logon screen",
                onClick = {
                    val ok = applyXpLockWallpaper(context)
                    Toast.makeText(
                        context,
                        if (ok) "Lock screen wallpaper updated"
                        else "Couldn't update lock screen wallpaper",
                        Toast.LENGTH_SHORT,
                    ).show()
                },
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Uses the supplied XP logon artwork for the Android lock screen.",
                color = Color(0xFF5B5B5B),
                fontSize = 9.sp,
                lineHeight = 12.sp,
            )

            Spacer(Modifier.height(12.dp))
            HorizontalRule(color = Color(0xFFC9C4B4))
            Spacer(Modifier.height(10.dp))
            SectionLabel("Desktop icons")

            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                IconSize.entries.forEach { size ->
                    IconSizeChoice(
                        size = size,
                        selected = draft.iconSize == size,
                        onClick = { draft = draft.copy(iconSize = size) },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            XpCheckbox(
                checked = draft.showLabels,
                onCheckedChange = { draft = draft.copy(showLabels = it) },
                label = "Show icon labels",
            )

            Spacer(Modifier.height(12.dp))
            HorizontalRule(color = Color(0xFFC9C4B4))
            Spacer(Modifier.height(10.dp))
            SectionLabel("Taskbar")

            XpCheckbox(
                checked = draft.use24HourClock,
                onCheckedChange = { draft = draft.copy(use24HourClock = it) },
                label = "Use 24-hour clock",
            )

            Spacer(Modifier.height(14.dp))
            HorizontalRule(color = Color(0xFFC9C4B4))
            Spacer(Modifier.height(10.dp))

            if (confirmReset) {
                Text(
                    text = "Replace your desktop with the default icons? Folders will be removed.",
                    color = Xp.windowText,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    XpButton("Restore") {
                        onResetDesktop()
                        confirmReset = false
                    }
                    XpButton("Keep my layout") { confirmReset = false }
                }
            } else {
                XpButton("Restore default desktop") { confirmReset = true }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                XpButton("OK", primary = true) {
                    onApply(draft)
                    onClose()
                }
                XpButton("Cancel", onClick = onClose)
                XpButton("Apply") { onApply(draft) }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = Color(0xFF0A246A),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun WallpaperChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(126.dp, 72.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) Xp.highlight else Color(0xFF7A7A70),
                )
                .clickable(onClick = onClick)
                .padding(2.dp),
        ) {
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(1.dp))) {
                content()
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = Xp.windowText,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun IconSizeChoice(
    size: IconSize,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .heightIn(min = 30.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(
                if (selected) {
                    Brush.verticalGradient(listOf(Color(0xFF4C8BF5), Color(0xFF2C63C8)))
                } else {
                    Brush.verticalGradient(listOf(Xp.buttonFaceTop, Xp.buttonFaceBottom))
                }
            )
            .border(
                1.dp,
                if (selected) Color(0xFF0A246A) else Xp.buttonBorder,
                RoundedCornerShape(3.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            Modifier
                .size(size.preview)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) Color(0xFFCFE0FF) else Color(0xFF7C93B5))
        )
        Text(
            text = size.label,
            color = if (selected) Color.White else Color(0xFF101010),
            fontSize = 10.sp,
        )
    }
}

/* ---------------------------------------------------------------------- about */

@Composable
fun AboutWindow(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    XpWindow(
        title = "About Luna",
        onClose = onClose,
        modifier = modifier,
        bodyColor = Xp.windowBody,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LunaMark(66.dp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Luna",
                color = Color(0xFF0A246A),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Version $LUNA_VERSION",
                color = Color(0xFF5B5B5B),
                fontSize = 10.sp,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "A free, XP-inspired home screen.",
                color = Xp.windowText,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "No ads. No limits. No telemetry.",
                color = Color(0xFF4A5A72),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Not affiliated with Microsoft.",
                color = Color(0xFF777777),
                fontSize = 9.sp,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Bliss wallpaper © Microsoft / Charles O'Rear.",
                color = Color(0xFF777777),
                fontSize = 9.sp,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "XP icon artwork © Microsoft.",
                color = Color(0xFF777777),
                fontSize = 9.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            XpButton("Nice", onClick = onClose, primary = true)
            Spacer(Modifier.height(12.dp))
            Text(
                text = "It is now safe to use your phone.",
                color = Color(0xFF6A6A6A),
                fontSize = 9.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/* ---------------------------------------------------------------- rename dialog */

@Composable
fun RenameFolderWindow(
    value: String,
    onValueChange: (String) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    XpWindow(
        title = "Rename folder",
        onClose = onCancel,
        modifier = modifier,
        bodyColor = Xp.windowBody,
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text("Folder name:", color = Xp.windowText, fontSize = 11.sp)
            Spacer(Modifier.height(5.dp))
            XpTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = "Folder",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onConfirm() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
            ) {
                XpButton("OK", onClick = onConfirm, primary = true)
                XpButton("Cancel", onClick = onCancel)
            }
        }
    }
}

/* -------------------------------------------------------------------- run box */
@Composable
fun RunWindow(
    onSubmit: (String) -> Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var value by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    fun submit() {
        if (onSubmit(value)) onClose() else failed = true
    }

    XpWindow(
        title = "Run",
        onClose = onClose,
        modifier = modifier,
        bodyColor = Xp.windowBody,
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RunGlyph(Modifier.size(24.dp), Color(0xFF0A246A))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Type the name of a program, folder, document, " +
                        "or Internet resource, and Luna will open it for you.",
                    color = Xp.windowText,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Open:", color = Xp.windowText, fontSize = 11.sp)
                Spacer(Modifier.width(6.dp))
                XpTextField(
                    value = value,
                    onValueChange = {
                        value = it
                        failed = false
                    },
                    placeholder = "program or package name",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                )
            }
            if (failed) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "Luna can't find that program. Try its name or package.",
                    color = Color(0xFF9B1B1B),
                    fontSize = 9.sp,
                    lineHeight = 12.sp,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
            ) {
                XpButton("OK", onClick = { submit() }, primary = true)
                XpButton("Cancel", onClick = onClose)
            }
        }
    }
}

/* ----------------------------------------------------------- move to folder */

@Composable
fun FolderPickerWindow(
    app: AppEntry,
    folders: List<DeskFolder>,
    onPick: (DeskFolder) -> Unit,
    onNewFolder: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    XpWindow(
        title = "Move to Folder",
        onClose = onClose,
        modifier = modifier,
        bodyColor = Xp.windowBody,
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Move \u201c${app.label}\u201d to:",
                    color = Xp.windowText,
                    fontSize = 11.sp,
                )
            }
            Spacer(Modifier.height(8.dp))

            if (folders.isEmpty()) {
                Text(
                    text = "No folders yet. Create one below.",
                    color = Color(0xFF5B5B5B),
                    fontSize = 10.sp,
                )
            } else {
                LazyColumn(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 176.dp)
                        .background(Color.White)
                        .border(1.dp, Color(0xFF7F9DB9)),
                ) {
                    items(folders, key = { it.id }) { folder ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 34.dp)
                                .clickable { onPick(folder) }
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FolderIcon(24.dp)
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = folder.name,
                                color = Xp.windowText,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${folder.apps.size}",
                                color = Color(0xFF777777),
                                fontSize = 9.sp,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                XpButton("New Folder", onClick = onNewFolder)
                XpButton("Cancel", onClick = onClose)
            }
        }
    }
}

/* --------------------------------------------------------------- add to folder */

@Composable
fun FolderAddAppsWindow(
    folderName: String,
    apps: List<AppEntry>,
    onAdd: (List<AppEntry>) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }

    XpWindow(
        title = "Add to Folder",
        onClose = onClose,
        modifier = modifier,
        bodyColor = Xp.windowBody,
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text(
                text = "Select apps to add to \u201c$folderName\u201d:",
                color = Xp.windowText,
                fontSize = 11.sp,
            )
            Spacer(Modifier.height(8.dp))

            if (apps.isEmpty()) {
                Text(
                    text = "Every app is already in this folder.",
                    color = Color(0xFF5B5B5B),
                    fontSize = 10.sp,
                )
            } else {
                LazyColumn(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 248.dp)
                        .background(Color.White)
                        .border(1.dp, Color(0xFF7F9DB9)),
                ) {
                    items(apps, key = { it.key }) { app ->
                        val checked = app.key in selected
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 38.dp)
                                .clickable {
                                    selected = if (checked) {
                                        selected - app.key
                                    } else {
                                        selected + app.key
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(14.dp)
                                    .background(if (checked) Xp.highlight else Color.White)
                                    .border(1.dp, Color(0xFF7F9DB9)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (checked) {
                                    Text(
                                        text = "\u2713",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        lineHeight = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = app.label,
                                color = Xp.windowText,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${selected.size} selected",
                    color = Color(0xFF5B5B5B),
                    fontSize = 9.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    XpButton(
                        text = "Add",
                        primary = true,
                        enabled = selected.isNotEmpty(),
                        onClick = {
                            onAdd(apps.filter { it.key in selected })
                        },
                    )
                    XpButton("Cancel", onClick = onClose)
                }
            }
        }
    }
}
