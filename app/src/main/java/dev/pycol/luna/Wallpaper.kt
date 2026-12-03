package dev.pycol.luna

import android.app.WallpaperManager
import android.content.Context
import android.graphics.BitmapFactory

/** Sets the bundled XP logon screen as the Android lock-screen wallpaper. */
fun applyXpLockWallpaper(context: Context): Boolean {
    val bitmap = runCatching {
        BitmapFactory.decodeResource(context.resources, R.drawable.lock_xp_logon)
    }.getOrNull() ?: return false

    return runCatching {
        WallpaperManager.getInstance(context)
            .setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
    }.isSuccess
}
