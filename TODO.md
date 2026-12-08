# XP

## QUESTIONS

### GALLERY AS FOLDER APP

How hard is it to make a new gallery app, simulating a windows folder program? like, literally a folder in a pc ahha, every previous gallery folder rendered as open-folder.png with some previewed images inside, and when click, the images are rendered as items with their trimmed filename...

> Split into a standalone mini-project: see [`gallery/README.md`](gallery/README.md).

### LOREM IPSUM

...


## DAY 1


[x] re-brand "Keep Notes" with "Notepad.png" and rename it to "Notepad"
    (com.google.android.keep -> label "Notepad", ic_xp_notepad)
[x] change desktop items order behaivor: 1. bin, 2. folders and apps with folder icon (no one at the moment), 3. re-branded apps with no folder icon and 4. rest of default apps (at the moment just "QKSMS")
    (Bin -> folders + My Documents + Gallery/Metrolist folder-icon apps -> rebranded apps -> QKSMS/rest)
[x] refresh "start button" image (i updated it)
    (icons/start.png copied to ic_xp_start.png)
[x] change lock wallpaper with "LOCK_SCREEN_WALLPAPER" image at Downloads gallery folder
    (bundled 1080x2408 XP logon artwork; applied once via FLAG_LOCK + Display Properties button)
[x] start menu panel buton "My Documents" should open "Documents" folder in "files" app, right now it just open "files" app at root.
    (ACTION_VIEW on primary:Documents via DocumentsContract, falling back to Files root)
[] More minesweeper levels
[]


## DAY 0
[x] when clicking the bottom right time section, open the default calendar app (proton in my case)
[x] make background identical to winows XP one, just download the oficial image
    (classic Bliss photo, 1080x2408 portrait crop; personal use only)
[x] add trash icon as first one top-left that just open files app (for the moment)
    (Recycle Bin, persisted special desktop item; opens the Files app)
[x] move icons and folders freely along the whole screen grid
    (removed again on owner's request: the grid is now fixed-order and non-draggable)
    (free placement caused too many stuck/missed/double icon moves)
[x] re-brand "settings" app to "Control Panel" text and icon
    (owner later asked to call it "Settings" again; the Places button remains Control Panel)
    (taskbar date restored)
[x] re-brand brave to internet explorar
    (reverted: Brave is stock again; see Claude item below)
[x] match the XP Internet Explorer icon with Claude
    (Claude keeps its label but gets the IE icon; Brave removed from desktop, still in All programs)
[x] update current icons
    (real XP assets for bin, folder, Control Panel, camera, contacts, IE and Messenger)
[x] create My Documents (opens Files) and Internet Connection (opens Wi-Fi/data settings)
[x] re-brand WhatsApp as "Windows Messenger" with the provided icon
    (now uses the high-resolution "MSN Messenger.png" from the XP icon pack)
[x] re-brand Gallery and Metrolist with XP folder artwork
    ("My Pictures.png" for org.fossify.gallery, "My Music.png" for com.metrolist.music)
[x] default desktop order: Recycle Bin first, then folder-like items, then apps
    (folders + My Documents + Gallery/Metrolist grouped before normal apps)
[x] create folders without dragging
    (app long-press -> "New folder with this app"; Move to folder...; Add apps)
[x] make My Documents removable from the desktop
    (context menu -> Remove from desktop; startup no longer re-adds it)
[x] make Internet Connection removable from the desktop
    (same removal; only Recycle Bin is auto-restored)
[x] create public repo and push
    (pushed to pycolmenero/windows-xp-android-launcher; owner will make it private later)
[x] update new internet-explorer and camera icons, and add mail (proton mail)
    (new 1024/1080 source assets exported; Proton Mail shows as "Mail" with mail.webp)
[x] folders name are lost and renamed to "media" when moved to different grid slot
    (optimistic workingDesktop prevents stale rename writes; drag was later removed)
[x] improve toolbar icon and gradients as screenshot
    (supplied XP Start button image, time+date tray restored, no Desktop task button)
[x] fix drag reliability and add apps to folders reliably
    (owner opted for the fixed-grid fallback: desktop icons are no longer draggable)
    (folder filing: app long-press -> Move to folder..., and folder title-bar -> Add apps)
[x] improve heavely start panel as screenshot
    (two-column XP panel, user header, pinned Internet/E-mail, Places, All Programs, footer)
[x] use the icon-pack artwork for the Start-panel places, footer, Minesweeper and Mail
[x] render the XP boot/loading screen while apps and desktop load
    (removed later: the 450 ms minimum + full-screen overlay made warm returns feel slow;
    the desktop now renders immediately and data fills in asynchronously)
[x] add minesweeper
    (Start panel -> Minesweeper; 9x9/10 mines, first click safe, flags, timer, smiley reset)
[x] uninstall apps not working
    (ACTION_DELETE needs android.permission.REQUEST_DELETE_PACKAGES on Android 14;
    without it the system UninstallerActivity opens and immediately closes)

## FUTURE / DISCARTED

[] rename "Gallery" item to "Picture" and "Metrolist to "Audio"
[] add clippy to take quick notes
