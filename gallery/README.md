# Luna Pictures — standalone gallery mini-project

**Status:** spec only, no code yet.
**Working title:** Luna Pictures / **My Pictures** (label decision at the end).
**Recommended package:** `dev.pycol.pictures`.
**Goal:** a small, standalone Android gallery that behaves like a Windows XP folder of
pictures, instead of a generic Android photo grid.

This is deliberately a **separate mini-project** inside the Luna repo. It has its own Gradle
project and app module, so a fresh OpenCode session can work on it without loading the whole
launcher into context. Luna does not need to change for the first version.

---

## 1. What it should feel like

The mental model is **Windows Explorer showing My Pictures**:

1. **Home / folder view**
   - Each MediaStore bucket is shown as an XP **open folder** icon with up to four recent
     image thumbnails peeking out/inside it.
   - Folder name below the icon, plus a small image count.
   - Empty folders still show the plain open-folder icon.
   - Sort folders alphabetically by display name.
   - Suggested layout: 2 columns of large folder tiles on a 360dp-wide phone.

2. **Inside a folder**
   - XP Explorer-ish header / address bar: `My Pictures / Camera`.
   - White content area with a grid of image thumbnails (4 columns on this phone).
   - Filename below each thumbnail, **extension removed and long names trimmed**.
   - Sort newest first.
   - Status bar at the bottom: `N objects`.
   - Back goes up to the folder home; Back at home exits the app.

3. **Image viewer**
   - Tap a thumbnail → full-screen black viewer.
   - Horizontal swipe to previous/next image.
   - Top bar with back arrow and trimmed filename, or filename overlay.
   - Optional later: pinch zoom, share, info, delete. Not MVP.

4. **Permission / empty / loading states**
   - First launch asks for image access with a short explanation.
   - Denied: show a friendly panel and a button to open app settings.
   - Empty: XP-style empty-folder message, not a crash or blank screen.
   - While loading: lightweight spinner/progress row; don't block the whole screen longer
     than necessary.

Do **not** show one flat grid of all photos on the home screen. The folder illusion is the
whole point.

---

## 2. Scope

### MVP

- Runtime image permission on Android 13+ and older Android versions.
- Read images through `MediaStore`.
- Group by bucket → folder icon home.
- Up to 4 cover thumbnails per folder.
- Folder grid + image viewer + back handling.
- Filename cleanup/trimming.
- Empty/denied/loading states.
- XP styling (folder art, title/address bar, colors).
- App icon + label so Luna recognizes it as the gallery app.

### Not MVP / later

- Delete, rename, move, copy, create folders.
- Share sheet, image info/EXIF, favorites, search.
- Videos, GIF special handling, cloud albums.
- Settings screen, themes, custom sort.
- Animations beyond simple fades/presses.

Keep the first version small enough to verify on the phone in one pass.

---

## 3. Suggested technology

- **Kotlin + Jetpack Compose**, single Activity.
- `minSdk = 26`, `compileSdk = 34`, `targetSdk = 34` (match Luna for now).
- AndroidX Compose BOM, Activity Compose, Lifecycle ViewModel Compose.
- No DI framework. One `GalleryViewModel` + `MediaRepository`.
- No database: MediaStore is the source of truth.
- Image loading: implement a small `ContentResolver.loadThumbnail`/`BitmapFactory` loader
  with an `LruCache`, **or** use Coil if it keeps the code shorter. If Coil is used, keep it
  confined to thumbnail/full-image loading.
- No `MANAGE_EXTERNAL_STORAGE`, no broad file access.

### Project layout

`gallery/` is its own Gradle root:

```text
gallery/
├── README.md                 ← this file
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/dev/pycol/pictures/
│       │   ├── MainActivity.kt
│       │   ├── GalleryViewModel.kt
│       │   ├── MediaRepository.kt
│       │   ├── model/GalleryModels.kt
│       │   └── ui/
│       │       ├── XpTheme.kt
│       │       ├── FolderHome.kt
│       │       ├── PhotoGrid.kt
│       │       └── PhotoViewer.kt
│       └── res/
│           ├── drawable-nodpi/…
│           └── mipmap-anydpi-v26/…
└── art/                       ← optional copied reference art
```

From the repo root, build with the root wrapper:

```bash
./gradlew -p gallery :app:assembleDebug
adb install -r gallery/app/build/outputs/apk/debug/app-debug.apk
```

From inside `gallery/`:

```bash
../gradlew -p . :app:assembleDebug
```

---

## 4. MediaStore details

Use the external image collection:

```kotlin
MediaStore.Images.Media.EXTERNAL_CONTENT_URI
```

Projection should include at least:

```text
_ID
DISPLAY_NAME
BUCKET_ID
BUCKET_DISPLAY_NAME
DATE_ADDED
WIDTH
HEIGHT
```

Selection:

```text
IS_PENDING = 0
```

Sort:

```text
DATE_ADDED DESC
```

Build a content URI for each row:

```kotlin
ContentUris.withAppendedId(
    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
    id,
)
```

### Data model

```kotlin
data class ImageItem(
    val uri: Uri,
    val displayName: String,
    val dateAdded: Long,
    val width: Int,
    val height: Int,
)

data class ImageFolder(
    val bucketId: String,
    val name: String,
    val count: Int,
    val coverUris: List<Uri>, // up to 4, newest first
)
```

### Folder names

- Use `BUCKET_DISPLAY_NAME`; if null/blank, use `"Pictures"`.
- Do **not** show bucket IDs to the user.
- Trim folder label to one line with ellipsis.

### Filename rule

- Remove the extension: `name.substringBeforeLast('.', name)`.
- Collapse repeated whitespace.
- Display up to ~28 characters with an ellipsis for very long names. Text composables may
  also use `maxLines = 2`, `overflow = TextOverflow.Ellipsis`; choose one rule and keep it
  consistent in grid and viewer.
- Do not rewrite the file on disk.

### Covers

Efficient approach: scan the sorted image rows once and collect the first four per bucket.
Do not query the database four times per folder. Covers should be the most recent images.

### Thumbnails

- Grid/cover thumbnails should be **small**, e.g. decode at 256px.
- API 29+: `contentResolver.loadThumbnail(uri, Size(256, 256), null)`.
- API 26–28: fall back to a sampled `BitmapFactory` decode or the MediaStore thumbnails
  table; keep it best-effort.
- Cache by URI + target size; use an `LruCache` sized from `ActivityManager.memoryClass`.
- Full-screen viewer may decode a larger bitmap (half screen resolution), but never load
  full-resolution originals for the grid.

---

## 5. Permissions

Manifest:

```xml
<uses-permission
    android:name="android.permission.READ_MEDIA_IMAGES" />
<uses-permission
    android:name="android.permission.READ_EXTERNAL_STORAGE"
    android:maxSdkVersion="32" />
```

Runtime:

- API 33+: request `READ_MEDIA_IMAGES`.
- API 26–32: request `READ_EXTERNAL_STORAGE`.
- Android 14 may offer **Select photos** partial access. If only selected images are
  available, show those; do not crash or repeatedly prompt. A "Manage access" button can
  open app settings.
- No storage permission is needed for the app's own files, but all gallery images come from
  shared storage.

Do not request `MANAGE_EXTERNAL_STORAGE`.

---

## 6. Visual direction

Reuse the supplied XP art (paths are relative to this folder):

```text
../icons/open-folder.png            256×256, use for folder tiles
../icons/closed-folder.png          256×256, optional for collapsed folder/state
../icons/Windows XP High Resolution Icon Pack/Windows XP Icons/My Pictures.png
                                     1024×1024, source for app icon
```

The Luna source has an XP palette and window chrome worth copying/adapting (do **not**
import Luna classes across project boundaries):

```text
../app/src/main/java/dev/pycol/luna/ui/Chrome.kt
../app/src/main/java/dev/pycol/luna/ui/Taskbar.kt
```

Suggested visual details:

- XP blue title bar with white bold text and a small folder icon.
- Address bar with `My Pictures` breadcrumb; back arrow / up control.
- White or very light content background, thin 1dp borders.
- Folder tile: 120–140dp open-folder image; 2×2 cover thumbnails clipped in the folder
  opening; label and count underneath.
- Photo tile: square thumbnail with subtle border, filename underneath.
- Use the same blue highlight for pressed tiles.
- Keep system bars edge-to-edge; respect status/navigation bar insets.

This is a phone app, so portrait first. Do not build a desktop window that is too small to
read.

---

## 7. Luna integration

The first version is a separate app, but Luna should launch it naturally.

Package/label recommendation:

- `applicationId = "dev.pycol.pictures"`
- Label: **My Pictures** (or **Picture** if the owner prefers the later rename).
- Launcher icon: XP folder/My Pictures artwork, so Luna displays it without special
  rebranding.

Declare a normal launcher entry **and** a gallery category entry:

```xml
<intent-filter>
    <action android:name="android.intent.action.MAIN" />
    <category android:name="android.intent.category.LAUNCHER" />
</intent-filter>

<intent-filter>
    <action android:name="android.intent.action.MAIN" />
    <category android:name="android.intent.category.APP_GALLERY" />
</intent-filter>
```

The second filter matters because Luna's **My Pictures** Places button calls
`CATEGORY_APP_GALLERY`. With this filter, the new app becomes the default gallery target
without editing Luna.

After installing and verifying, the owner can pin it in Luna and optionally uninstall
Fossify Gallery. Luna may need a refresh (Home / ON_START) before the new app appears.

---

## 8. Acceptance checklist

- [ ] Fresh install builds and launches without crashes.
- [ ] Permission request is clear; denial and settings fallback work.
- [ ] Home lists MediaStore buckets as folder tiles with up to 4 covers.
- [ ] Folder count matches the number of images in that bucket.
- [ ] Opening a folder shows its images newest-first.
- [ ] Filenames show without extensions and long names are trimmed.
- [ ] Tapping an image opens a full-screen viewer; swipe and Back work.
- [ ] Back from folder → home; Back from home exits.
- [ ] Empty library and empty bucket states look intentional.
- [ ] App icon/label look right in Luna.
- [ ] `assembleDebug` + `lintDebug` pass.
- [ ] No broad storage permission and no full-resolution thumbnails in the grid.

---

## 9. Open questions for the owner

1. App label: **My Pictures** or **Picture**?
2. Package name: `dev.pycol.pictures` or something else?
3. Is the app allowed to replace/uninstall **Fossify Gallery** after verification?
4. Should the first version include share/delete, or is browsing enough?
5. Do we want a separate app, or eventually move this UI into Luna as a special window?
   The spec assumes separate first; integration can happen later.

---

## 10. Suggested first session

Work only inside `gallery/` unless integration is explicitly requested.

```text
Read gallery/README.md. Scaffold the standalone Compose app described there.
Start with the permission flow and MediaStore repository, then the folder home with
open-folder.png + 2×2 cover previews, then the folder photo grid, then the viewer.
Use ../icons/open-folder.png and the XP My Pictures artwork. Build, lint, install, and
verify on the F106 Pro before adding any non-MVP feature.
```

Keep the new project's context focused: no Luna refactors, no unrelated icon changes, and no
new storage permissions.
