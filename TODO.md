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
    (shows as "Internet Explorer" with the provided XP IE icon)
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
[x] add minesweeper
    (Start panel -> Minesweeper; 9x9/10 mines, first click safe, flags, timer, smiley reset)
[x] uninstall apps not working
    (ACTION_DELETE needs android.permission.REQUEST_DELETE_PACKAGES on Android 14;
    without it the system UninstallerActivity opens and immediately closes)

[] add clippy to take quick notes
