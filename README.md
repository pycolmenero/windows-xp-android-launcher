# XP Launcher ("Luna") — Handoff

A from-scratch, free, XP-style Android home screen. This file is the full state of the
project so a fresh session can continue without the old chat history.

- **Project path:** `~/acolme/projects/XP`
- **Package / app label:** `dev.pycol.luna` / **Luna** (internal codename; still called "Luna" in UI)
- **Version:** `0.3.0` (versionCode 3)
- **Build status:** `./gradlew assembleDebug` and `./gradlew lintDebug` both **pass**.
- **Device status:** 0.3.0 is **installed** on the F106 Pro and Luna is still the default
  HOME app. The new build has not been brought to the foreground yet because the owner was
  using the phone (and asked us not to disturb calls/UI). Press Home when free; runtime
  verification of the 0.3.0 features is the only thing left.
- **Reference project:** `~/acolme/projects/sandman` (same Gradle/AGP/Kotlin stack).
  Do not modify Sandman from this project.

---

## 1. Why this project exists

The phone (F106 Pro) was using the paid launcher **Launcher XP – Retro Desktop**
(`de.systemwolf.launcher2001`, $1.89). It looks right but is closed and limited:

- "My Music" desktop icon always opens the launcher's own local-file player.
- No folders, fixed icon grid, trial limit on icon count, "The desktop is full."
- The APK cannot be patched (PairIP + Play signature), so customization is impossible.

Decision: **build our own, from scratch, XP-shaped.** The long-term goal is
"this but way better and free": folders, any icon → any app, no limits, no IAP, no
telemetry. Widgets are explicitly **out of scope**.

Current milestone (0.3.0): XP desktop + classic Bliss wallpaper → immediate desktop on warm
returns (no boot overlay) → taskbar with the supplied Start-button image and time+date tray
→ a two-column XP Start panel with user header, pinned Internet/E-mail, Places, All Programs
and Log Off/Turn Off → persistent pins, folders, fixed compacted icon grid, custom wallpapers,
Recycle Bin/Documents/Network shortcuts, Claude/IE, Windows Messenger, Mail and Notepad
rebrands, and a playable Minesweeper.

### Mini-projects

- [`gallery/`](gallery/README.md) — a standalone XP “My Pictures” folder-browser gallery.
  Spec only; separate OpenCode session recommended.

`TODO.md` in the project root is the owner’s short list. Items 1–5 are implemented in 0.3.0;
item 6 (Clippy quick notes) is still open.

---

## 2. Environment / device

| Thing | Value |
|---|---|
| Device | F106 Pro, Android 14, arm64-v8a, 1080×2408, density 3.0 (360 dp wide) |
| adb | authorized (`adb devices`), shell works as user 0 |
| Lock screen PIN | not committed; kept locally out of the repo |
| Build tools | `~/Android/Sdk/build-tools/37.0.0/aapt2`, SDK at `~/Android/Sdk` |
| JDK | JDK 21 local; Gradle/AGP work with it |
| Home app now | `dev.pycol.luna/.MainActivity` (Luna 0.3.0 installed; launch pending) |
| Other launchers | `de.systemwolf.launcher2001` (Launcher XP), `com.dino.simple`, Kvaesitso, Launcher3 |

**Keep Launcher XP installed** — it is paid and is the fallback. Switch back at any time:

```bash
adb shell cmd role add-role-holder android.app.role.HOME de.systemwolf.launcher2001
```

Switch back to Luna:

```bash
adb shell cmd role add-role-holder android.app.role.HOME dev.pycol.luna
adb shell cmd role get-role-holders android.app.role.HOME   # verify
```

Screen timeout / `stayon` were temporarily raised; they have been restored to 60 s / off.

> **Testing courtesy:** this is a daily-driver phone. Don't inject `KEYCODE_HOME`,
> `KEYCODE_BACK`, `KEYCODE_ENDCALL`, taps or swipes while the owner is using it — Home/Back
> can yank them out of a call or app, and ENDCALL can drop a real call. Prefer building and
> reviewing code first; ask before a device takeover. Do not end calls.

---

## 3. Stack and versions

Known-good stack copied from Sandman:

- Kotlin **2.0.21**, Compose compiler plugin 2.0.21
- AGP **8.5.2**, Gradle wrapper **8.9**
- Compose BOM **2024.09.03** (ui, foundation, material3)
- `activity-compose 1.9.2`, `core-ktx 1.13.1`, `lifecycle-runtime-compose 2.8.6`
- `datastore-preferences 1.1.1`
- `compileSdk`/`targetSdk` **34**, `minSdk` **26**, JVM target 17
- `local.properties` points at `$HOME/Android/Sdk`

---

## 4. Build, install, test

```bash
cd ~/acolme/projects/XP
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Launch without changing the default home:

```bash
adb shell am start -n dev.pycol.luna/.MainActivity
```

Useful during testing (only when the phone is free):

```bash
adb exec-out screencap -p > /tmp/xp.png
adb shell wm size          # 1080x2408
adb shell wm density       # 3.0x? UI is 360dp wide at density 3.0
adb logcat | grep -iE "luna|AndroidRuntime"
```

If a build seems stuck: `./gradlew --stop` and retry.

---

## 5. What is implemented

File tree (current):

```
XP/
├── README.md, TODO.md
├── settings.gradle.kts, build.gradle.kts, gradle.properties
├── gradlew, gradlew.bat, gradle/wrapper/*
├── local.properties
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/dev/pycol/luna/
        │   ├── Apps.kt              # app discovery, launch, category helpers,
        │   │                        #   Control Panel rebrand, calendar/files intents
        │   ├── MainActivity.kt      # edge-to-edge, state wiring, role handling,
        │   │                        #   package callbacks, Recycle Bin migration
        │   ├── data/LunaStore.kt    # DataStore: desktop slots + settings + JSON codec
        │   └── ui/
        │       ├── Chrome.kt        # XP colors, Luna mark, folder/trash icons, windows,
        │       │                    #   buttons, checkboxes, context menus, glyphs
        │       ├── Desktop.kt       # wallpaper, fixed slot grid, folders,
        │       │                    #   Recycle Bin, overlays, custom image loader
        │       ├── Minesweeper.kt   # playable 9x9 XP Minesweeper window
        │       ├── SettingsWindows.kt # Display Properties, About, Rename, Run dialogs
        │       ├── StartMenu.kt     # Favorites/All programs, search, footer
        │       └── Taskbar.kt       # taskbar, Start button, battery, calendar clock
        └── res/
            ├── drawable/ic_launcher_foreground.xml
            ├── drawable-nodpi/wallpaper.jpg   # classic Bliss, 1080x2408 portrait crop
            ├── drawable-nodpi/ic_xp_start.png # supplied Start button image
            ├── drawable-nodpi/ic_xp_*.png     # user-supplied XP icon assets
            ├── drawable-nodpi/ic_xp_menu_*.png # icon-pack Places/footer assets
            ├── mipmap-anydpi-v26/ic_launcher.xml
            └── values/strings.xml, themes.xml
```

### `AndroidManifest.xml`
- HOME + LAUNCHER intent filter; `singleTask`, `stateNotNeeded`, excluded from recents.
- `<queries>` for `MAIN` + `LAUNCHER` so `LauncherApps` sees every launchable app
  **without `QUERY_ALL_PACKAGES`**. This is load-bearing; without it only system apps were
  visible.
- `android:windowSoftInputMode="adjustNothing"` is intentional for the edge-to-edge launcher.
  Keyboards are handled with `imePadding()` / `statusBarsPadding()`. Switching back to
  `adjustResize` caused the desktop to re-flow and overlays to misbehave.

### `Apps.kt`
- `AppEntry(label, packageName, className, icon, isSystem)` + `key`, `component`.
- `AppRepository.load()` uses `LauncherApps.getActivityList(null, user)`, filters self,
  dedupes, sorts by label, renders badged icons at 128 px (fallback: blue tile).
- **Settings:** the Android Settings app is labelled **"Settings"** again (owner request);
  its launcher icon remains the supplied XP computer icon. The Start panel's **Control
  Panel** Places button is the only "Control Panel" entry.
- **Claude → XP Internet Explorer icon:** every `com.anthropic.claude` entry keeps the
  "Claude" label but uses the user-supplied XP IE icon. This is the icon used by the Start
  panel's featured **Internet** row.
- **Brave:** restored to its normal Brave label and icon. It remains in All programs but is
  removed from the default desktop and from the current desktop once (migration).
- **WhatsApp → Windows Messenger:** every `com.whatsapp` entry is labelled
  "Windows Messenger" and uses the `MSN Messenger.png` artwork from the high-resolution
  XP icon pack (`ic_xp_messenger`). Display-only.
- **Proton Mail → Mail:** every `ch.protonmail.android` entry is labelled "Mail" and uses
  the supplied XP mail icon. Display-only.
- **Keep Notes → Notepad:** every `com.google.android.keep` entry is labelled "Notepad" and
  uses `Notepad.png` from the high-resolution XP icon pack (`ic_xp_notepad`). Display-only.
- **Camera / Contacts:** apps whose launcher label is exactly "Camera" or "Contacts" get
  the user-supplied XP camera and contacts icons. Labels are unchanged.
- **Gallery / Metrolist:** `org.fossify.gallery` uses `My Pictures.png` and
  `com.metrolist.music` uses `My Music.png` from the high-resolution XP icon pack. Both are
  folder-style icons, so the default desktop ordering treats them as folder items.
- `openCalendar()` starts `ACTION_MAIN` + `CATEGORY_APP_CALENDAR` (the system default;
  Proton Calendar on this phone), falling back to any launcher app whose label/package
  contains "calendar".
- `openFiles()` / `openPictures()` / `openMusic()` use `CATEGORY_APP_FILES` /
  `CATEGORY_APP_GALLERY` / `CATEGORY_APP_MUSIC`, with label/package fallbacks.
- `openDocuments()` opens the primary **Documents** folder in Files via
  `DocumentsContract.buildDocumentUri("com.android.externalstorage.documents",
  "primary:Documents")`; falls back to the Files app root if no handler accepts it.
- `openNetworkSettings()` starts `Settings.ACTION_WIRELESS_SETTINGS` (Wi-Fi & data tab),
  falling back to `ACTION_WIFI_SETTINGS`.
- `openSystemSettings()`, `openDefaultAppsSettings()` and `openPrintSettings()` back the
  My Computer / Set Program Access / Printers and Faxes entries.
- `openAppInfo()` uses the standard system intent. `uninstall()` uses `ACTION_DELETE`;
  the manifest requests `REQUEST_DELETE_PACKAGES` (a normal permission) so the system
  uninstaller accepts the request on Android 14+.
- `LauncherApps.Callback` registration is exposed; MainActivity refreshes apps on package
  changes and every `ON_START`.

### `data/LunaStore.kt`
- DataStore file `luna`.
- Desktop model is **slot-based**:
  - `DeskItem { key, slot }` with `DeskApp`, `DeskFolder`, `DeskTrash`, `DeskDocuments`,
    `DeskNetwork`.
  - `slot` is a global grid index (`page * capacity + cell`). Empty slots are real gaps.
  - Special items: `special:trash` ("Recycle Bin"), `special:documents`
    ("My Documents"), `special:network` ("Internet Connection").
  - Helpers: `withSlot()`, `appKey()`.
- Settings: `wallpaper` (`BLISS`/`CUSTOM`), `customWallpaperUri`, `iconSize`
  (`SMALL`/`NORMAL`/`LARGE`), `showLabels`, `use24HourClock`.
- JSON stores type, slot, package/class, folder id/name/children, or trash.
- Decode supports old layouts without slots: missing/duplicate slots are packed into free
  cells in order. Folder child apps do not use slots.
- Flow exposes `LunaState(desktopLoaded, desktop, settings)` so first-run initialization can
  distinguish "never configured" from "empty desktop".
- Recycle Bin / My Documents / Internet Connection migration: MainActivity guarantees only
  the Recycle Bin. If it is missing it is inserted at slot 0 and existing slots shift.
  My Documents and Internet Connection are normal shortcuts and stay removed once the owner
  removes them. A fresh default still places all three at slots 0, 1, 2.

### `ui/Desktop.kt`
- **Startup:** the desktop is drawn immediately; there is deliberately no full-screen boot
  overlay. DataStore/app enumeration fills in asynchronously, keeping warm app → Home returns
  instant.
- **Wallpaper**:
  - Default is the classic Windows XP **Bliss** photograph, pre-cropped to 1080×2408
    (portrait) and bundled as `res/drawable-nodpi/wallpaper.jpg`.
  - **Lock screen:** on first launch after this build, Luna applies the supplied XP logon
    artwork as the Android lock wallpaper once (`WallpaperManager.FLAG_LOCK`), guarded by a
    `luna_setup` SharedPreferences flag. Display Properties can re-apply it any time.
    The manifest requests the normal `SET_WALLPAPER` permission.
  - Custom image mode: Settings → Display Properties → "Choose image…" launches
    `ActivityResultContracts.OpenDocument`, takes a persistable read grant, stores the URI,
    decodes it with `ImageDecoder` (API 28+) or `BitmapFactory` at half screen resolution,
    and draws it with `ContentScale.Crop`. If decoding fails, Bliss is used.
  - There is no `WallpaperManager` read permission requirement anymore; that path was
    removed after lint flagged privileged permissions.
- **Desktop grid**:
  - Fixed 4–6 columns based on width, fixed 100–110 dp cell height based on icon size,
    pages when slots exceed `columns * rows`.
  - Column-major cell mapping: `cell = slot - page*capacity`, `column = cell / rows`,
    `row = cell % rows`.
  - Page count comes from the highest occupied slot; slots are re-compacted after every
    pin, folder or removal change, so the grid stays gapless.
  - Default order is **Recycle Bin → folder-like items → rebranded apps → the rest**.
    Folder-like items are `DeskFolder`s, My Documents, and the Gallery/Metrolist apps that
    use XP folder artwork. Rebranded apps are Settings, Claude (IE icon), Windows Messenger,
    Mail, Camera, Contacts and Notepad. QKSMS and other stock apps follow.
  - The layout is **fixed-order**; icons are not draggable (see Gestures).
  - First-run layout is Recycle Bin + My Documents + Internet Connection + 12 curated apps,
    slots 0…14.
- **Gestures**:
  - Tap = launch/open folder/Recycle Bin/Documents/Network.
  - Long-press = XP context menu.
  - Icons are deliberately **not draggable**. Free drag was removed after repeated-drag
    reliability problems; the desktop keeps a stable, compacted order instead.
  - Horizontal page swipes are started on empty wallpaper; an icon touch stays with the
    icon and never half-turns into a page swipe.
- Context menu **New folder with this app** wraps that app in a new folder immediately.
  **Move to folder…** files a desktop app into an existing folder, or creates a new folder
  around it. Both are reliable replacements for dragging apps together.
- The folder window title bar has **Add apps**, a multi-select list that adds apps straight
  into that folder (including apps that were only in All Programs).
- Context menus (desktop, folder, Start menu):
  - Open
  - Add to desktop / Remove from desktop (new pins fill the first free slot)
  - New folder with this app (desktop/Start apps)
  - Move to folder… (desktop/Start apps)
  - Remove from folder
  - App info
  - Uninstall… for non-system apps (Android confirmation)
  - Recycle Bin shows just Open. My Documents and Internet Connection add a red
    **Remove from desktop** item.
- **Recycle Bin / My Documents / Internet Connection**: special top-left-style items with
  the user-supplied XP paperbin, documents and network icons. Bin opens Files; My Documents
  opens Files; Internet Connection opens Wi-Fi/data settings. My Documents and Internet
  Connection can be removed from the desktop; their Places buttons still work.
- **Folders**: XP white window with blue title bar, red close, **Add apps**, Rename,
  4-column app grid. Folder shortcuts use the supplied closed-folder icon; the folder window
  title uses the supplied open-folder icon. Long-press an app inside to remove it from the
  folder or open app info.
- **Overlays**: Start menu, folder, Display Properties, About, Rename dialog, context menu.
  One BackHandler closes them in priority order. An `ON_RESUME` observer closes transient
  overlays (menu/folder/rename/about/context) but deliberately **keeps Display Properties
  open across the system image picker**. Settings itself closes on Back/X.
- Missing pinned apps render as a “?” placeholder; no destructive auto-prune.

### `ui/StartMenu.kt`
- Matches the Launcher XP reference: user picture + **acolme** header, 50/50 two-column
  body, pale-blue Places column, and blue Log Off/Turn Off footer.
- Left pane:
  - Featured **Internet** (Claude, with the XP IE icon) and **E-mail** (Mail) rows with
    subtitles, pinned like XP.
  - Divider, then the current desktop apps/folders (the user's favorites).
  - Fixed **Minesweeper** row with the icon-pack artwork.
  - **All Programs** switch with the green circle arrow; in All Programs it becomes
    "Favorites" with a blue arrow. Long-press app rows for pin/unpin, app info, uninstall.
  - Search is hidden by default like the reference; the right-pane **Search** button reveals
    it, focuses the field, and opens All Programs.
- Right pane places use the supplied high-resolution XP icon pack:
  - My Documents, My Recent Programs, My Pictures, My Music, My Computer
  - Control Panel, Set Program Access and Defaults, Connect To, Printers and Faxes
  - Help and Support, Search, Run…
  - Trailing arrows on My Recent Programs / Connect To.
- Footer: icon-pack **Log Off** and **Turn Off** orange squares; Log Off closes the panel,
  Turn Off shows the orange-on-black "It is now safe to turn off your phone" screen (tap to
  return).
- Home banner only when Luna is not the default home. Menu height 520 dp; IME-aware.
  While the keyboard is visible the panel drops its taskbar bottom padding (the IME covers
  the taskbar), so search results sit just above the keyboard instead of leaving a gap.

### `ui/SettingsWindows.kt`
- **Display Properties** (beige XP window):
  - Wallpaper: Bliss / Custom image; custom thumbnail, "Choose image…", "Remove".
  - **Lock screen**: "Use XP logon screen" applies the bundled 1080×2408 XP logon artwork
    via `WallpaperManager.FLAG_LOCK`, with a toast on success/failure.
  - Icon size Small / Normal / Large, show-labels toggle, 24-hour clock toggle.
  - Restore default desktop with inline confirmation.
  - OK / Cancel / Apply; all changes persist in DataStore.
- **About Luna**: logo, version, free/no-ads/no-telemetry, not affiliated with Microsoft,
  Bliss copyright credit, and the Windows-9x joke "It is now safe to use your phone."
- **Rename folder**: auto-focused field, Done/OK/Cancel, lifts above the keyboard.

### `ui/Taskbar.kt`
- XP blue gradient taskbar with a thin top highlight and 3-button nav-area fill.
- Full supplied XP **start button image** (484×162), scaled to taskbar height, with pressed
  offset/alpha.
- No Desktop task button (matches the reference); the taskbar is Start + spacer + tray.
- Tray: blue clock block with **time + date**; tapping opens the default calendar. Battery
  was removed to match the reference; the Android status bar still shows it.
- `TASKBAR_HEIGHT = 43 dp` includes the 1 dp top highlight and 2 dp bottom edge.

### `MainActivity.kt`
- Edge-to-edge; no action bar.
- Loads apps + DataStore state; initializes default desktop only when DataStore has never
  stored one. Guarantees only the Recycle Bin on old layouts; My Documents and Internet
  Connection are removable and are not re-added.
- Refreshes apps on `ON_START` and via package callbacks.
- HOME role via `RoleManager` on Android 10+, fallback `Settings.ACTION_HOME_SETTINGS`.
- Routes launch, app info, uninstall, calendar/files/documents/network/pictures/music/
  default-apps/printer-settings intents, wallpaper/settings, and desktop writes.

---

## 6. What has been verified

On-device (0.2.0 build):
- Build/install; no startup crashes.
- Full 93-activity app list after adding `<queries>`.
- Start menu Favorites/All programs/search; launch by tap and keyboard Go.
- Long-press context menus; pin/unpin ACCIONA; app info/uninstall entries visible.
- Folder window; rename to Media; remove an app from the folder; launch app from folder.
- Display Properties: Large icons + hidden labels applied; then Normal + labels restored;
  DataStore values confirmed (`BLISS`, `NORMAL`).
- About window, Back handling, battery/clock, 12-icon column-major layout.
- Custom wallpaper code path compiles/lints; not yet exercised on-device in 0.3.0.

Static checks for the current batch:
- `assembleDebug` + `lintDebug` pass.
- New Start panel compiles: featured Internet/E-mail, Places rows, All Programs switch,
  Log Off/Turn Off, hidden search revealed by the Places Search button.
- Minesweeper compiles (9x9/10 mines, first-click-safe, flags, timer, win/loss states).
- Mail rebrand and the refreshed camera/IE assets are packaged.
- Gallery uses `My Pictures.png`; Metrolist uses `My Music.png`; Messenger uses
  `MSN Messenger.png`; Keep uses Notepad.png and is labelled Notepad.
- The refreshed `icons/start.png` is packaged over `ic_xp_start.png`.
- Desktop drag was **removed**: cells now only handle tap and long-press, so there is no
  drag state to get stuck. Default ordering is Recycle Bin → folder-like items → rebranded
  apps → rest, with slots compacted after each change.
- Folder creation is available from **New folder with this app** (app context menu), and
  filing from **Move to folder…** or **Add apps** in a folder window.
- The XP lock wallpaper was applied once via `WallpaperManager.FLAG_LOCK`; dumpsys confirms
  the lock wallpaper ID changed while the home wallpaper stayed untouched.
- My Documents' Places/desktop shortcut now opens the external-storage Documents folder
  (`DocumentsContract`), not just the Files root.
- Verified on-device: refreshed Start button, Notepad label/icon, and the four-group desktop
  order. The old full-screen boot overlay is gone; the desktop draws immediately on warm
  returns.

---

## 7. Immediate next steps

1. **Bring the current build to the foreground when the owner is free** (avoid Home/Back/call
   key injection while they are on a call). Then verify:
   - Recycle Bin is first top-left and opens Files.
   - Long-pressing an icon opens its context menu and tapping still launches it.
   - **Move to folder…** files an app into a folder; **Add apps** in that folder window adds
     another app; both survive closing and reopening Luna.
   - Settings app appears as Settings; the Places button is Control Panel.
   - Tapping the clock opens Proton Calendar.
   - Display Properties → choose a custom image, return, Apply.
   - Existing Media folder and pins survived the slot migration.
2. **Recycle Bin semantics**: real trash directory/empty-bin confirm, maybe long-press
   "Empty Recycle Bin"; today it only opens Files.
4. **Custom wallpaper persistence hardening**: copy the picked image bytes into app storage
   instead of relying only on the content URI grant; add an EXIF orientation note/fallback.
5. **Start menu polish**: power/lock behavior, hide apps, sort/recents, letter headers,
   and refine against the reference screenshot; current panel is functional but needs a
   visual pass on-device.
6. **Minesweeper polish**: chording, difficulty levels, high-score/best time, and a desktop
   shortcut in addition to the Start-panel row.
7. **Settings**: bundled wallpaper gallery, clock seconds, taskbar height, click sounds,
   icon packs.
8. **Robustness**: prune missing pins after a stable app load; DataStore migration version;
   work-profile support; icon cache.
9. **Tests**: pure JVM JSON/slot round-trip + folder-picker transformations; instrumentation
   for tap/long-press and Back priority.
10. **Clippy quick notes** (TODO #6), if desired.
11. **Distribution prep**: decide package rename, signing, Play policy (`<queries>` is safe;
    never add `QUERY_ALL_PACKAGES`), and replace the copyrighted Bliss wallpaper before
    publishing.

---

## 8. Prior research: Launcher XP (the paid app)

Package **`de.systemwolf.launcher2001`**, label *Launcher XP*, by **SystemWolf**
(Wolf Schmidt, `launcher@systemwolf-dev.de`, systemwolf-dev.de).

| Property | Value |
|---|---|
| versionName / code | **1.3.0 / 6** |
| Installed | 2026-12-01 21:02, installer `com.android.vending` (Play) |
| SDKs | minSdk 32, targetSdk 36, compileSdk 37, arm64-v8a |
| APK | base + `split_config.arm64_v8a` + `split_config.en`, ~3.2 MB base |
| Price | $1.89, in-app purchase for "Launcher XP + 6 Retro Desktops" |

**Why it can't be modified:**
- Wrapped in Google Play **PairIP** (`com.pairip.application.Application`).
- Declares `com.android.vending.CHECK_LICENSE`.
- Play signature → a repacked APK won't install over it; uninstall loses the paid licence.

**What is configurable** (prefs found in dex): `icon_size`, `wallpaper`, `taskbar`,
`click_sounds`. Nothing to re-point desktop items.

**Desktop items are hardcoded:** `COMPUTER`, `DOCUMENTS`, `PICTURES`, `MUSIC_PLAYER`,
`SOLITAIRE`, `MINESWEEPER`, `NOTEPAD`. No folder code or strings. `MUSIC_PLAYER` opens the
launcher's built-in player (holds `READ_MEDIA_AUDIO`, ships a playback service) → cannot
target Metrolist/streaming.

**Workaround that does work:** long-press an app in the Start menu → "Add to desktop";
long-press a desktop icon → "Remove from desktop". So third-party apps (Metrolist) can be
pinned; the built-in Music Player icon can be removed.

**Update state:** store listing refreshed **2026-12-02** and advertises features absent from
the installed build (`Starfield`, screensaver pack, `Pipes`, `Fireworks`, Midnight/Ruby/
Emerald/Lavender schemes). Play shows **Open**, not Update → staged rollout; no adb way to
force it. Check again later.

**Fonts/strings** confirm the app markets itself as "Retro Desktop", and it has a "Windows
Update" joke entry — tone/personality inspiration for Luna.

---

## 9. Constraints / gotchas

- **Keep Launcher XP installed.** Switch home back via the role command if Luna misbehaves.
- **Don't add `QUERY_ALL_PACKAGES`.** The manifest's `<queries>` for `MAIN`/`LAUNCHER` is the
  correct policy-safe way to let `LauncherApps` return every launchable app.
- **Bliss wallpaper is copyrighted** (Microsoft / Charles O'Rear). The user-supplied XP
  icon PNGs in `icons/` and `res/drawable-nodpi/ic_xp_*` are Microsoft artwork too. They are
  bundled here at the owner's explicit request for personal use. Do not redistribute them in
  a published app; swap in original art or licensed images first. About credits both.
- Luna has **no storage/network/contacts permissions**. Custom wallpaper uses the system
  document picker's persisted read grant; uninstall uses a user-confirmed system intent.
  `SET_WALLPAPER` is a normal permission used only for the XP lock-screen action.
- **Do not remove `REQUEST_DELETE_PACKAGES`.** `ACTION_DELETE` opens the system uninstaller,
  but on Android 14+ it closes immediately with “does not have REQUEST_DELETE_PACKAGES”
  if the manifest doesn't request it.
- Package is still `dev.pycol.luna`; renaming means uninstall/reinstall. Decide before
  distribution.
- `android:windowSoftInputMode="adjustNothing"` is deliberate; do not switch back to
  `adjustResize` without retesting the grid and overlays.
- Desktop slots are global grid indices. Changing icon size changes rows/capacity and can
  re-flow items across pages. The list is re-sorted into the four-group default order after
  every change (Bin, folder-like, rebranded, rest); empty cells are no longer supported.
- **Desktop dragging is intentionally removed.** Do not reintroduce free-drag without a
  fundamentally different gesture model; the old implementation caused stuck, missed and
  double icon moves. Icons only respond to tap and long-press.
- **Folder filing:** desktop app long-press → **Move to folder…**, or open a folder and use
  **Add apps** in its title bar. Adding an app this way removes its top-level desktop icon;
  apps already inside another folder are not touched.
- Only the Recycle Bin is a permanent special item. My Documents and Internet Connection
  are removable via their context menus (owner request) and are not re-added on startup;
  their Places buttons still open Files / network settings. Do not claim real trash/delete
  behavior for the Bin yet.
- The rebrands are **display-only**: Claude is still Claude, Windows Messenger is still
  WhatsApp, Mail is still Proton Mail, Notepad is still Google Keep. Brave is stock again.
  Settings is labelled Settings again (not Control Panel). App info, uninstall,
  notifications and system labels keep the real names.
- The taskbar tray shows **time + date**; battery lives in the Android status bar. The
  Desktop task button was removed; overlays close via their own scrim/X/Back, and Start
  toggles the menu.
- Start menu Search is hidden by default (as in the reference); use the Places **Search**
  button to reveal it. All Programs is the bottom-left switch.
- The full 157 MB high-resolution icon pack is a local reference and is ignored by git;
  only the selected 256² icons are packaged in `res/drawable-nodpi/ic_xp_menu_*`. This keeps
  clones small. The pack and selected icons are still Microsoft artwork (personal use only).
- The supplied Start button image (and the retired boot-screen artwork) are user-supplied
  Microsoft artwork too.
- Minesweeper is launched from the fixed Start-panel row. It is a Luna overlay, not a
  separate Android app; it has no desktop shortcut yet.
- Folder contents are top-level `DeskApp` references (no nested folders). Removing an app
  from a folder unpins it. Empty folders are kept on purpose.
- Missing pinned apps show a "?" placeholder until the component returns; no destructive
  auto-prune. Pin identity is `package/activity`, so an activity rename breaks a pin.
- Custom wallpaper relies on a persistable URI grant; add internal copying before relying on
  it across reboots/providers. Image orientation on API <28 is best-effort.
- Start menu search covers apps and package names, not folder names; duplicate labels are
  expected (two Authenticators).
- **Testing courtesy:** don't inject Home/Back/taps/ENDCALL while the owner is using the
  phone. Ask for a window, or just build/read code. Never end a call.
- If Gradle seems stuck, `./gradlew --stop`.
- Development screenshots were in `/tmp/opencode/` (not in the repo).
