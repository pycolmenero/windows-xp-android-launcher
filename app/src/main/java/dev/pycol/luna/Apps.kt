package dev.pycol.luna

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Process
import android.provider.DocumentsContract
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppEntry(
    val label: String,
    val packageName: String,
    val className: String,
    val icon: ImageBitmap,
    val isSystem: Boolean = false,
) {
    val key: String get() = "app:$packageName/$className"
    val component: ComponentName get() = ComponentName(packageName, className)
}

/** Everything that can be launched, via the launcher-blessed API (no QUERY_ALL_PACKAGES). */
class AppRepository(private val context: Context) {

    private val launcherApps: LauncherApps? =
        context.getSystemService(LauncherApps::class.java)

    suspend fun load(): List<AppEntry> = withContext(Dispatchers.IO) {
        val launcher = launcherApps ?: return@withContext emptyList()
        val user = Process.myUserHandle()
        val density = context.resources.displayMetrics.densityDpi
        val fallback = ColorDrawable(Color.rgb(0x3A, 0x6E, 0xA5))
            .toBitmap(ICON_PX, ICON_PX)
            .asImageBitmap()

        launcher.getActivityList(null, user)
            .asSequence()
            .filter { it.componentName.packageName != context.packageName }
            .map { info ->
                val pkg = info.componentName.packageName
                val rawLabel = info.label?.toString()?.trim().orEmpty().ifBlank { pkg }
                val isSettings = pkg == "com.android.settings"
                val isBrave = pkg == "com.brave.browser"
                val isWhatsApp = pkg == "com.whatsapp"
                val isMail = pkg == "ch.protonmail.android"
                val isKeep = pkg == "com.google.android.keep"
                val isGallery = pkg == "org.fossify.gallery"
                val isMetrolist = pkg == "com.metrolist.music"
                val isCamera = rawLabel.equals("Camera", ignoreCase = true)
                val isContacts = rawLabel.equals("Contacts", ignoreCase = true)

                val overrideRes = when {
                    isSettings -> R.drawable.ic_xp_settings
                    isBrave -> R.drawable.ic_xp_ie
                    isWhatsApp -> R.drawable.ic_xp_messenger
                    isMail -> R.drawable.ic_xp_mail
                    isKeep -> R.drawable.ic_xp_notepad
                    isGallery -> R.drawable.ic_xp_gallery
                    isMetrolist -> R.drawable.ic_xp_music
                    isCamera -> R.drawable.ic_xp_camera
                    isContacts -> R.drawable.ic_xp_contacts
                    else -> 0
                }
                val icon = overrideRes.takeIf { it != 0 }?.let(::pngIcon)
                    ?: runCatching {
                        info.getBadgedIcon(density)
                            .toBitmap(ICON_PX, ICON_PX)
                            .asImageBitmap()
                    }.getOrDefault(fallback)

                AppEntry(
                    label = when {
                        isSettings -> "Settings"
                        isBrave -> "Internet Explorer"
                        isWhatsApp -> "Windows Messenger"
                        isMail -> "Mail"
                        isKeep -> "Notepad"
                        else -> rawLabel
                    },
                    packageName = pkg,
                    className = info.componentName.className,
                    icon = icon,
                    isSystem = runCatching {
                        (info.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    }.getOrDefault(false),
                )
            }
            .distinctBy { it.key }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun launch(app: AppEntry) {
        val launcher = launcherApps ?: return
        runCatching {
            launcher.startMainActivity(app.component, Process.myUserHandle(), null, null)
        }
    }

    fun registerCallback(callback: LauncherApps.Callback) {
        runCatching { launcherApps?.registerCallback(callback) }
    }

    fun unregisterCallback(callback: LauncherApps.Callback) {
        runCatching { launcherApps?.unregisterCallback(callback) }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openCalendar() {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_APP_CALENDAR)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isFailure) {
            launchAppMatching("calendar")
        }
    }

    fun openFiles() {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_APP_FILES)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isFailure) {
            launchAppMatching("file")
        }
    }

    /** "My Documents" shortcut: open the primary Documents folder in Files. */
    fun openDocuments() {
        val folder = DocumentsContract.buildDocumentUri(
            "com.android.externalstorage.documents",
            "primary:Documents",
        )
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(folder, DocumentsContract.Document.MIME_TYPE_DIR)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (runCatching { context.startActivity(intent) }.isFailure) {
            openFiles()
        }
    }

    fun openPictures() {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_APP_GALLERY)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isFailure) {
            launchAppMatching("gallery", "photo")
        }
    }

    fun openMusic() {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_APP_MUSIC)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isFailure) {
            launchAppMatching("music", "metrolist")
        }
    }

    fun openSystemSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openDefaultAppsSettings() {
        val intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isFailure) {
            openSystemSettings()
        }
    }

    fun openPrintSettings() {
        val intent = Intent(Settings.ACTION_PRINT_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isFailure) {
            openSystemSettings()
        }
    }

    /** XP-style Internet Connection: opens Wi-Fi & mobile-data settings. */
    fun openNetworkSettings() {
        val wireless = Intent(Settings.ACTION_WIRELESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(wireless) }.isFailure) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_WIFI_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    /** Fallback for devices whose file manager/calendar doesn't declare the app category. */
    private fun launchAppMatching(vararg hints: String): Boolean {
        val launcher = launcherApps ?: return false
        val user = Process.myUserHandle()
        val match = runCatching {
            launcher.getActivityList(null, user).firstOrNull { info ->
                val label = info.label?.toString()?.lowercase().orEmpty()
                val pkg = info.componentName.packageName.lowercase()
                hints.any { hint ->
                    label.contains(hint) || pkg.contains(hint) || label.contains("${hint}s")
                }
            }
        }.getOrNull() ?: return false
        return runCatching {
            launcher.startMainActivity(match.componentName, user, null, null)
        }.isSuccess
    }

    fun uninstall(app: AppEntry) {
        val intent = Intent(
            Intent.ACTION_DELETE,
            Uri.fromParts("package", app.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private fun pngIcon(resId: Int): ImageBitmap? =
        runCatching {
            context.getDrawable(resId)?.toBitmap(ICON_PX, ICON_PX)?.asImageBitmap()
        }.getOrNull()

    private companion object {
        const val ICON_PX = 128
    }
}
