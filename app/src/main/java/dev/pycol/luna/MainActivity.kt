package dev.pycol.luna

import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pycol.luna.data.DeskDocuments
import dev.pycol.luna.data.DeskItem
import dev.pycol.luna.data.DeskNetwork
import dev.pycol.luna.data.DeskTrash
import dev.pycol.luna.data.LunaSettings
import dev.pycol.luna.data.LunaStore
import dev.pycol.luna.data.withSlot
import dev.pycol.luna.ui.LauncherScreen
import dev.pycol.luna.ui.compactDesktop
import dev.pycol.luna.ui.defaultDesktop
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            val repo = remember { AppRepository(applicationContext) }
            val store = remember { LunaStore(applicationContext) }
            val scope = rememberCoroutineScope()
            val lunaState by store.state.collectAsStateWithLifecycle(initialValue = null)

            var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
            var appsLoaded by remember { mutableStateOf(false) }
            var isHome by remember { mutableStateOf(isDefaultHome()) }

            fun refreshApps() {
                scope.launch {
                    apps = repo.load()
                    appsLoaded = true
                }
            }

            val roleLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { isHome = isDefaultHome() }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_START) {
                        isHome = isDefaultHome()
                        refreshApps()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            DisposableEffect(repo) {
                val callback = object : LauncherApps.Callback() {
                    override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
                        refreshApps()
                    }

                    override fun onPackageAdded(packageName: String?, user: UserHandle?) {
                        refreshApps()
                    }

                    override fun onPackageChanged(packageName: String?, user: UserHandle?) {
                        refreshApps()
                    }

                    override fun onPackagesAvailable(
                        packageNames: Array<out String>?,
                        user: UserHandle?,
                        replacing: Boolean,
                    ) {
                        refreshApps()
                    }

                    override fun onPackagesUnavailable(
                        packageNames: Array<out String>?,
                        user: UserHandle?,
                        replacing: Boolean,
                    ) {
                        refreshApps()
                    }
                }
                repo.registerCallback(callback)
                onDispose { repo.unregisterCallback(callback) }
            }

            val state = lunaState
            LaunchedEffect(state?.desktopLoaded, appsLoaded, apps.size) {
                if (
                    state != null &&
                    !state.desktopLoaded &&
                    appsLoaded &&
                    apps.isNotEmpty()
                ) {
                    store.setDesktop(defaultDesktop(apps))
                }
            }

            // Recycle Bin, My Documents and Internet Connection are always present.
            LaunchedEffect(state?.desktopLoaded, state?.desktop) {
                val current = state ?: return@LaunchedEffect
                if (!current.desktopLoaded) return@LaunchedEffect

                var items = current.desktop
                var changed = false
                if (items.none { it is DeskTrash }) {
                    items = listOf(DeskTrash(0)) + items.map { it.withSlot(it.slot + 1) }
                    changed = true
                }

                val used = items.mapTo(mutableSetOf()) { it.slot }
                var next = (used.maxOrNull() ?: -1) + 1
                fun appendSpecial(item: DeskItem): DeskItem {
                    while (next in used) next++
                    used.add(next)
                    return item.withSlot(next)
                }

                if (items.none { it is DeskDocuments }) {
                    items = items + appendSpecial(DeskDocuments())
                    changed = true
                }
                if (items.none { it is DeskNetwork }) {
                    items = items + appendSpecial(DeskNetwork())
                    changed = true
                }
                // One-time cleanup of gaps left by the old free-drag grid.
                val compacted = compactDesktop(items)
                if (compacted != items) {
                    items = compacted
                    changed = true
                }
                if (changed) store.setDesktop(items)
            }

            LauncherScreen(
                apps = apps,
                appsLoaded = appsLoaded,
                desktop = state?.desktop.orEmpty(),
                desktopLoaded = state?.desktopLoaded == true,
                settings = state?.settings ?: LunaSettings(),
                isHome = isHome,
                onLaunch = repo::launch,
                onDesktopChange = { scope.launch { store.setDesktop(it) } },
                onSettingsChange = { scope.launch { store.setSettings(it) } },
                onRequestHome = {
                    if (!requestHomeRole()) roleLauncher.launch(homeSettingsIntent())
                },
                onAppInfo = repo::openAppInfo,
                onUninstall = repo::uninstall,
                onOpenCalendar = repo::openCalendar,
                onOpenFiles = repo::openFiles,
                onOpenDocuments = repo::openDocuments,
                onOpenNetwork = repo::openNetworkSettings,
                onOpenPictures = repo::openPictures,
                onOpenMusic = repo::openMusic,
                onOpenComputer = repo::openSystemSettings,
                onOpenDefaultApps = repo::openDefaultAppsSettings,
                onOpenPrinters = repo::openPrintSettings,
            )
        }
    }

    /** Returns true if a system role dialog was launched (Android 10+). */
    private fun requestHomeRole(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val roles = getSystemService(RoleManager::class.java) ?: return false
        if (!roles.isRoleAvailable(RoleManager.ROLE_HOME)) return false
        if (roles.isRoleHeld(RoleManager.ROLE_HOME)) return false
        startActivity(roles.createRequestRoleIntent(RoleManager.ROLE_HOME))
        return true
    }

    private fun homeSettingsIntent(): Intent =
        Intent(Settings.ACTION_HOME_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun isDefaultHome(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = packageManager.resolveActivity(
            intent,
            PackageManager.MATCH_DEFAULT_ONLY,
        )
        return resolved?.activityInfo?.packageName == packageName
    }
}
