package dev.pycol.luna

/**
 * Apps whose launcher entry uses folder artwork from the XP icon pack. They group with
 * real folders on the desktop, ahead of ordinary apps.
 */
internal val FOLDER_ICON_PACKAGES = setOf(
    "org.fossify.gallery",
    "com.metrolist.music",
)

/**
 * Apps with custom XP labels and/or artwork (no folder icon). They group after folders but
 * before stock/default apps.
 */
internal val REBRANDED_PACKAGES = setOf(
    "com.android.settings",
    "com.anthropic.claude",
    "com.whatsapp",
    "ch.protonmail.android",
    "com.google.android.keep",
    "com.mediatek.camera",
    "org.fossify.contacts",
)

/** Apps that stay available in All programs but should not be pinned by default. */
internal val NO_DESKTOP_PACKAGES = setOf(
    "com.brave.browser",
)
