package dev.pycol.luna.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.lunaDataStore: DataStore<Preferences> by preferencesDataStore(name = "luna")

/* ---------------------------------------------------------------- desktop model */

sealed interface DeskItem {
    val key: String
    val slot: Int
}

data class DeskApp(
    val packageName: String,
    val className: String,
    override val slot: Int = 0,
) : DeskItem {
    override val key: String get() = "app:$packageName/$className"
}

data class DeskFolder(
    val id: String,
    val name: String,
    val apps: List<DeskApp>,
    override val slot: Int = 0,
) : DeskItem {
    override val key: String get() = "folder:$id"
}

/** The desktop Recycle Bin. Opens the system file manager for now. */
data class DeskTrash(override val slot: Int = 0) : DeskItem {
    override val key: String get() = "special:trash"
}

/** XP "My Documents" shortcut. Opens the file manager for now. */
data class DeskDocuments(override val slot: Int = 0) : DeskItem {
    override val key: String get() = "special:documents"
}

/** XP "Internet Connection" shortcut. Opens Wi-Fi/data settings. */
data class DeskNetwork(override val slot: Int = 0) : DeskItem {
    override val key: String get() = "special:network"
}

fun DeskItem.withSlot(slot: Int): DeskItem = when (this) {
    is DeskApp -> copy(slot = slot)
    is DeskFolder -> copy(slot = slot)
    is DeskTrash -> copy(slot = slot)
    is DeskDocuments -> copy(slot = slot)
    is DeskNetwork -> copy(slot = slot)
}

fun appKey(packageName: String, className: String) = "app:$packageName/$className"

/* --------------------------------------------------------------------- settings */

enum class WallpaperMode { BLISS, CUSTOM }

enum class IconSize { SMALL, NORMAL, LARGE }

data class LunaSettings(
    val wallpaper: WallpaperMode = WallpaperMode.BLISS,
    val customWallpaperUri: String? = null,
    val iconSize: IconSize = IconSize.NORMAL,
    val showLabels: Boolean = true,
    val use24HourClock: Boolean = true,
)

data class LunaState(
    val desktopLoaded: Boolean = false,
    val desktop: List<DeskItem> = emptyList(),
    val settings: LunaSettings = LunaSettings(),
)

/* ------------------------------------------------------------------------ store */

class LunaStore(context: Context) {

    private val dataStore = context.applicationContext.lunaDataStore

    val state: Flow<LunaState> = dataStore.data.map { prefs ->
        LunaState(
            desktopLoaded = prefs.contains(Keys.DESKTOP),
            desktop = prefs[Keys.DESKTOP]?.let(::decodeDesktop).orEmpty(),
            settings = LunaSettings(
                wallpaper = prefs[Keys.WALLPAPER]
                    ?.let { runCatching { WallpaperMode.valueOf(it) }.getOrNull() }
                    ?: WallpaperMode.BLISS,
                customWallpaperUri = prefs[Keys.WALLPAPER_URI]?.takeIf { it.isNotBlank() },
                iconSize = prefs[Keys.ICON_SIZE]
                    ?.let { runCatching { IconSize.valueOf(it) }.getOrNull() }
                    ?: IconSize.NORMAL,
                showLabels = prefs[Keys.SHOW_LABELS] ?: true,
                use24HourClock = prefs[Keys.CLOCK_24H] ?: true,
            ),
        )
    }

    suspend fun setDesktop(items: List<DeskItem>) {
        val encoded = encodeDesktop(items)
        dataStore.edit { it[Keys.DESKTOP] = encoded }
    }

    suspend fun setSettings(settings: LunaSettings) {
        dataStore.edit { prefs ->
            prefs[Keys.WALLPAPER] = settings.wallpaper.name
            if (settings.customWallpaperUri != null) {
                prefs[Keys.WALLPAPER_URI] = settings.customWallpaperUri
            } else {
                prefs.remove(Keys.WALLPAPER_URI)
            }
            prefs[Keys.ICON_SIZE] = settings.iconSize.name
            prefs[Keys.SHOW_LABELS] = settings.showLabels
            prefs[Keys.CLOCK_24H] = settings.use24HourClock
        }
    }

    private object Keys {
        val DESKTOP = stringPreferencesKey("desktop_v1")
        val WALLPAPER = stringPreferencesKey("wallpaper")
        val WALLPAPER_URI = stringPreferencesKey("wallpaper_uri")
        val ICON_SIZE = stringPreferencesKey("icon_size")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val CLOCK_24H = booleanPreferencesKey("clock_24h")
    }

    private companion object {

        fun encodeDesktop(items: List<DeskItem>): String {
            val array = JSONArray()
            items.forEach { item ->
                val obj = JSONObject()
                obj.put("slot", item.slot)
                when (item) {
                    is DeskApp -> {
                        obj.put("type", "app")
                        obj.put("pkg", item.packageName)
                        obj.put("cls", item.className)
                    }

                    is DeskFolder -> {
                        obj.put("type", "folder")
                        obj.put("id", item.id)
                        obj.put("name", item.name)
                        val apps = JSONArray()
                        item.apps.forEach { app ->
                            apps.put(
                                JSONObject()
                                    .put("pkg", app.packageName)
                                    .put("cls", app.className)
                            )
                        }
                        obj.put("apps", apps)
                    }

                    is DeskTrash -> {
                        obj.put("type", "trash")
                    }

                    is DeskDocuments -> {
                        obj.put("type", "documents")
                    }

                    is DeskNetwork -> {
                        obj.put("type", "network")
                    }
                }
                array.put(obj)
            }
            return array.toString()
        }

        fun decodeDesktop(raw: String): List<DeskItem> = runCatching {
            val array = JSONArray(raw)
            val parsed = buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val requestedSlot = obj.optInt("slot", -1)
                    when (obj.optString("type")) {
                        "app" -> readApp(obj, requestedSlot)?.let { add(it) }

                        "folder" -> {
                            val apps = obj.optJSONArray("apps") ?: JSONArray()
                            val children = buildList {
                                for (j in 0 until apps.length()) {
                                    val child = apps.optJSONObject(j) ?: continue
                                    readApp(child)?.let { add(it) }
                                }
                            }
                            add(
                                DeskFolder(
                                    id = obj.optString("id").ifBlank {
                                        UUID.randomUUID().toString()
                                    },
                                    name = obj.optString("name").ifBlank { "Folder" },
                                    apps = children,
                                    slot = requestedSlot,
                                )
                            )
                        }

                        "trash" -> add(DeskTrash(slot = requestedSlot))

                        "documents" -> add(DeskDocuments(slot = requestedSlot))

                        "network" -> add(DeskNetwork(slot = requestedSlot))
                    }
                }
            }
            normalizeSlots(parsed)
        }.getOrDefault(emptyList())

        fun readApp(obj: JSONObject, slot: Int = 0): DeskApp? {
            val pkg = obj.optString("pkg")
            val cls = obj.optString("cls")
            if (pkg.isBlank() || cls.isBlank()) return null
            return DeskApp(pkg, cls, slot)
        }

        /** Old layouts have no slots; duplicate/missing slots are packed into free cells. */
        fun normalizeSlots(items: List<DeskItem>): List<DeskItem> {
            val used = mutableSetOf<Int>()
            var next = 0
            return items.map { item ->
                val requested = item.slot
                val slot = if (requested >= 0 && used.add(requested)) {
                    requested
                } else {
                    while (next in used) next++
                    used.add(next)
                    next
                }
                item.withSlot(slot)
            }
        }
    }
}
