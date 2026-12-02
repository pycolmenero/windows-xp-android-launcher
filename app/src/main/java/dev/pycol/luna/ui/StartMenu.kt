package dev.pycol.luna.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.pycol.luna.AppEntry
import dev.pycol.luna.data.DeskDocuments
import dev.pycol.luna.data.DeskFolder
import dev.pycol.luna.data.DeskNetwork
import dev.pycol.luna.data.DeskTrash

private enum class StartView { FAVORITES, ALL }

@Composable
fun StartMenu(
    apps: List<AppEntry>,
    favorites: List<ResolvedDesk>,
    appsLoaded: Boolean,
    isHome: Boolean,
    width: Dp,
    height: Dp,
    onLaunch: (AppEntry) -> Unit,
    onOpenFolder: (DeskFolder) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenNetwork: () -> Unit,
    onContext: (MenuTarget, Offset) -> Unit,
    onRequestHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var view by remember { mutableStateOf(StartView.FAVORITES) }
    var query by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current

    val isSearching = query.isNotBlank()
    val searchResults = remember(apps, query) {
        if (!isSearching) emptyList()
        else apps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }
    val showAllApps = view == StartView.ALL || isSearching
    val listedApps = if (isSearching) searchResults else apps

    Column(
        modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(topEnd = 8.dp))
            .background(Xp.menuBody)
            .border(1.dp, Xp.menuBorder, RoundedCornerShape(topEnd = 8.dp))
    ) {
        MenuHeader(isHome = isHome)
        HorizontalRule(color = Color(0xFF0A246A))

        Row(Modifier.weight(1f)) {
            SideRail()

            Column(Modifier.weight(1f)) {
                SearchBox(
                    query = query,
                    onQueryChange = {
                        query = it
                        if (it.isNotBlank()) view = StartView.ALL
                    },
                    focused = searchFocused,
                    onFocusChanged = { searchFocused = it },
                    onGo = {
                        searchResults.firstOrNull()?.let {
                            keyboard?.hide()
                            onLaunch(it)
                        }
                    },
                )
                HorizontalRule()
                Tabs(
                    view = view,
                    isSearching = isSearching,
                    resultCount = searchResults.size,
                    onViewChange = {
                        query = ""
                        view = it
                    },
                )
                HorizontalRule()

                Box(Modifier.weight(1f)) {
                    when {
                        !appsLoaded -> LoadingPane()
                        isSearching -> AppList(
                            apps = searchResults,
                            emptyMessage = "No programs match \u201c$query\u201d.",
                            onLaunch = onLaunch,
                            onContext = onContext,
                        )

                        showAllApps -> AppList(
                            apps = listedApps,
                            emptyMessage = "No programs found.",
                            onLaunch = onLaunch,
                            onContext = onContext,
                        )

                        else -> FavoritesPane(
                            favorites = favorites,
                            onLaunch = onLaunch,
                            onOpenFolder = onOpenFolder,
                            onOpenTrash = onOpenTrash,
                            onOpenDocuments = onOpenDocuments,
                            onOpenNetwork = onOpenNetwork,
                            onContext = onContext,
                        )
                    }
                }

                if (!isHome) {
                    HomeBanner(onClick = onRequestHome)
                }
            }
        }

        HorizontalRule(color = Color(0xFF0A246A))
        MenuFooter(
            version = LUNA_VERSION,
            onOpenSettings = onOpenSettings,
            onOpenAbout = onOpenAbout,
        )
    }
}

/* --------------------------------------------------------------------- header */

@Composable
private fun MenuHeader(isHome: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(58.dp)
            .background(
                Brush.verticalGradient(
                    listOf(Xp.menuHeaderTop, Xp.menuHeaderBottom)
                )
            )
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LunaMark(42.dp)
        Spacer(Modifier.width(9.dp))
        Column {
            Text(
                text = "Luna",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(
                    shadow = androidx.compose.ui.graphics.Shadow(Color(0x88000000), Offset(1f, 1f), 1f)
                ),
            )
            Text(
                text = if (isHome) "Your desktop" else "Almost home",
                color = Color(0xFFCFE0FF),
                fontSize = 10.sp,
            )
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = "start",
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 16.sp,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Bold,
            style = TextStyle(
                shadow = androidx.compose.ui.graphics.Shadow(Color(0x88000000), Offset(1f, 1f), 1f)
            ),
        )
    }
}

@Composable
private fun SideRail() {
    Box(
        modifier = Modifier
            .width(26.dp)
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    listOf(Xp.menuHeaderTop, Color(0xFF2A6BD0), Color(0xFF16418C))
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Luna",
            color = Color(0xFFBFD6FF),
            fontSize = 14.sp,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .widthIn(min = 90.dp)
                .rotate(-90f),
        )
    }
}

/* --------------------------------------------------------------------- search */

@Composable
private fun SearchBox(
    query: String,
    onQueryChange: (String) -> Unit,
    focused: Boolean,
    onFocusChanged: (Boolean) -> Unit,
    onGo: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFF0F3F8))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .height(29.dp)
                .background(Color.White)
                .border(
                    1.dp,
                    if (focused) Color(0xFF316AC5) else Color(0xFF7F9DB9),
                )
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchGlyph()
            Spacer(Modifier.width(5.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = Color(0xFF101010), fontSize = 12.sp),
                cursorBrush = SolidColor(Color(0xFF0A246A)),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onGo() }),
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { onFocusChanged(it.isFocused) },
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search programs",
                                color = Color(0xFF858585),
                                fontSize = 11.sp,
                            )
                        }
                        inner()
                    }
                },
            )
            if (query.isNotEmpty()) {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("×", color = Color(0xFF6A6A6A), fontSize = 14.sp)
                }
            }
        }
    }
}

/* ----------------------------------------------------------------------- tabs */

@Composable
private fun Tabs(
    view: StartView,
    isSearching: Boolean,
    resultCount: Int,
    onViewChange: (StartView) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(29.dp)
            .background(Color(0xFFE7EBF2))
            .padding(start = 5.dp, end = 5.dp, top = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (isSearching) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (resultCount == 1) "1 result" else "$resultCount results",
                    color = Xp.menuMuted,
                    fontSize = 10.sp,
                )
            }
        } else {
            StartTab(
                label = "Favorites",
                selected = view == StartView.FAVORITES,
                modifier = Modifier.weight(1f),
            ) { onViewChange(StartView.FAVORITES) }
            StartTab(
                label = "All programs",
                selected = view == StartView.ALL,
                modifier = Modifier.weight(1f),
            ) { onViewChange(StartView.ALL) }
        }
    }
}

@Composable
private fun StartTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
            .background(if (selected) Xp.menuBody else Color(0xFFD3DAE6))
            .border(
                1.dp,
                if (selected) Color(0xFF8DA9D6) else Color(0xFFB5BECB),
                RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) Xp.menuText else Xp.menuMuted,
        )
    }
}

/* ----------------------------------------------------------------- app lists */

@Composable
private fun AppList(
    apps: List<AppEntry>,
    emptyMessage: String,
    onLaunch: (AppEntry) -> Unit,
    onContext: (MenuTarget, Offset) -> Unit,
) {
    if (apps.isEmpty()) {
        EmptyPane(emptyMessage)
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 3.dp),
    ) {
        items(apps, key = { it.key }) { app ->
            MenuAppRow(
                app = app,
                onLaunch = { onLaunch(app) },
                onLongPress = { anchor -> onContext(MenuTarget.App(app), anchor) },
            )
        }
    }
}

@Composable
private fun FavoritesPane(
    favorites: List<ResolvedDesk>,
    onLaunch: (AppEntry) -> Unit,
    onOpenFolder: (DeskFolder) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenNetwork: () -> Unit,
    onContext: (MenuTarget, Offset) -> Unit,
) {
    if (favorites.isEmpty()) {
        EmptyPane(
            "Nothing pinned yet.\nOpen All programs and long-press an app\n" +
                "to add it to your desktop.",
        )
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 3.dp),
    ) {
        items(favorites, key = { it.item.key }) { favorite ->
            FavoriteRow(
                favorite = favorite,
                onLaunch = onLaunch,
                onOpenFolder = onOpenFolder,
                onOpenTrash = onOpenTrash,
                onOpenDocuments = onOpenDocuments,
                onOpenNetwork = onOpenNetwork,
                onContext = onContext,
            )
        }
    }
}

@Composable
private fun MenuAppRow(
    app: AppEntry,
    onLaunch: () -> Unit,
    onLongPress: (Offset) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    var topLeft by remember { mutableStateOf(Offset.Zero) }
    MenuRowShell(
        pressed = pressed,
        modifier = Modifier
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
                    onLongPress = { offset -> onLongPress(topLeft + offset) },
                )
            },
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = app.label,
            modifier = Modifier.size(26.dp),
        )
        Text(
            text = app.label,
            color = if (pressed) Color.White else Xp.menuText,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FavoriteRow(
    favorite: ResolvedDesk,
    onLaunch: (AppEntry) -> Unit,
    onOpenFolder: (DeskFolder) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenNetwork: () -> Unit,
    onContext: (MenuTarget, Offset) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    var topLeft by remember { mutableStateOf(Offset.Zero) }

    val folder = favorite.item as? DeskFolder
    val trash = favorite.item is DeskTrash
    val documents = favorite.item is DeskDocuments
    val network = favorite.item is DeskNetwork
    val missingApp = favorite.item as? dev.pycol.luna.data.DeskApp
    val target = when {
        favorite.app != null -> MenuTarget.App(favorite.app)
        folder != null -> MenuTarget.Folder(folder)
        trash -> MenuTarget.Trash
        documents -> MenuTarget.Documents
        network -> MenuTarget.Network
        missingApp != null -> MenuTarget.Missing(missingApp.packageName)
        else -> MenuTarget.Missing("")
    }

    MenuRowShell(
        pressed = pressed,
        modifier = Modifier
            .onGloballyPositioned { topLeft = it.boundsInRoot().topLeft }
            .pointerInput(favorite.item.key) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        try {
                            tryAwaitRelease()
                        } finally {
                            pressed = false
                        }
                    },
                    onTap = {
                        val app = favorite.app
                        when {
                            app != null -> onLaunch(app)
                            folder != null -> onOpenFolder(folder)
                            trash -> onOpenTrash()
                            documents -> onOpenDocuments()
                            network -> onOpenNetwork()
                        }
                    },
                    onLongPress = { offset -> onContext(target, topLeft + offset) },
                )
            },
    ) {
        when {
            folder != null -> FolderIcon(size = 26.dp)

            trash -> TrashIcon(26.dp)

            documents -> DocumentsIcon(26.dp)

            network -> NetworkIcon(26.dp)

            favorite.app != null -> Image(
                bitmap = favorite.app.icon,
                contentDescription = favorite.label,
                modifier = Modifier.size(26.dp),
            )

            else -> MissingAppIcon(26.dp)
        }
        Text(
            text = favorite.label,
            color = if (pressed) Color.White else Xp.menuText,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (folder != null) {
            Text(
                text = "${folder.apps.size}",
                color = if (pressed) Color(0xFFD7E6FF) else Color(0xFF8A94A3),
                fontSize = 9.sp,
                modifier = Modifier.padding(end = 4.dp),
            )
        }
    }
}

@Composable
private fun MenuRowShell(
    pressed: Boolean,
    modifier: Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp)
            .background(if (pressed) Xp.highlight else Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        content = content,
    )
}

@Composable
private fun EmptyPane(message: String) {
    Box(Modifier.fillMaxSize().padding(18.dp), contentAlignment = Alignment.Center) {
        Text(
            text = message,
            color = Xp.menuMuted,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun LoadingPane() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Loading programs…", color = Xp.menuMuted, fontSize = 11.sp)
    }
}

/* --------------------------------------------------------------------- footer */

@Composable
private fun HomeBanner(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFC857), Color(0xFFE9A21E))
                )
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Set Luna as your home screen",
            color = Color(0xFF4A3000),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.weight(1f))
        ChevronGlyph(color = Color(0xFF4A3000))
    }
}

@Composable
private fun MenuFooter(
    version: String,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(36.dp)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF3F8CF3), Color(0xFF1941A5))
                )
            )
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FooterButton("Display", { m, c -> SlidersGlyph(m, c) }, onOpenSettings)
        FooterButton("About", { m, c -> InfoGlyph(m, c) }, onOpenAbout)
        Spacer(Modifier.weight(1f))
        Text(
            text = "Luna $version",
            color = Color(0xFFCFE0FF),
            fontSize = 9.sp,
            modifier = Modifier.clickable(onClick = onOpenAbout).padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun FooterButton(
    label: String,
    icon: @Composable (Modifier, Color) -> Unit,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        Modifier
            .heightIn(min = 26.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (pressed) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        icon(Modifier, Color.White)
        Text(label, color = Color.White, fontSize = 10.sp)
    }
}
