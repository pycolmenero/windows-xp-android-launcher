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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.pycol.luna.AppEntry
import dev.pycol.luna.R
import dev.pycol.luna.data.DeskApp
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
    onOpenPictures: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenComputer: () -> Unit,
    onOpenDefaultApps: () -> Unit,
    onOpenPrinters: () -> Unit,
    onOpenRun: () -> Unit,
    onLogOff: () -> Unit,
    onTurnOff: () -> Unit,
    onOpenMinesweeper: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var view by remember { mutableStateOf(StartView.FAVORITES) }
    var query by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchFocusTick by remember { mutableStateOf(0) }
    val searchFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(searchFocusTick) {
        if (searchFocusTick > 0) {
            searchFocus.requestFocus()
            keyboard?.show()
        }
    }

    val isSearching = query.isNotBlank()
    val searchResults = remember(apps, query) {
        if (!isSearching) emptyList()
        else apps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }
    val featuredInternet = remember(apps) {
        apps.firstOrNull { it.packageName == "com.anthropic.claude" }
    }
    val featuredMail = remember(apps) {
        apps.firstOrNull { it.packageName == "ch.protonmail.android" }
    }
    val quickFavorites = remember(favorites, featuredInternet, featuredMail) {
        favorites.filter {
            (it.app != null || it.item is DeskFolder) &&
                it.item.key != featuredInternet?.key &&
                it.item.key != featuredMail?.key
        }
    }
    val showFeatured = view == StartView.FAVORITES && !isSearching && !searchVisible
    val showSearch = searchVisible || isSearching

    val focusSearch: () -> Unit = {
        searchVisible = true
        view = StartView.ALL
        query = ""
        searchFocusTick++
        Unit
    }

    Column(
        modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
            .background(Xp.menuBody)
            .border(1.dp, Xp.menuBorder, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
    ) {
        MenuHeader()
        HorizontalRule(color = Xp.menuBorder)

        Row(Modifier.weight(1f)) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                if (showSearch) {
                    SearchBox(
                        query = query,
                        onQueryChange = { query = it },
                        focused = searchFocused,
                        onFocusChanged = { searchFocused = it },
                        onGo = {
                            searchResults.firstOrNull()?.let {
                                keyboard?.hide()
                                onLaunch(it)
                            }
                        },
                        focusRequester = searchFocus,
                    )
                    HorizontalRule()
                }

                if (showFeatured) {
                    featuredInternet?.let { app ->
                        FeaturedRow(
                            label = "Internet",
                            subtitle = app.label,
                            app = app,
                            onLaunch = onLaunch,
                        )
                    }
                    featuredMail?.let { app ->
                        FeaturedRow(
                            label = "E-mail",
                            subtitle = app.label,
                            app = app,
                            onLaunch = onLaunch,
                        )
                    }
                    HorizontalRule()
                }

                Box(Modifier.weight(1f)) {
                    when {
                        !appsLoaded -> LoadingPane()

                        isSearching -> AppList(
                            apps = searchResults,
                            emptyMessage = "No programs match \u201c$query\u201d.",
                            onLaunch = onLaunch,
                            onContext = onContext,
                        )

                        view == StartView.ALL -> AppList(
                            apps = apps,
                            emptyMessage = "No programs found.",
                            onLaunch = onLaunch,
                            onContext = onContext,
                        )

                        else -> FavoritesPane(
                            favorites = quickFavorites,
                            onLaunch = onLaunch,
                            onOpenFolder = onOpenFolder,
                            onOpenTrash = onOpenTrash,
                            onOpenDocuments = onOpenDocuments,
                            onOpenNetwork = onOpenNetwork,
                            onContext = onContext,
                        )
                    }
                }

                if (!isSearching) {
                    HorizontalRule()
                    GameRow(onClick = onOpenMinesweeper)
                    HorizontalRule()
                    ViewSwitchRow(
                        view = view,
                        onViewChange = {
                            view = it
                            query = ""
                            searchVisible = false
                        },
                    )
                }
            }

            Box(Modifier.width(1.dp).fillMaxHeight().background(Xp.menuBorder))

            PlacesPane(
                onOpenDocuments = onOpenDocuments,
                onOpenPictures = onOpenPictures,
                onOpenMusic = onOpenMusic,
                onOpenComputer = onOpenComputer,
                onOpenDefaultApps = onOpenDefaultApps,
                onOpenPrinters = onOpenPrinters,
                onOpenSettings = onOpenSettings,
                onOpenNetwork = onOpenNetwork,
                onOpenAbout = onOpenAbout,
                onSearch = focusSearch,
                onOpenRun = onOpenRun,
                onOpenRecentPrograms = {
                    view = StartView.ALL
                    query = ""
                    searchVisible = false
                },
                modifier = Modifier.width(160.dp).fillMaxHeight(),
            )
        }

        if (!isHome) {
            HomeBanner(onClick = onRequestHome)
        }

        HorizontalRule(color = Xp.menuBorder)
        MenuFooter(
            onLogOff = onLogOff,
            onTurnOff = onTurnOff,
        )
    }
}

/* --------------------------------------------------------------------- header */

@Composable
private fun MenuHeader() {
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .background(
                Brush.verticalGradient(
                    listOf(Xp.menuHeaderTop, Xp.menuHeaderBottom)
                )
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .background(Color.White)
                .border(1.dp, Color(0x99FFFFFF), RoundedCornerShape(1.dp))
                .padding(2.dp),
            contentAlignment = Alignment.Center,
        ) {
            XpUserAvatar(40.dp)
        }
        Spacer(Modifier.width(9.dp))
        Text(
            text = "acolme",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(
                shadow = androidx.compose.ui.graphics.Shadow(Color(0x88000000), Offset(1f, 1f), 1f)
            ),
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
    focusRequester: FocusRequester,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFF0F3F8))
            .padding(horizontal = 5.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .height(28.dp)
                .background(Color.White)
                .border(
                    1.dp,
                    if (focused) Color(0xFF316AC5) else Color(0xFF7F9DB9),
                )
                .padding(horizontal = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchGlyph()
            Spacer(Modifier.width(4.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = Color(0xFF101010), fontSize = 11.sp),
                cursorBrush = SolidColor(Color(0xFF0A246A)),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onGo() }),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .onFocusChanged { onFocusChanged(it.isFocused) },
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search programs",
                                color = Color(0xFF858585),
                                fontSize = 10.sp,
                            )
                        }
                        inner()
                    }
                },
            )
            if (query.isNotEmpty()) {
                Box(
                    Modifier
                        .size(17.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("×", color = Color(0xFF6A6A6A), fontSize = 13.sp)
                }
            }
        }
    }
}

/* ----------------------------------------------------------------- view switch */

@Composable
private fun GameRow(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .height(31.dp)
            .background(if (pressed) Xp.highlight else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        XpAssetIcon(R.drawable.ic_xp_menu_minesweeper, null, 22.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Minesweeper",
            color = if (pressed) Color.White else Xp.menuText,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun ViewSwitchRow(view: StartView, onViewChange: (StartView) -> Unit) {    val toAll = view == StartView.FAVORITES
    Row(
        Modifier
            .fillMaxWidth()
            .height(31.dp)
            .clickable { onViewChange(if (toAll) StartView.ALL else StartView.FAVORITES) }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(if (toAll) Color(0xFF2E9E2E) else Color(0xFF2F63C8))
                .border(1.dp, Color(0x66000000), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            ChevronGlyph(Modifier.size(8.dp), Color.White, pointsRight = toAll)
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (toAll) "All Programs" else "Favorites",
            color = Xp.menuText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/* ----------------------------------------------------------------- app lists */

@Composable
private fun FeaturedRow(
    label: String,
    subtitle: String,
    app: AppEntry,
    onLaunch: (AppEntry) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(if (pressed) Xp.highlight else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null) { onLaunch(app) }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = app.label,
            modifier = Modifier.size(28.dp),
            contentScale = ContentScale.Fit,
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = label,
                color = if (pressed) Color.White else Xp.menuText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = if (pressed) Color(0xFFD7E6FF) else Xp.menuMuted,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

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
        contentPadding = PaddingValues(vertical = 2.dp),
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
            "Nothing pinned yet.\nUse All Programs below to add apps\n" +
                "to your desktop.",
        )
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 2.dp),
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
            modifier = Modifier.size(25.dp),
        )
        Text(
            text = app.label,
            color = if (pressed) Color.White else Xp.menuText,
            fontSize = 12.sp,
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
    val missingApp = favorite.item as? DeskApp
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
            folder != null -> FolderIcon(size = 25.dp)

            trash -> TrashIcon(25.dp)

            documents -> DocumentsIcon(25.dp)

            network -> NetworkIcon(25.dp)

            favorite.app != null -> Image(
                bitmap = favorite.app.icon,
                contentDescription = favorite.label,
                modifier = Modifier.size(25.dp),
            )

            else -> MissingAppIcon(25.dp)
        }
        Text(
            text = favorite.label,
            color = if (pressed) Color.White else Xp.menuText,
            fontSize = 12.sp,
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
            .heightIn(min = 36.dp)
            .background(if (pressed) Xp.highlight else Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
private fun EmptyPane(message: String) {
    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        Text(
            text = message,
            color = Xp.menuMuted,
            fontSize = 10.5.sp,
            lineHeight = 15.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LoadingPane() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Loading programs…", color = Xp.menuMuted, fontSize = 11.sp)
    }
}

/* ------------------------------------------------------------------- places */

@Composable
private fun PlacesPane(
    onOpenDocuments: () -> Unit,
    onOpenPictures: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenComputer: () -> Unit,
    onOpenDefaultApps: () -> Unit,
    onOpenPrinters: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenAbout: () -> Unit,
    onSearch: () -> Unit,
    onOpenRun: () -> Unit,
    onOpenRecentPrograms: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFDCEBFC), Color(0xFFC3D9F4))
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
    ) {
        PlaceRow("My Documents", onOpenDocuments) {
            XpAssetIcon(R.drawable.ic_xp_menu_documents, null, 18.dp)
        }
        PlaceRow("My Recent Programs", onOpenRecentPrograms, trailingArrow = true) {
            XpAssetIcon(R.drawable.ic_xp_menu_recent, null, 18.dp)
        }
        PlaceRow("My Pictures", onOpenPictures) {
            XpAssetIcon(R.drawable.ic_xp_menu_pictures, null, 18.dp)
        }
        PlaceRow("My Music", onOpenMusic) {
            XpAssetIcon(R.drawable.ic_xp_menu_music, null, 18.dp)
        }
        PlaceRow("My Computer", onOpenComputer) {
            XpAssetIcon(R.drawable.ic_xp_menu_computer, null, 18.dp)
        }

        PlaceSeparator()

        PlaceRow("Control Panel", onOpenSettings) {
            XpAssetIcon(R.drawable.ic_xp_menu_control_panel, null, 18.dp)
        }
        PlaceRow("Set Program Access and Defaults", onOpenDefaultApps) {
            XpAssetIcon(R.drawable.ic_xp_menu_default_programs, null, 18.dp)
        }
        PlaceRow("Connect To", onOpenNetwork, trailingArrow = true) {
            XpAssetIcon(R.drawable.ic_xp_menu_network, null, 18.dp)
        }
        PlaceRow("Printers and Faxes", onOpenPrinters) {
            XpAssetIcon(R.drawable.ic_xp_menu_printers, null, 18.dp)
        }

        PlaceSeparator()

        PlaceRow("Help and Support", onOpenAbout) {
            XpAssetIcon(R.drawable.ic_xp_menu_help, null, 18.dp)
        }
        PlaceRow("Search", onSearch) {
            XpAssetIcon(R.drawable.ic_xp_menu_search, null, 18.dp)
        }
        PlaceRow("Run…", onOpenRun) {
            XpAssetIcon(R.drawable.ic_xp_menu_run, null, 18.dp)
        }
    }
}

@Composable
private fun PlaceRow(
    label: String,
    onClick: () -> Unit,
    trailingArrow: Boolean = false,
    icon: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 30.dp)
            .background(if (pressed) Xp.highlight else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            icon()
        }
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = if (pressed) Color.White else Color(0xFF0A246A),
            fontSize = 10.sp,
            lineHeight = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailingArrow) {
            ChevronGlyph(
                modifier = Modifier.size(6.dp),
                color = if (pressed) Color.White else Color(0xFF0A246A),
                pointsRight = true,
            )
        }
    }
}

@Composable
private fun PlaceSeparator() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 3.dp)
            .height(1.dp)
            .background(Color(0xFFB3C7E2))
    )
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
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Set Luna as your home screen",
            color = Color(0xFF4A3000),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.weight(1f))
        ChevronGlyph(color = Color(0xFF4A3000))
    }
}

@Composable
private fun MenuFooter(
    onLogOff: () -> Unit,
    onTurnOff: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF3F8CF3), Color(0xFF1941A5))
                )
            )
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End,
    ) {
        FooterAction(
            label = "Log Off",
            icon = {
                XpAssetIcon(R.drawable.ic_xp_menu_logoff, null, 20.dp)
            },
            onClick = onLogOff,
        )
        Spacer(Modifier.width(5.dp))
        FooterAction(
            label = "Turn Off",
            icon = {
                XpAssetIcon(R.drawable.ic_xp_menu_power, null, 20.dp)
            },
            onClick = onTurnOff,
        )
    }
}

@Composable
private fun FooterIcon(content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(20.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFA64B), Color(0xFFE86A00))
                )
            )
            .border(1.dp, Color(0xFFA94A00), RoundedCornerShape(3.dp)),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun FooterAction(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        Modifier
            .heightIn(min = 28.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (pressed) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        icon()
        Text(label, color = Color.White, fontSize = 10.5.sp, maxLines = 1)
    }
}
