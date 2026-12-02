package dev.pycol.luna.ui

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import dev.pycol.luna.AppEntry
import dev.pycol.luna.R
import dev.pycol.luna.data.DeskApp
import dev.pycol.luna.data.DeskDocuments
import dev.pycol.luna.data.DeskFolder
import dev.pycol.luna.data.DeskItem
import dev.pycol.luna.data.DeskNetwork
import dev.pycol.luna.data.DeskTrash
import dev.pycol.luna.data.IconSize
import dev.pycol.luna.data.LunaSettings
import dev.pycol.luna.data.WallpaperMode
import dev.pycol.luna.data.withSlot
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.roundToInt

val IconSize.iconDp: Dp
    get() = when (this) {
        IconSize.SMALL -> 40.dp
        IconSize.NORMAL -> 48.dp
        IconSize.LARGE -> 58.dp
    }

/** A persisted desktop item together with the live app data it needs. */
data class ResolvedDesk(
    val item: DeskItem,
    val label: String,
    val app: AppEntry?,
    val folderIcons: List<ImageBitmap>,
)

fun resolveDesktop(desktop: List<DeskItem>, apps: List<AppEntry>): List<ResolvedDesk> {
    val byKey = apps.associateBy { it.key }
    return desktop.sortedBy { it.slot }.map { item ->
        when (item) {
            is DeskApp -> {
                val app = byKey[item.key]
                ResolvedDesk(
                    item = item,
                    label = app?.label ?: item.packageName,
                    app = app,
                    folderIcons = emptyList(),
                )
            }

            is DeskFolder -> ResolvedDesk(
                item = item,
                label = item.name,
                app = null,
                folderIcons = item.apps.mapNotNull { byKey[it.key]?.icon }.take(4),
            )

            is DeskTrash -> ResolvedDesk(
                item = item,
                label = "Recycle Bin",
                app = null,
                folderIcons = emptyList(),
            )

            is DeskDocuments -> ResolvedDesk(
                item = item,
                label = "My Documents",
                app = null,
                folderIcons = emptyList(),
            )

            is DeskNetwork -> ResolvedDesk(
                item = item,
                label = "Internet Connection",
                app = null,
                folderIcons = emptyList(),
            )
        }
    }
}

private val DESKTOP_HINTS = listOf(
    "phone", "dialer", "messages", "sms", "camera", "browser", "chrome", "brave",
    "firefox", "internet", "contacts", "calendar", "mail", "email", "clock", "notes",
    "keep", "files", "gallery", "photos", "music", "settings",
)

/** First-run desktop: the handful of apps a person actually opens, XP-column order. */
fun defaultDesktop(apps: List<AppEntry>): List<DeskItem> {
    val picked = linkedSetOf<AppEntry>()
    for (hint in DESKTOP_HINTS) {
        if (picked.size >= 12) break
        val match = apps.firstOrNull { app ->
            picked.none { it.key == app.key } &&
                (app.label.contains(hint, ignoreCase = true) ||
                    app.packageName.contains(hint, ignoreCase = true))
        }
        if (match != null) picked += match
    }
    if (picked.size < 8) {
        for (app in apps) {
            if (picked.size >= 8) break
            if (picked.none { it.key == app.key }) picked += app
        }
    }
    return buildList {
        add(DeskTrash(0))
        add(DeskDocuments(1))
        add(DeskNetwork(2))
        picked.take(13).forEachIndexed { index, app ->
            add(DeskApp(app.packageName, app.className, slot = index + 3))
        }
    }
}

/* ------------------------------------------------------------------ launcher */

@Composable
fun LauncherScreen(
    apps: List<AppEntry>,
    appsLoaded: Boolean,
    desktop: List<DeskItem>,
    desktopLoaded: Boolean,
    settings: LunaSettings,
    isHome: Boolean,
    onLaunch: (AppEntry) -> Unit,
    onDesktopChange: (List<DeskItem>) -> Unit,
    onSettingsChange: (LunaSettings) -> Unit,
    onRequestHome: () -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (AppEntry) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenFiles: () -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenPictures: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenComputer: () -> Unit,
    onOpenDefaultApps: () -> Unit,
    onOpenPrinters: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val maxW = maxWidth

        var menuOpen by remember { mutableStateOf(false) }
        var openFolderId by remember { mutableStateOf<String?>(null) }
        var settingsOpen by remember { mutableStateOf(false) }
        var aboutOpen by remember { mutableStateOf(false) }
        var contextMenu by remember { mutableStateOf<ContextMenuState?>(null) }
        var renameFolder by remember { mutableStateOf<DeskFolder?>(null) }
        var renameText by remember { mutableStateOf("") }
        var folderPickerApp by remember { mutableStateOf<AppEntry?>(null) }
        var runOpen by remember { mutableStateOf(false) }
        var shutdownOpen by remember { mutableStateOf(false) }
        var minesweeperOpen by remember { mutableStateOf(false) }
        var showLoading by remember { mutableStateOf(true) }

        LaunchedEffect(appsLoaded, desktopLoaded) {
            if (appsLoaded && desktopLoaded) {
                delay(450)
                showLoading = false
            }
        }
        LaunchedEffect(Unit) {
            delay(4000)
            showLoading = false
        }

        // Optimistic copy so rapid rename + drag operations never write an older name back.
        var workingDesktop by remember { mutableStateOf(desktop) }
        LaunchedEffect(desktop) { workingDesktop = desktop }

        fun updateDesktop(items: List<DeskItem>) {
            workingDesktop = items
            onDesktopChange(items)
        }

        val resolved = remember(workingDesktop, apps) { resolveDesktop(workingDesktop, apps) }
        val openFolder = openFolderId?.let { id ->
            workingDesktop.filterIsInstance<DeskFolder>().firstOrNull { it.id == id }
        }

        val navBottom = WindowInsets.navigationBars
            .asPaddingValues()
            .calculateBottomPadding()
        val taskbarExtra = TASKBAR_HEIGHT + navBottom

        val customWallpaper = rememberUriImage(
            uri = settings.customWallpaperUri,
            enabled = settings.wallpaper == WallpaperMode.CUSTOM,
        )

        fun closeOverlays() {
            menuOpen = false
            openFolderId = null
            settingsOpen = false
            aboutOpen = false
            renameFolder = null
            contextMenu = null
            folderPickerApp = null
            runOpen = false
            shutdownOpen = false
            minesweeperOpen = false
        }

        fun launch(app: AppEntry) {
            closeOverlays()
            onLaunch(app)
        }

        fun openFiles() {
            closeOverlays()
            onOpenFiles()
        }

        fun openDocuments() {
            closeOverlays()
            onOpenDocuments()
        }

        fun openNetwork() {
            closeOverlays()
            onOpenNetwork()
        }

        fun openPictures() {
            closeOverlays()
            onOpenPictures()
        }

        fun openMusic() {
            closeOverlays()
            onOpenMusic()
        }

        fun openComputer() {
            closeOverlays()
            onOpenComputer()
        }

        fun openDefaultApps() {
            closeOverlays()
            onOpenDefaultApps()
        }

        fun openPrinters() {
            closeOverlays()
            onOpenPrinters()
        }

        fun showContext(target: MenuTarget, anchor: Offset) {
            contextMenu = ContextMenuState(target, anchor)
        }

        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    // Keep Display Properties open across the image picker.
                    menuOpen = false
                    openFolderId = null
                    contextMenu = null
                    renameFolder = null
                    aboutOpen = false
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        fun performDrop(fromSlot: Int, toSlot: Int) {
            if (fromSlot == toSlot) return
            val moving = workingDesktop.firstOrNull { it.slot == fromSlot } ?: return
            val target = workingDesktop.firstOrNull { it.slot == toSlot }

            if (target == null) {
                // Free placement in any empty grid cell.
                updateDesktop(
                    workingDesktop.map { if (it.key == moving.key) it.withSlot(toSlot) else it }
                )
                return
            }

            // App onto app -> new folder at the target cell.
            if (moving is DeskApp && target is DeskApp) {
                val folder = DeskFolder(
                    id = UUID.randomUUID().toString(),
                    name = "New Folder",
                    apps = listOf(target, moving),
                    slot = toSlot,
                )
                updateDesktop(
                    workingDesktop
                        .filterNot { it.key == moving.key || it.key == target.key } + folder
                )
                openFolderId = folder.id
                return
            }

            // App onto folder -> put it inside.
            if (moving is DeskApp && target is DeskFolder) {
                updateDesktop(
                    workingDesktop
                        .filterNot { it.key == moving.key }
                        .map {
                            if (it.key == target.key && target.apps.none { child -> child.key == moving.key }) {
                                target.copy(apps = target.apps + moving)
                            } else {
                                it
                            }
                        }
                )
                openFolderId = target.id
                return
            }

            // Folders, the Recycle Bin and other specials only move to empty cells.
            // We deliberately do not swap occupied cells: that made one drag move two icons.
        }

        fun firstFreeSlot(): Int {
            val used = workingDesktop.mapTo(mutableSetOf()) { it.slot }
            var slot = 0
            while (slot in used) slot++
            return slot
        }

        fun entriesFor(target: MenuTarget): List<MenuEntry> = when (target) {
            is MenuTarget.App -> buildList {
                val app = target.app
                add(MenuEntry("Open") { launch(app) })
                if (target.folderId != null) {
                    add(
                        MenuEntry("Remove from folder") {
                            updateDesktop(
                                workingDesktop.map { item ->
                                    if (item is DeskFolder && item.id == target.folderId) {
                                        item.copy(apps = item.apps.filterNot { it.key == app.key })
                                    } else {
                                        item
                                    }
                                }
                            )
                        }
                    )
                } else {
                    val pinned = isAppPinned(workingDesktop, app.key)
                    add(
                        MenuEntry(if (pinned) "Remove from desktop" else "Add to desktop") {
                            if (pinned) {
                                updateDesktop(withoutApp(workingDesktop, app.key))
                            } else {
                                updateDesktop(
                                    workingDesktop + DeskApp(
                                        app.packageName,
                                        app.className,
                                        slot = firstFreeSlot(),
                                    )
                                )
                            }
                        }
                    )
                }
                if (target.folderId == null) {
                    add(
                        MenuEntry("Move to folder…") {
                            folderPickerApp = app
                        }
                    )
                }
                add(
                    MenuEntry("App info", dividerBefore = true) {
                        onAppInfo(app.packageName)
                    }
                )
                if (!app.isSystem) {
                    add(
                        MenuEntry("Uninstall…", danger = true) {
                            onUninstall(app)
                        }
                    )
                }
            }

            is MenuTarget.Folder -> listOf(
                MenuEntry("Open") { openFolderId = target.folder.id },
                MenuEntry("Rename…") {
                    renameFolder = target.folder
                    renameText = target.folder.name
                },
                MenuEntry("Remove from desktop", danger = true, dividerBefore = true) {
                    updateDesktop(workingDesktop.filterNot { it.key == target.folder.key })
                    if (openFolderId == target.folder.id) openFolderId = null
                },
            )

            is MenuTarget.Missing -> buildList {
                val folderId = target.folderId
                if (folderId != null) {
                    add(
                        MenuEntry("Remove from folder") {
                            updateDesktop(
                                workingDesktop.map { item ->
                                    if (item is DeskFolder && item.id == folderId) {
                                        item.copy(apps = item.apps.filterNot { it.packageName == target.packageName })
                                    } else {
                                        item
                                    }
                                }
                            )
                        }
                    )
                } else {
                    add(
                        MenuEntry("Remove from desktop") {
                            updateDesktop(
                                workingDesktop.filterNot {
                                    it is DeskApp && it.packageName == target.packageName
                                }
                            )
                        }
                    )
                }
                add(MenuEntry("App info", dividerBefore = true) { onAppInfo(target.packageName) })
            }

            is MenuTarget.Trash -> listOf(
                MenuEntry("Open") { openFiles() },
            )

            is MenuTarget.Documents -> listOf(
                MenuEntry("Open") { openDocuments() },
            )

            is MenuTarget.Network -> listOf(
                MenuEntry("Open") { openNetwork() },
            )
        }

        BackHandler {
            when {
                shutdownOpen -> shutdownOpen = false
                runOpen -> runOpen = false
                minesweeperOpen -> minesweeperOpen = false
                folderPickerApp != null -> folderPickerApp = null
                contextMenu != null -> contextMenu = null
                renameFolder != null -> renameFolder = null
                settingsOpen -> settingsOpen = false
                aboutOpen -> aboutOpen = false
                openFolderId != null -> openFolderId = null
                menuOpen -> menuOpen = false
                else -> Unit
            }
        }

        WallpaperBackground(settings.wallpaper, customWallpaper)

        DesktopBoard(
            items = resolved,
            settings = settings,
            desktopLoaded = desktopLoaded,
            onLaunch = ::launch,
            onOpenFolder = { openFolderId = it.id },
            onOpenTrash = ::openFiles,
            onOpenDocuments = ::openDocuments,
            onOpenNetwork = ::openNetwork,
            onContext = ::showContext,
            onDrop = ::performDrop,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = TASKBAR_HEIGHT)
                .padding(horizontal = 4.dp, vertical = 6.dp),
        )

        Taskbar(
            menuOpen = menuOpen,
            onStart = {
                menuOpen = !menuOpen
                if (menuOpen) {
                    settingsOpen = false
                    aboutOpen = false
                    openFolderId = null
                }
            },
            onClockClick = onOpenCalendar,
            settings = settings,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        if (menuOpen) {
            Scrim(dim = Color(0x30000000)) { menuOpen = false }
            BoxWithConstraints(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 6.dp, bottom = taskbarExtra)
                    .imePadding()
                    .statusBarsPadding()
            ) {
                val h = minOf(520.dp, maxHeight - 8.dp).coerceAtLeast(300.dp)
                StartMenu(
                    apps = apps,
                    favorites = resolved,
                    appsLoaded = appsLoaded,
                    isHome = isHome,
                    width = minOf(344.dp, maxW - 16.dp),
                    height = h,
                    onLaunch = ::launch,
                    onOpenFolder = { openFolderId = it.id; menuOpen = false },
                    onOpenTrash = ::openFiles,
                    onOpenDocuments = ::openDocuments,
                    onOpenNetwork = ::openNetwork,
                    onContext = ::showContext,
                    onRequestHome = onRequestHome,
                    onOpenSettings = {
                        menuOpen = false
                        settingsOpen = true
                    },
                    onOpenAbout = {
                        menuOpen = false
                        aboutOpen = true
                    },
                    onOpenPictures = ::openPictures,
                    onOpenMusic = ::openMusic,
                    onOpenComputer = ::openComputer,
                    onOpenDefaultApps = ::openDefaultApps,
                    onOpenPrinters = ::openPrinters,
                    onOpenRun = {
                        menuOpen = false
                        runOpen = true
                    },
                    onLogOff = {
                        menuOpen = false
                    },
                    onTurnOff = {
                        menuOpen = false
                        shutdownOpen = true
                    },
                    onOpenMinesweeper = {
                        menuOpen = false
                        minesweeperOpen = true
                    },
                )
            }
        }

        if (openFolder != null) {
            Scrim(dim = Color(0x40000000)) { openFolderId = null }
            FolderWindow(
                folder = openFolder,
                apps = apps,
                showLabels = settings.showLabels,
                onLaunch = ::launch,
                onContext = { app, anchor ->
                    showContext(MenuTarget.App(app, folderId = openFolder.id), anchor)
                },
                onRename = {
                    renameFolder = it
                    renameText = it.name
                },
                onClose = { openFolderId = null },
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(minOf(360.dp, maxW - 20.dp))
                    .imePadding(),
            )
        }

        if (settingsOpen) {
            Scrim(dim = Color(0x40000000)) { settingsOpen = false }
            SettingsWindow(
                current = settings,
                onApply = onSettingsChange,
                onClose = { settingsOpen = false },
                onResetDesktop = { updateDesktop(defaultDesktop(apps)) },
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(minOf(370.dp, maxW - 18.dp)),
            )
        }

        if (aboutOpen) {
            Scrim(dim = Color(0x40000000)) { aboutOpen = false }
            AboutWindow(
                onClose = { aboutOpen = false },
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(minOf(330.dp, maxW - 24.dp)),
            )
        }

        if (renameFolder != null) {
            Scrim(dim = Color(0x50000000)) { renameFolder = null }
            RenameFolderWindow(
                value = renameText,
                onValueChange = { renameText = it },
                onCancel = { renameFolder = null },
                onConfirm = {
                    val folder = renameFolder
                    if (folder != null) {
                        val name = renameText.trim().ifBlank { "Folder" }
                        updateDesktop(
                            workingDesktop.map {
                                if (it is DeskFolder && it.id == folder.id) it.copy(name = name) else it
                            }
                        )
                    }
                    renameFolder = null
                },
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(minOf(320.dp, maxW - 28.dp))
                    .imePadding(),
            )
        }

        folderPickerApp?.let { app ->
            Scrim(dim = Color(0x50000000)) { folderPickerApp = null }
            FolderPickerWindow(
                app = app,
                folders = workingDesktop.filterIsInstance<DeskFolder>(),
                onPick = { folder ->
                    val cleaned = withoutApp(workingDesktop, app.key)
                    val updated = cleaned.map { item ->
                        if (item is DeskFolder && item.id == folder.id) {
                            item.copy(apps = item.apps + DeskApp(app.packageName, app.className))
                        } else {
                            item
                        }
                    }
                    updateDesktop(updated)
                    openFolderId = folder.id
                    folderPickerApp = null
                },
                onNewFolder = {
                    val appSlot = workingDesktop.firstOrNull { it.key == app.key }?.slot
                        ?: firstFreeSlot()
                    val cleaned = withoutApp(workingDesktop, app.key)
                    val folder = DeskFolder(
                        id = UUID.randomUUID().toString(),
                        name = "New Folder",
                        apps = listOf(DeskApp(app.packageName, app.className, slot = appSlot)),
                        slot = appSlot,
                    )
                    updateDesktop(cleaned + folder)
                    openFolderId = folder.id
                    folderPickerApp = null
                },
                onClose = { folderPickerApp = null },
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(minOf(320.dp, maxW - 24.dp)),
            )
        }

        if (runOpen) {
            Scrim(dim = Color(0x50000000)) { runOpen = false }
            RunWindow(
                onSubmit = { input ->
                    val needle = input.trim()
                    val match = if (needle.isEmpty()) {
                        null
                    } else {
                        apps.firstOrNull {
                            it.label.contains(needle, ignoreCase = true) ||
                                it.packageName.contains(needle, ignoreCase = true)
                        }
                    }
                    if (match != null) {
                        launch(match)
                        true
                    } else {
                        false
                    }
                },
                onClose = { runOpen = false },
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(minOf(360.dp, maxW - 20.dp))
                    .imePadding(),
            )
        }

        if (minesweeperOpen) {
            Scrim(dim = Color(0x60000000)) { minesweeperOpen = false }
            MinesweeperWindow(
                onClose = { minesweeperOpen = false },
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(minOf(320.dp, maxW - 20.dp)),
            )
        }

        contextMenu?.let { state ->
            XpContextMenu(
                anchor = state.anchor,
                entries = entriesFor(state.target),
                onDismiss = { contextMenu = null },
            )
        }

        if (shutdownOpen) {
            ShutdownScreen(onDismiss = { shutdownOpen = false })
        }

        if (showLoading) {
            LoadingScreen()
        }
    }
}

private data class ContextMenuState(val target: MenuTarget, val anchor: Offset)

@Composable
private fun LoadingScreen() {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.loading_xp),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
    }
}

@Composable
private fun ShutdownScreen(onDismiss: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp),
        ) {
            Text(
                text = "It is now safe to turn off",
                color = Color(0xFFFFB24D),
                fontSize = 19.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "your phone.",
                color = Color(0xFFFFB24D),
                fontSize = 19.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            Text(
                text = "Tap anywhere to return to Luna.",
                color = Color(0x99FFB24D),
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/* ----------------------------------------------------------------- wallpaper */

@Composable
private fun WallpaperBackground(mode: WallpaperMode, customWallpaper: ImageBitmap?) {
    Box(Modifier.fillMaxSize().background(Color(0xFF123C79))) {
        if (mode == WallpaperMode.CUSTOM && customWallpaper != null) {
            Image(
                bitmap = customWallpaper,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Image(
                painter = painterResource(R.drawable.wallpaper),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

/** Decodes a picked image at roughly half screen resolution. Works with persisted content URIs. */
@Composable
fun rememberUriImage(uri: String?, enabled: Boolean = true): ImageBitmap? {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, uri, enabled) {
        value = if (!enabled || uri.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val parsed = Uri.parse(uri)
                    val metrics = context.resources.displayMetrics
                    val targetW = (metrics.widthPixels / 2).coerceAtLeast(1)
                    val targetH = (metrics.heightPixels / 2).coerceAtLeast(1)

                    val decoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        ImageDecoder.decodeBitmap(
                            ImageDecoder.createSource(context.contentResolver, parsed)
                        ) { decoder, info, _ ->
                            if (info.size.width > 0 && info.size.height > 0) {
                                val scale = minOf(
                                    targetW.toFloat() / info.size.width,
                                    targetH.toFloat() / info.size.height,
                                    1f,
                                )
                                decoder.setTargetSize(
                                    (info.size.width * scale).toInt().coerceAtLeast(1),
                                    (info.size.height * scale).toInt().coerceAtLeast(1),
                                )
                            }
                        }
                    } else {
                        context.contentResolver.openInputStream(parsed)?.use {
                            BitmapFactory.decodeStream(it)
                        }
                    }
                    decoded?.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    return bitmap
}

/* -------------------------------------------------------------------- board */

@Composable
private fun DesktopBoard(
    items: List<ResolvedDesk>,
    settings: LunaSettings,
    desktopLoaded: Boolean,
    onLaunch: (AppEntry) -> Unit,
    onOpenFolder: (DeskFolder) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenNetwork: () -> Unit,
    onContext: (MenuTarget, Offset) -> Unit,
    onDrop: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val columns = (maxWidth / 96.dp).toInt().coerceIn(4, 6)
        val iconPx = with(density) { settings.iconSize.iconDp.toPx() }
        val cellHeight = settings.iconSize.iconDp + 52.dp
        val desiredCellHeight = with(density) { cellHeight.toPx() }
        val reservedForDots = with(density) { 16.dp.toPx() }
        val usableHeight = (constraints.maxHeight - reservedForDots).coerceAtLeast(1f)
        val rows = (usableHeight / desiredCellHeight).toInt().coerceAtLeast(3)
        val capacity = columns * rows
        val maxSlot = items.maxOfOrNull { it.item.slot } ?: -1
        val pageCount = maxOf(1, maxSlot / capacity + 1)
        val pagerState = rememberPagerState(pageCount = { pageCount })
        val scope = rememberCoroutineScope()

        LaunchedEffect(pageCount) {
            if (pagerState.currentPage >= pageCount) {
                pagerState.scrollToPage(pageCount - 1)
            }
        }

        Box(Modifier.fillMaxSize()) {
            if (items.isEmpty()) {
                Column(
                    Modifier.align(Alignment.Center).padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    LunaMark(54.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (desktopLoaded) {
                            "Your desktop is empty.\nOpen Start \u2192 All programs and long-press an app to pin it."
                        } else {
                            "Loading your desktop…"
                        },
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        textAlign = TextAlign.Center,
                        style = TextStyle(shadow = Shadow(Color(0xAA000000), Offset(1f, 1f), 3f)),
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.Top,
            ) { page ->
                DesktopPage(
                    items = items,
                    pageStart = page * capacity,
                    rows = rows,
                    columns = columns,
                    cellHeight = cellHeight,
                    iconPx = iconPx,
                    showLabels = settings.showLabels,
                    onLaunch = onLaunch,
                    onOpenFolder = onOpenFolder,
                    onOpenTrash = onOpenTrash,
                    onOpenDocuments = onOpenDocuments,
                    onOpenNetwork = onOpenNetwork,
                    onContext = onContext,
                    onDrop = onDrop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            if (pageCount > 1) {
                Row(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(pageCount) { index ->
                        val selected = pagerState.currentPage == index
                        Box(
                            Modifier
                                .size(if (selected) 7.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) Color.White.copy(alpha = 0.92f)
                                    else Color.White.copy(alpha = 0.4f)
                                )
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopPage(
    items: List<ResolvedDesk>,
    pageStart: Int,
    rows: Int,
    columns: Int,
    cellHeight: Dp,
    iconPx: Float,
    showLabels: Boolean,
    onLaunch: (AppEntry) -> Unit,
    onOpenFolder: (DeskFolder) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenNetwork: () -> Unit,
    onContext: (MenuTarget, Offset) -> Unit,
    onDrop: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pageItems = remember(items, pageStart, rows, columns) {
        items.filter { it.item.slot in pageStart until pageStart + rows * columns }
    }
    var pageOrigin by remember { mutableStateOf(Offset.Zero) }
    var dragSlot by remember { mutableStateOf<Int?>(null) }
    var dragOrigin by remember { mutableStateOf(Offset.Zero) }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }
    var hoverCell by remember { mutableStateOf<Int?>(null) }

    BoxWithConstraints(modifier.onGloballyPositioned { pageOrigin = it.boundsInRoot().topLeft }) {
        val density = LocalDensity.current
        val cellW = maxWidth / columns
        val cellH = cellHeight
        val cellWPx = with(density) { cellW.toPx() }
        val cellHPx = with(density) { cellH.toPx() }

        fun cellOffset(index: Int): Offset {
            val col = index / rows
            val row = index % rows
            return Offset(col * cellWPx, row * cellHPx)
        }

        fun cellAt(position: Offset): Int {
            val col = (position.x / cellWPx).toInt().coerceIn(0, columns - 1)
            val row = (position.y / cellHPx).toInt().coerceIn(0, rows - 1)
            return col * rows + row
        }

        fun openResolved(resolved: ResolvedDesk) {
            val app = resolved.app
            when {
                app != null -> onLaunch(app)
                resolved.item is DeskFolder -> onOpenFolder(resolved.item)
                resolved.item is DeskTrash -> onOpenTrash()
                resolved.item is DeskDocuments -> onOpenDocuments()
                resolved.item is DeskNetwork -> onOpenNetwork()
            }
        }

        Box(Modifier.fillMaxSize()) {
            val draggedCell = dragSlot?.let { it - pageStart }
            hoverCell?.takeIf { it != draggedCell }?.let { hover ->
                val topLeft = cellOffset(hover)
                Box(
                    Modifier
                        .offset {
                            IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt())
                        }
                        .size(cellW, cellH)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                )
            }

            pageItems.forEach { resolved ->
                val slot = resolved.item.slot
                val cell = (slot - pageStart).coerceIn(0, rows * columns - 1)
                val topLeft = cellOffset(cell)
                val lifted = dragSlot == slot
                key(resolved.item.key) {
                    DesktopCell(
                        resolved = resolved,
                        iconPx = iconPx,
                        showLabels = showLabels,
                        onTap = { openResolved(resolved) },
                        onLift = {
                            dragSlot = slot
                            dragOrigin = topLeft
                            dragDelta = Offset.Zero
                            hoverCell = cell
                        },
                        onDrag = { delta ->
                            dragDelta += delta
                            val center = dragOrigin + dragDelta + Offset(cellWPx / 2f, cellHPx * 0.42f)
                            hoverCell = cellAt(center)
                        },
                        onRelease = { committed ->
                            val hover = hoverCell
                            val toSlot = hover?.let { pageStart + it }
                            if (
                                committed &&
                                toSlot != null &&
                                toSlot != slot
                            ) {
                                onDrop(slot, toSlot)
                            } else {
                                onContext(
                                    menuTarget(resolved),
                                    pageOrigin + topLeft + Offset(cellWPx * 0.38f, cellHPx * 0.22f),
                                )
                            }
                            dragSlot = null
                            hoverCell = null
                        },
                        onCancel = {
                            dragSlot = null
                            hoverCell = null
                        },
                        modifier = Modifier
                            .offset { IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()) }
                            .size(cellW, cellH)
                            .zIndex(if (lifted) 1f else 0f)
                            .alpha(if (lifted) 0.25f else 1f),
                    )
                }
            }

            val ghostSlot = dragSlot
            if (ghostSlot != null) {
                pageItems.firstOrNull { it.item.slot == ghostSlot }?.let { resolved ->
                    DesktopCell(
                        resolved = resolved,
                        iconPx = iconPx,
                        showLabels = showLabels,
                        onTap = null,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (dragOrigin.x + dragDelta.x).roundToInt(),
                                    (dragOrigin.y + dragDelta.y).roundToInt(),
                                )
                            }
                            .size(cellW, cellH)
                            .zIndex(20f)
                            .graphicsLayer(
                                scaleX = 1.06f,
                                scaleY = 1.06f,
                                shadowElevation = with(density) { 10.dp.toPx() },
                            )
                            .alpha(0.94f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DesktopCell(
    resolved: ResolvedDesk,
    iconPx: Float,
    showLabels: Boolean,
    onTap: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onLift: (() -> Unit)? = null,
    onDrag: ((Offset) -> Unit)? = null,
    onRelease: ((Boolean) -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
) {
    val iconDp = with(LocalDensity.current) { iconPx.toDp() }
    var down by remember { mutableStateOf(false) }
    var canLift by remember { mutableStateOf(true) }
    var pressId by remember { mutableStateOf(0) }
    var lifted by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val longPressMillis = androidx.compose.ui.platform.LocalViewConfiguration.current
        .longPressTimeoutMillis

    LaunchedEffect(pressId) {
        if (pressId > 0) {
            delay(longPressMillis)
            if (down && canLift) {
                lifted = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLift?.invoke()
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            if (lifted) onCancel?.invoke()
        }
    }

    val gestureModifier = if (onTap != null) {
        Modifier.pointerInput(resolved.item.key) {
            awaitEachGesture {
                val downChange = awaitFirstDown(requireUnconsumed = false)
                downChange.consume()
                lifted = false
                down = true
                canLift = true
                pressId++
                var total = Offset.Zero
                var handled = false
                var moved = false
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == downChange.id } ?: break
                        if (change.changedToUpIgnoreConsumed()) {
                            change.consume()
                            handled = true
                            if (lifted) {
                                onRelease?.invoke(total.getDistance() > 8.dp.toPx())
                            } else if (!moved) {
                                onTap.invoke()
                            }
                            break
                        }
                        val delta = change.positionChange()
                        total += delta
                        // Own the gesture from the start; the pager must not steal an icon touch.
                        change.consume()
                        if (!lifted && total.getDistance() > viewConfiguration.touchSlop) {
                            moved = true
                            canLift = false
                        }
                        if (lifted && delta != Offset.Zero) {
                            onDrag?.invoke(delta)
                        }
                    }
                } finally {
                    down = false
                    canLift = false
                    val wasLifted = lifted
                    lifted = false
                    if (wasLifted && !handled) onCancel?.invoke()
                }
            }
        }
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .then(gestureModifier)
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (showLabels) Arrangement.Top else Arrangement.Center,
    ) {
        Box(
            Modifier
                .height(iconDp + 8.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            when (resolved.item) {
                is DeskFolder -> FolderIcon(size = iconDp)

                is DeskApp -> {
                    val app = resolved.app
                    if (app != null) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = app.label,
                            modifier = Modifier.size(iconDp),
                            contentScale = ContentScale.Fit,
                        )
                    } else {
                        MissingAppIcon(iconDp)
                    }
                }

                is DeskTrash -> TrashIcon(iconDp)

                is DeskDocuments -> Image(
                    painter = painterResource(R.drawable.ic_xp_documents),
                    contentDescription = "My Documents",
                    modifier = Modifier.size(iconDp),
                    contentScale = ContentScale.Fit,
                )

                is DeskNetwork -> Image(
                    painter = painterResource(R.drawable.ic_xp_network),
                    contentDescription = "Internet Connection",
                    modifier = Modifier.size(iconDp),
                    contentScale = ContentScale.Fit,
                )
            }
        }
        if (showLabels) {
            Text(
                text = resolved.label,
                color = Color.White,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    shadow = Shadow(Color(0xFF000000), Offset(1f, 1f), 2f),
                ),
            )
        }
    }
}

/* ----------------------------------------------------------------- helpers */

private fun menuTarget(resolved: ResolvedDesk): MenuTarget = when (val item = resolved.item) {
    is DeskApp -> resolved.app?.let { MenuTarget.App(it) } ?: MenuTarget.Missing(item.packageName)
    is DeskFolder -> MenuTarget.Folder(item)
    is DeskTrash -> MenuTarget.Trash
    is DeskDocuments -> MenuTarget.Documents
    is DeskNetwork -> MenuTarget.Network
}

private fun isAppPinned(items: List<DeskItem>, key: String): Boolean = items.any { item ->
    (item is DeskApp && item.key == key) ||
        (item is DeskFolder && item.apps.any { it.key == key })
}

private fun withoutApp(items: List<DeskItem>, key: String): List<DeskItem> = items.map { item ->
    when (item) {
        is DeskApp -> item
        is DeskFolder -> item.copy(apps = item.apps.filterNot { it.key == key })
        is DeskTrash -> item
        is DeskDocuments -> item
        is DeskNetwork -> item
    }
}.filterNot { it is DeskApp && it.key == key }

/* ------------------------------------------------------------------ scrim */

@Composable
private fun Scrim(dim: Color = Color(0x40000000), onDismiss: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(dim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
    )
}

/* --------------------------------------------------------------- folder window */

@Composable
private fun FolderWindow(
    folder: DeskFolder,
    apps: List<AppEntry>,
    showLabels: Boolean,
    onLaunch: (AppEntry) -> Unit,
    onContext: (AppEntry, Offset) -> Unit,
    onRename: (DeskFolder) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val map = remember(apps) { apps.associateBy { it.key } }
    val children = remember(folder, map) { folder.apps.mapNotNull { map[it.key] } }

    XpWindow(
        title = folder.name,
        onClose = onClose,
        modifier = modifier,
        titleIcon = { FolderOpenIcon(16.dp) },
        titleActions = {
            Box(
                Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .clickable { onRename(folder) }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "Rename",
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 9.sp,
                )
            }
        },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(286.dp)
                .padding(6.dp)
        ) {
            if (children.isEmpty()) {
                Column(
                    Modifier.align(Alignment.Center).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    FolderIcon(46.dp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "This folder is empty.",
                        color = Xp.menuMuted,
                        fontSize = 11.sp,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(children, key = { it.key }) { app ->
                        FolderAppCell(
                            app = app,
                            showLabel = showLabels,
                            onLaunch = { onLaunch(app) },
                            onContext = onContext,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderAppCell(
    app: AppEntry,
    showLabel: Boolean,
    onLaunch: () -> Unit,
    onContext: (AppEntry, Offset) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    var topLeft by remember { mutableStateOf(Offset.Zero) }
    Column(
        Modifier
            .fillMaxWidth()
            .height(88.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (pressed) Xp.highlight.copy(alpha = 0.12f) else Color.Transparent)
            .onGloballyPositioned { topLeft = it.boundsInRoot().topLeft }
            .pointerInput(app.key) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        try {
                            tryAwaitRelease()
                        } finally {
                            pressed = false
                        }
                    },
                    onTap = { onLaunch() },
                    onLongPress = { offset -> onContext(app, topLeft + offset) },
                )
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = app.label,
            modifier = Modifier.size(36.dp),
            contentScale = ContentScale.Fit,
        )
        if (showLabel) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = app.label,
                color = if (pressed) Xp.highlight else Color(0xFF1A1A1A),
                fontSize = 9.sp,
                lineHeight = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
