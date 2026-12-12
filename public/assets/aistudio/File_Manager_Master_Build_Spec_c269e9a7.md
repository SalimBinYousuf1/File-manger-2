# File Manager: Master Build Specification

A complete, shippable file manager for Android (Kotlin, Jetpack Compose). The interface follows the six reference images: onboarding, permissions, home, recent files, search, the file browser, multi-select, the More Options sheet, file details, storage analysis, create folder, and move to. Beyond those screens, the app includes the features a modern file manager needs to compete on the Play Store: a safe trash, an encrypted private folder, duplicate and large-file finders, archive support, batch rename, and fast indexed search.

This document is the single source of truth. An engineer or an AI coding agent builds from it in the order given in Section 20. Where a reference image and this document differ, this document wins, and the difference is recorded in Section 2.

---

## 0. Goals and Benchmarks

"Outperform" is measured, not claimed. Each target is checked on the same device, against the current versions of the file managers the team benchmarks against (at least the stock Files app of the device maker and one leading third-party file manager), using the same test folder.

| Area | Target | Measurement |
|---|---|---|
| Cold start to Home | Under 1.2 s on mid-range | Macrobenchmark |
| Folder with 10,000 items, open and scroll | 60 fps, first items shown under 300 ms | Frame timing, trace |
| Index of 100,000 files on internal storage | Complete under 3 min on mid-range, incremental updates under 2 s | Instrumented timer |
| Search result after typing (indexed) | Under 150 ms for 100,000 files | Instrumented timer |
| Copy throughput, large file, same volume | At least 90% of raw sequential write speed measured with `dd`-style test | Benchmark harness |
| Duplicate finder, 5,000 files | Correct groups with zero false positives (SHA-256 confirmed) | Test fixture |
| Memory, 50,000-item folder | Under 220 MB heap | Profiler |
| Data loss from interrupted operation | Zero. Every move and delete is journalled and resumable after process death | Kill-test automation, 1,000 runs |
| Trash restore | 100% of restorable items restored to original path or chosen path | Integration tests |
| Crash-free sessions | 99.8% or higher | Play Console |
| ANR rate | Under 0.2% | Play Console |
| Permissions requested up front | Zero beyond what the user turns on in the Allow Access screen | Manifest and flow test |
| Ads, trackers, network calls in normal use | None | Network audit |

---

## 1. Non-Negotiable Rules

- The app never deletes a file permanently in one step. Every delete goes to the app trash first, except when the user chooses "Delete permanently" after a confirmation that states the item cannot be recovered.
- Every destructive action (delete, overwrite, move over an existing item, clear trash, empty Safe Folder) requires confirmation that names the item and the count.
- No operation changes a file without a journal entry. Interrupted operations resume or roll back on next launch. No half-copied file is left under its final name.
- A file is never overwritten silently. Conflicts show the conflict dialog (Section 7.3).
- The app never reads or writes another app's private data folder. Android's restrictions on `Android/data` and `Android/obb` are respected. Those folders can be browsed only where the system allows.
- The Safe Folder content is never stored in plain text on disk, is never indexed for search outside the Safe Folder's own unlocked session, and is never included in cloud or device backups.
- No network request is made except when the user uses a cloud provider through the system picker, checks for an app update, or opens a help link.
- No ads. No analytics that transmit file names, paths, or content.
- Every string is in `strings.xml`. No placeholder text, no lorem ipsum, no empty handlers in merged code.

---

## 2. Resolved Decisions

| # | Topic | Decision |
|---|---|---|
| D1 | Platform | Android, Kotlin, Compose. The visual design follows Apple's design conventions as shown in the references. |
| D2 | Reference size | Pixel-level comparison at 412 × 915 dp (Pixel 8). |
| D3 | Bottom navigation | Four tabs on every main screen: Home, Files, Recent, Me. This matches references 1 and 2. |
| D4 | Splash art | The glossy 3D folder in reference 4 is an AI-style render and is replaced by a hand-built vector folder with the same proportions and orange gradient. |
| D5 | File Details title | Reference 5 (right) is titled "File Details" but shows storage analysis. It is renamed "Storage" in the title, and the file details screen (reference 5, left) keeps "File Details". |
| D6 | Keyboard | Reference 6 shows an iOS keyboard. Android uses the user's installed keyboard (Gboard or other), with the same layout area reserved above it. |
| D7 | Accent colour | Orange #FF9500 for toggles, primary buttons, active tab, selected chip, selection check. Same as the camera app for consistency across the publisher's apps. |
| D8 | Developer | Default publisher name "Salim Bin Yousuf", stored in `strings.xml` as `about_developer`. Change it there if needed. |
| D9 | Extra screens | References do not show onboarding pages 2 and 3, Safe Folder, Trash, Duplicates, Large files, Settings, Me, or Permission rationale. Section 6 specifies them using the same components so the app is complete. |
| D10 | Archive formats | Create and extract ZIP. Extract TAR and TAR.GZ. RAR and 7z are shown as "Not supported yet" with a clear message, not a broken action. |
| D11 | Cloud | Cloud drives (Google Drive, Dropbox, OneDrive, and others) appear through the system Storage Access Framework picker, so no vendor SDK or key is required. |
| D12 | Network share (SMB, FTP) | Not in v1.0. Listed as a v1.2 roadmap item. Not shown as a button in v1.0. |
| D13 | Remember state | Last opened tab, folder, view mode (grid or list), and sort are restored on launch. |

---

## 3. Platform, Stack, and Permission Model

### 3.1 Technology

| Area | Choice |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 base with custom theme |
| Architecture | MVVM with unidirectional state (immutable `StateFlow` per screen) |
| DI | Hilt |
| Navigation | Navigation Compose, type-safe routes |
| Index and metadata | Room with FTS5 for name search |
| Settings | DataStore (Preferences) |
| Journal | Room table for operation journal (Section 7.5) |
| Thumbnails | Coil with a disk cache, plus MediaStore thumbnails where available |
| File access | `java.nio.file` for paths the app can access (with All Files Access on Android 11+), SAF `DocumentFile` for SD cards and providers, MediaStore for media indexing |
| Archives | `java.util.zip` for ZIP, Apache Commons Compress for TAR and TAR.GZ, zip4j (Apache 2.0) for password-protected ZIP read and write |
| Hashing | SHA-256 via `MessageDigest`, streamed |
| Encryption (Safe Folder) | AES-256-GCM, key in Android Keystore, unlock with BiometricPrompt with device credential fallback |
| Background work | WorkManager for indexing and cleanup scans; a foreground service for long copy, move, and compress operations with a progress notification |
| Notifications | Notification channels: Operations, Indexing, Reminders |
| Min SDK | 26 |
| Target SDK | 35 |
| Testing | JUnit 5, MockK, Turbine, Robolectric, Compose UI tests, Macrobenchmark, instrumented file-system tests on a test volume |

### 3.2 Storage access by Android version

| Android version | Internal storage | SD card and external volumes | Media |
|---|---|---|---|
| 8 to 10 (API 26 to 29) | Full path access with `READ_EXTERNAL_STORAGE` and `WRITE_EXTERNAL_STORAGE` | SAF tree permission | MediaStore |
| 11 to 14 (API 30 to 34) | All Files Access (`MANAGE_EXTERNAL_STORAGE`), granted in system settings | SAF tree permission | MediaStore |
| 15 (API 35) | All Files Access, same as 11 to 14 | SAF tree permission | MediaStore |

Rules:
- The app asks for All Files Access only when the user turns on "Storage Access" in the Allow Access screen, and explains that it is needed to browse and manage files on the device. Without it, the app works with media and SAF-granted folders only, and the Home screen shows a banner: "Turn on All Files Access to manage all files."
- Play Store policy for `MANAGE_EXTERNAL_STORAGE` requires a declaration. Section 19 covers the declaration and the core-functionality justification.
- Android/data and Android/obb: on Android 11 and later these folders are not accessible through normal paths. The app shows them as "Limited by Android" with an explanation and offers a SAF grant for the specific app folder where the system allows it. The app never attempts to bypass this.

### 3.3 Permissions

| Permission | When requested | Purpose |
|---|---|---|
| `MANAGE_EXTERNAL_STORAGE` | Storage Access toggle in Allow Access, or from the Storage banner | Browse and manage files on internal storage |
| `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO` (API 33+) | Photos & Media toggle | Show media thumbnails and categories when All Files Access is off |
| `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE` (API 26 to 32 only) | Storage Access toggle | Same as above on older versions |
| `POST_NOTIFICATIONS` (API 33+) | Notifications toggle | Operation progress and reminders |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | Automatically when a long operation starts | Copy, move, compress |
| `USE_BIOMETRIC` | First time the user opens Safe Folder | Unlock Safe Folder |
| `ACCESS_NETWORK_STATE` | Only for update check | Skip the check when offline |

No `INTERNET` permission is needed for the core app. An update check and help links use the browser. The manifest declares `INTERNET` only if the update check is enabled, and the Data Safety form reflects that.

---

## 4. Visual Design System

### 4.1 Colours (light)

| Token | Value | Use |
|---|---|---|
| `Background` | #F2F2F7 | Screen background |
| `Surface` | #FFFFFF | Cards, rows, bottom bar |
| `SurfaceMuted` | #F5F5F7 | Search field, grey chips, storage track |
| `TextPrimary` | #000000 | Titles, file names |
| `TextSecondary` | #8E8E93 | Metadata, subtitles |
| `TextTertiary` | #C7C7CC | Empty state hints, placeholder |
| `Divider` | #C6C6C8 at 50% | Row separators |
| `Accent` | #FF9500 | Primary buttons, toggles on, active tab, selected chip, check, storage ring |
| `AccentTint` | #FF9500 at 12% | Selected row background |
| `ToggleOff` | #E9E9EB | Toggle track off |
| `Destructive` | #FF3B30 | Delete, empty trash, cancel of irreversible actions |
| `FolderYellow` | #FFC83D | Folder icon body |
| `FolderYellowDark` | #F0A800 | Folder icon tab shade |
| `TypeImage` | #FF9500 | Images category icon |
| `TypeVideo` | #7B61FF | Videos category |
| `TypeDocument` | #2F7CF6 | Documents (DOCX) |
| `TypePdf` | #FF9500 | PDF |
| `TypeAudio` | #7B61FF | Audio files (purple note icon, as in references 1 and 2) |
| `TypeVideo` | #7B61FF | Videos category icon (violet play icon, reference 2) |
| `TypeVideoBlue` | #2F7CF6 | Videos tile in Search (reference 1 right) |
| `TypeImageGreen` | #34C759 | Images tile in Search (reference 1 right) |
| `TypeApps` | #34C759 | Apps category icon (green cube, reference 2) |
| `TypeSpreadsheet` | #34C759 | XLSX |
| `TypeArchive` | #8E8E93 | Archive files |
| `TypeOther` | #8E8E93 | Unknown files |
| `ScrimDim` | #000000 at 45% | Bottom sheet and selection dim |

### 4.2 Colours (dark)

The dark theme is included for release. Mapping:
- `Background` #000000, `Surface` #1C1C1E, `SurfaceMuted` #2C2C2E, `TextPrimary` #FFFFFF, `TextSecondary` #8E8E93, `Divider` #38383A, `Accent` #FF9F0A, `AccentTint` #FF9F0A at 18%, `ToggleOff` #39393D, `Destructive` #FF453A, folder and type colours unchanged.

### 4.3 Typography (Inter, bundled, OFL)

| Token | Size / line height | Weight | Use |
|---|---|---|---|
| `LargeTitle` | 34sp / 41sp | Bold 700 | Home title "File Manager", "Recent Files" |
| `HeroTitle` | 34sp / 41sp | Bold 700 | Splash "File Manager", "Allow Access" |
| `ScreenTitle` | 17sp / 22sp | SemiBold 600 | Top bar titles, "Internal Storage", "Move to" |
| `SectionHeader` | 22sp / 28sp | SemiBold 600 | "Today", "Collections", "Storage Locations" (reference headers are large) |
| `SectionCaption` | 17sp / 22sp | Regular 400, `TextSecondary` | "Choose Destination", "Location", "File Properties" |
| `RowTitle` | 17sp / 22sp | Regular 400 | File names, folder names, settings rows |
| `RowCaption` | 13sp / 18sp | Regular 400, `TextSecondary` | Size and date lines |
| `CardTitle` | 15sp / 20sp | Medium 500 | Category tile labels, collection titles |
| `ChipLabel` | 15sp / 20sp | Medium 500 | Filter chips |
| `ButtonLabel` | 17sp / 22sp | SemiBold 600 | Primary buttons |
| `Link` | 15sp / 20sp | Regular 400, `TextSecondary` | "Not Now", "See all" (with Accent for See all) |
| `Storage` | 22sp / 28sp | SemiBold 600, tabular | Storage used figure "72.3 GB" |
| `Mono` | 13sp / 18sp | Regular, JetBrains Mono | Path breadcrumbs (optional, not used by default) |

Text scales to 200%. Rows grow. Layouts never clip.

### 4.4 Shapes, sizes, spacing

| Element | Value |
|---|---|
| Screen horizontal padding | 20dp |
| Top bar height | 56dp; round back and action buttons 44dp, white fill, soft shadow (elevation 2dp, ambient 8% black) |
| Search field | 44dp high on Home, 56dp high on Search, 22dp radius, `SurfaceMuted` fill, leading magnifier 20dp |
| Card | 20dp radius, `Surface` |
| Row | 64dp minimum; thumbnail or icon 48dp at 12dp radius (media) or folder icon 48dp (folders) |
| Row separator | 0.5dp, inset 76dp from start (matches reference) |
| Filter chip | 36dp high, pill, 16dp horizontal padding, 8dp gap |
| Storage donut | 104dp outer diameter, 12dp stroke, track `SurfaceMuted`, arc `Accent` |
| Category tile | 96dp high, 1:1 width of 4-column grid with 12dp gaps, icon 32dp, label `CardTitle` |
| Collection card | half width, 84dp high, 20dp radius |
| Bottom tab bar | 64dp content height plus navigation inset; `Surface` pill 24dp from bottom, 20dp horizontal margin, 24dp radius |
| Bottom action bar (folder and selection) | 64dp, same pill as tab bar, four equal items |
| Selection check | 24dp circle, `Accent` fill, white check 14dp; empty state 24dp circle with 1.5dp `TextTertiary` stroke |
| Toggle | 51dp × 31dp |
| Primary button | 56dp high, 28dp radius, `Accent` fill, white `ButtonLabel` |
| Bottom sheet | 24dp top radius, 36dp × 5dp drag handle |
| Onboarding dots | 8dp circles, 8dp gap; active `Accent` 8dp, inactive `TextTertiary` 8dp at 60% |
| Splash hero | 220dp tall vector folder |
| Allow Access hero | 200dp tall, vector shield-on-folder with check badge 36dp |

### 4.5 Motion
- Screen transitions: horizontal slide 300ms, standard ease-out. Reduce Motion: fade 150ms.
- Chip selection: fill cross-fade 200ms.
- Selection toggle on a row: check scales from 0.6 to 1.0 over 180ms with spring damping 0.8.
- Bottom sheet: spring open, 350ms.
- Progress: determinate bar updates no more than 10 times per second.
- Donut: animates from 0 to value over 600ms on first show only.

### 4.6 Icons
Outlined, 1.5dp stroke, 24dp. Full list used: search, more (three dots vertical), grid, list, sort chevron, back, close, trash, share, open-external, folder, folder-plus, paste, move (folder with arrow), copy, rename (pencil), compress (box with lines), details (info), wallpaper (image frame), star, gear, clock (history), calendar, dimensions (corner brackets), size (box), location (drive), storage (stack), sd card, phone, document, image, video, audio, download, apps (cube), favourite (star filled for active), lock (safe folder), shield-check, bell, camera-lens, broom (clean-up), chevron right, check, plus, keyboard, tab icons (house, folder, clock, person).

---

## 5. Navigation and Information Architecture

### 5.1 Tabs
1. **Home**: overview, categories, collections, storage locations.
2. **Files**: storage roots (Internal Storage, SD card, cloud providers the user added) and the folder browser.
3. **Recent**: recently used and recently modified files, grouped by day.
4. **Me**: storage summary, Safe Folder, Trash, Favourites, Duplicates, Large Files, Clean Up, Settings, About.

### 5.2 Routes
- `Splash`, `Onboarding(page)`, `AllowAccess`
- `Home`, `Files`, `Recent`, `Me`
- `Search(scope)`, `SearchResults(query)`
- `Folder(path)` (path URL-encoded; works with volume IDs for SD card)
- `Selection` (overlay state on Folder and Recent, not a route)
- `FileDetails(path)`, `StorageDetails(volume)`
- `CreateFolder(parentPath)`, `MoveTo(sourcePaths, mode)` where mode is MOVE or COPY
- `MoreOptions(selection)` (bottom sheet)
- `Trash`, `SafeFolder`, `Favourites`, `Duplicates`, `LargeFiles`, `CleanUp`
- `Settings`, `Storage`, `About`, `OpenSourceLicenses`

### 5.3 Back behaviour
- Folder: back goes to the parent folder; at the volume root it goes to Files.
- Selection mode: back clears the selection first, then leaves selection mode.
- Bottom sheets: back dismisses the sheet.
- Root tabs: back on Home exits the app; back on other tabs goes to Home.

---

## 6. Screens

### 6.1 Splash (onboarding page 1) [Reference 4, left]

- Background `Background` with a soft flowing wave shape in `Surface` and `#E5E5EA` at 40% (drawn as vector curves, not a photograph).
- Hero: vector folder, 220dp tall, centred at 38% of screen height. Two stacked sheets (`Surface` at 70% and `#FFE3B3` at 40%) behind a front folder body with an orange gradient (#FFB340 top to #FF9500 bottom) and a lighter inner curve, and a soft shadow under it (ellipse, `#FF9500` at 15%, blur 16dp).
- Title "File Manager" in `HeroTitle`, centred, 36dp below the hero.
- Subtitle "Organize • Manage • Explore" in `SectionCaption`, centred, 8dp below.
- Page dots at 60% of screen height: three dots, page 1 active.
- Footer text "Smarter File Management" and "for a Better Experience" in `RowCaption`, centred, two lines, 56dp above the navigation inset.
- Behaviour: splash shows for at least 1.2 s while the app initialises. Tapping anywhere or swiping left goes to onboarding page 2. A "Skip" link in the top right (`Link`, `TextSecondary`) goes to Allow Access.

### 6.2 Onboarding pages 2 and 3 (not in references, specified in the same style)

Page 2 "Find anything fast": vector magnifier over a stack of file cards. Title `HeroTitle` "Find anything fast". Body `SectionCaption` "Search names, types and dates across every folder and drive." Page dots: page 2 active.

Page 3 "Keep private files safe": vector padlock over a folder. Title "Keep private files safe". Body "Lock sensitive files in Safe Folder, protected by your fingerprint or device lock." Button "Continue" (primary, `Accent`). Page dots: page 3 active.

Both pages: top-right "Skip" link. Swipe left and right moves between pages.

### 6.3 Allow Access [Reference 4, right]

- Top bar: back chevron (44dp round button) at the top left. Back returns to the previous onboarding page.
- Hero: 200dp vector folder in grey tones behind a white card with a black shield outline containing a keyhole, and an orange circle with a white check at its bottom-right (36dp, offset 12dp from the shield). Soft grey shadow beneath.
- Title "Allow Access" in `HeroTitle`, centred, 24dp below hero.
- Body "To manage your files, allow File Manager to access your storage." in `SectionCaption`, centred, two lines, 12dp below title.
- Permission card (20dp radius, `Surface`, 20dp padding, 3 rows, each 72dp, dividers inset 76dp):
  - Storage Access: folder-outline icon. Subtitle "Manage files and folders". Toggle on (default on).
  - Photos & Media: image-frame icon. Subtitle "View your media files". Toggle on (default on).
  - Notifications: bell icon. Subtitle "Get important alerts". Toggle on (default on).
- Primary button "Allow" (56dp, 28dp radius, `Accent`) 24dp below the card, full width minus 40dp.
- "Not Now" text button centred, 16dp below, `Link` style.
- Behaviour:
  - "Allow" requests each enabled permission in order: Storage Access (opens the All Files Access settings page on Android 11 and later, or the runtime permission on Android 10 and earlier), Photos & Media (runtime permission), Notifications (runtime permission on Android 13 and later).
  - If the user denies a permission, its toggle switches off and the screen shows the one-line explanation under that row: "Turn on in Settings to manage files."
  - "Not Now" continues without any permission. The app then shows the Storage banner (Section 3.2).
  - When all decisions are made, the app opens Home.
- Accessibility: each toggle is a switch with its label read first.

### 6.4 Home [Reference 2, left]

- Top bar (56dp, transparent): title "File Manager" in `LargeTitle` at the left, 20dp from the left edge. Right: search button (44dp round) and more button (44dp round). Search opens Search. More opens the Me tab's actions menu (Settings, About, Help).
- Search field (44dp high, 16dp below the title row, full width minus 40dp, `SurfaceMuted`): magnifier icon and placeholder "Search files..." in `TextTertiary`. Tapping opens Search with the field focused.
- Storage card (16dp below the search field, `Surface`, 20dp radius, 96dp high, 20dp padding):
  - Left: storage donut, 104dp outer, 12dp stroke, arc `Accent` at 56%, centre icon (drive-with-slot, 24dp, `TextPrimary`).
  - Middle: "72.3 GB" in `Storage` followed by " / 128 GB" in `Storage` at `TextSecondary`; below, "56% used" in `RowCaption`; below that, a 4dp horizontal progress bar in `Accent` on `SurfaceMuted`, 56% filled.
  - Right: chevron. Tapping the card opens Storage Details (6.10) for internal storage.
  - When multiple volumes exist, the card shows internal storage; SD card is shown under Storage Locations.
  - Data source: `StatFs` for internal, SAF `DocumentFile` free and total for SD and providers where available.
- Categories grid (16dp below the card): 4 columns by 2 rows, 12dp gaps, each tile 96dp high, `Surface`, 20dp radius, icon 32dp above label `CardTitle`:
  - Row 1: Images (orange image icon), Videos (violet play icon), Documents (blue document icon), Audio (green note icon).
  - Row 2: Downloads (blue download arrow), Apps (green cube), Favorites (orange star), Trash (black trash icon).
  - Tap opens Files pre-filtered to that category, with the category name as the title. Apps shows installed packages with the APK file count and an install action; see 6.12.
  - Counts are shown on long press as a tooltip.
- Collections (section header "Collections" in `SectionHeader`, 24dp above, "See all" link in `Accent` at the right, 16dp chevron):
  - Two cards side by side, 84dp high, 20dp radius, 12dp gap:
    - Recent Files: blue clock icon (28dp), title `CardTitle`, subtitle "24 items" in `RowCaption`, chevron. Opens Recent.
    - Favorites: violet star icon, "12 items". Opens Favorites (6.13).
- Storage Locations (section header 24dp above):
  - Card with rows 64dp:
    - Internal Storage: phone icon, title, "72.3 GB / 128 GB" caption, chevron. Opens Files at internal root.
    - SD Card: SD-card icon, "12.6 GB / 64 GB". Shown only when an SD card is mounted. If not mounted, the row is not shown.
    - Each cloud provider the user connected via SAF appears here with its name and its free space if reported.
- Limited-access banner: shown when All Files Access is off, above the storage card: "Turn on All Files Access to manage all files." with "Turn on" link (`Accent`). Dismissible per session.
- Bottom tab bar, Home selected (label and icon `Accent`).

### 6.5 Recent [Reference 1, left]

- Top bar: title "Recent Files" in `LargeTitle` at the left. Right: search button and more button (44dp each, 12dp gap). Search opens Search. More opens: Select, Clear recent list, Sort.
- Filter chips row (16dp below the title, horizontally scrolling, 16dp start padding, 8dp gap):
  - "All" (selected, `Accent` fill, white text), "Images", "Videos", "Documents", "Audio", "Downloads". The chip row scrolls; the last visible chip is cut at the screen edge on purpose, as in the reference.
  - Selecting a chip filters the list instantly. Only one chip selected at a time.
- Section "Today" in `SectionHeader` (20dp from the left, 24dp above, 12dp below). "See all" at the right in `Accent` with chevron. "See all" opens the Recent list filtered to today.
- Today card (`Surface`, 20dp radius, rows 72dp, dividers inset 76dp):
  - Row: thumbnail 48dp at 12dp radius (for images and videos) or file-type icon 48dp (for documents), file name in `RowTitle`, metadata "2.4 MB • 9:41 AM" in `RowCaption`, kebab button (44dp touch target, three dots) at the right.
  - Reference examples: IMG_20251205_094112.jpg (2.4 MB, 9:41 AM, photo thumbnail), VID_20251205_093502.mp4 (12.8 MB, 9:35 AM, video thumbnail with white play icon on red #FF3B30 square), Notes.docx (432 KB, 8:20 AM, blue document icon).
- Section "Yesterday" with "See all" (same as Today).
- Yesterday card: Screenshot_20251204_210124.png (1.6 MB, Dec 4), Study Material.pdf (3.2 MB, Dec 4, PDF orange icon), Song.mp3 (5.7 MB, Dec 4, purple note icon in `TypeAudio`).
- Older days: "Earlier this week", "Earlier", grouped the same way.
- Quick Access card (16dp below the last card, `Surface`, 20dp radius, 20dp padding):
  - Title "Quick Access" in `SectionHeader`, 16dp below the top of the card.
  - Four tiles in a row, each 72dp high, `SurfaceMuted`, 16dp radius, 8dp gap: Favorites (star icon), Safe Folder (padlock), Trash (trash icon), Manage (grid icon). Labels `Caption`, 13sp, centred under icons.
  - Tap Favorites opens Favourites (6.13). Safe Folder opens the unlock flow (6.14). Trash opens Trash (6.12). Manage opens Me.
- Bottom tab bar, Recent selected (icon and label `Accent`).
- Empty state (no recent files): illustration (vector clock over folder), title "Nothing opened yet", body "Files you open or change appear here.", no button.

### 6.6 Search [Reference 1, right]

- Top bar: search field (56dp high, 28dp radius, `SurfaceMuted` fill, magnifier 22dp, placeholder "Search in Files..." in `TextTertiary`, clear button appears when text is non-empty). Field spans the width minus the Cancel label area (Cancel is 80dp wide). "Cancel" in `Accent` at the right, `RowTitle` size, returns to the previous screen and clears the query.
- The field receives focus on open and shows the keyboard.
- Search is live: results replace the lower content after 150 ms of no typing, using the FTS5 index (Section 8). When a query is entered, the lower content becomes Results (Section 6.6.1).
- "Search by Type" section header (`SectionHeader`, 24dp below the field, 16dp from the left):
  - Four tiles in a row, each 80dp × 96dp, `Surface`, 20dp radius, 12dp gap. Icon colours as in reference 1 (right): Images green `TypeImageGreen` #34C759, Videos blue `TypeVideoBlue` #2F7CF6, Documents orange `TypePdf` #FF9500, Audio purple `TypeAudio` #7B61FF. Labels `CardTitle`.
  - Tapping a tile sets the type filter and opens Results with that filter.
- "Search History" section header with "Clear" link at the right (`Link`, `Accent`):
  - Card with rows 56dp, each with clock-with-arrow icon, the search term (Screenshot, Study Material, IMG_2025, Download) in `RowTitle`, chevron. Tapping a row runs that search. Swipe left deletes a row.
  - "Clear" removes all history after confirmation.
  - History holds the last 20 queries.
- "Advanced Search" section header (`SectionHeader`, 24dp above):
  - Three dropdown chips in a row: Date ▾, Size ▾, Type ▾. Pills 40dp high, `SurfaceMuted`, `ChipLabel`. Tapping opens a menu for that filter.
  - Card with three rows 52dp:
    - From: calendar icon, "Select Date" in `TextSecondary` at right, chevron. Opens a date picker (Material date picker styled to the app).
    - To: same as From.
    - Size: stack icon, "Any Size" at right, chevron. Opens a menu: Any, Under 1 MB, 1–10 MB, 10–100 MB, Over 100 MB, Custom.
  - Card rows separated by dividers inset 56dp.
- Search button (primary, full width minus 40dp, 56dp high, 28dp radius, `Accent`, magnifier icon and "Search" in `ButtonLabel`), 24dp below the card. Runs the query with the chosen filters.
- Behaviour of advanced filters: Date From and To define a range on modification date. Size defines a size range. Type restricts categories. Filters combine with AND.

#### 6.6.1 Search results
- Header row: result count "128 results" in `RowCaption`, with a filter summary chip if filters are active ("Images • 1–10 MB") and a clear-filters button.
- List uses the same row component as folders and recent files, with the matched part of the name in bold `Accent`.
- Each row shows the path under the name in `RowCaption` (for example "Internal Storage / Download").
- Tap opens the file or the folder containing it, depending on the setting "Open result in folder" (default: file opens, long press shows "Open folder").
- Empty results: "No matches" in `ScreenTitle`, body "Try a different name or remove a filter.", with a "Clear filters" button when filters are active.

### 6.7 Files tab (storage roots)
- Title "Files" in `LargeTitle`, search and more buttons at the right.
- Card "Storage" with rows 64dp: Internal Storage, SD Card (when mounted), each connected cloud provider (for example "Google Drive", shown with its provider icon from the system). Each row shows the used and total space when available.
- "Add cloud or other location" row at the bottom of the card, `Accent` text, plus icon. Opens the SAF picker to add a document provider.
- Tapping a root opens the Folder browser (6.8) at that root.

### 6.8 Folder browser: Internal Storage [Reference 2, right]

- Top bar (56dp): back button (44dp round) at the left, title "Internal Storage" in `ScreenTitle` centred, search and more buttons at the right.
- Toolbar row (16dp below the top bar, 20dp horizontal margin):
  - Left: sort chip "Name" with a down chevron (`SurfaceMuted`, 40dp high, pill). Tapping opens the sort menu: Name, Date modified, Size, Type; with Ascending and Descending as a toggle; folders first (default on).
  - Right: view-mode segmented control, 80dp × 40dp, `SurfaceMuted` track, two segments: grid (selected: `Accent` fill, white icon) and list (icon `TextSecondary`). Grid mode shows folders and files in a 3-column grid with 12dp gaps; list mode shows rows.
- Breadcrumb row (below the toolbar, 8dp gap, `RowCaption`, `TextSecondary`): home icon, a separator chevron, each path part as a tappable crumb. The current crumb is `TextPrimary`. Long crumb paths scroll horizontally.
- Folder list (list mode), a `Surface` card, 20dp radius, 16dp inset from the screen edges:
  - Each folder row: folder icon 48dp (`FolderYellow` body with `FolderYellowDark` tab), name in `RowTitle` (Android, DCIM, Download, Movies, Music, Pictures, Documents, Other), subtitle "12 items • Dec 1, 2025" in `RowCaption`, chevron.
  - Row height 72dp, dividers inset 76dp.
  - Files appear after folders in the same list, with type icons and sizes.
- Grid mode: folder tiles 1:1 with the folder icon 56dp and name below in `RowCaption`, two lines max.
- Bottom action bar: 64dp, four items equal width, pill as in 4.4: New Folder (folder-plus), Paste (paste icon; disabled and dimmed when the clipboard is empty), Sort (sort icon), More (three dots). Icons 24dp, labels `Caption` 12sp.
- Pull-to-refresh rescans the folder.
- Empty folder: empty state with folder illustration, "This folder is empty", body "Add files here or create a new folder." and a "New Folder" button.
- Long press a row: enters Selection mode with that row selected.
- Tap a folder: opens it. Tap a file: opens it with the best app (Open intent with `FLAG_GRANT_READ_URI_PERMISSION`); if no app can open it, show "No app can open this file. Share it instead?".
- Folder load: first 300 items render immediately; the rest load in pages of 300 as the user scrolls.

### 6.9 Selection mode [Reference 3, left]

- Top bar: close button (X, 44dp round) at the left; title "3 Selected" in `ScreenTitle` centred (the number updates live; singular "1 Selected"); at the right, trash button (44dp round, trash icon) and more button (44dp round). Trash moves all selected items to Trash (Section 9.1) after a confirmation that names the count.
- Filter chips row (16dp below top bar): "All" (selected), "Images", "Videos", "Documents", and more chips scrolling. In selection mode chips filter the visible list without losing the selection. The selected count is kept for items hidden by a filter, and the title shows "3 Selected" with a small note "(2 hidden)" when applicable.
- Breadcrumb row (as 6.8).
- Rows (72dp each, 12dp between rows as separate cards, `Surface`, 16dp radius, 8dp inset from the edges as shown in the reference):
  - Selected row: background `AccentTint`, check circle (24dp, `Accent` fill, white check) at the right, centred vertically, 16dp from the right edge.
  - Unselected row: `Surface`, empty check circle (24dp, 1.5dp `TextTertiary` stroke) at the right.
  - Row content: thumbnail 48dp or type icon, name in `RowTitle`, metadata "2.4 MB • Dec 5, 9:41 AM" in `RowCaption`.
- Tapping a row toggles its selection. Drag across rows selects a range (drag-select). Select All is in the more menu.
- Bottom action bar (64dp pill, 4 items): Share (share icon), Move (folder-with-arrow icon), Delete (trash icon, `Destructive` label), More (three dots). Each item: icon 24dp, label `Caption`.
  - Share: system share sheet with all selected files (`ACTION_SEND_MULTIPLE` when more than one).
  - Move: opens Move to (6.11) with the selection.
  - Delete: moves to Trash after confirmation.
  - More: opens More Options (6.9.1).
- Back: clears selection first, then leaves Selection mode.

#### 6.9.1 More Options sheet [Reference 3, right]
- Scrim `ScrimDim` over the screen behind. The top bar and rows behind the sheet dim but remain visible.
- Sheet: `Surface`, 24dp top radius, drag handle 36dp × 5dp at 8dp from the top.
- Title "More Options" in `ScreenTitle`, left-aligned, 20dp from the left, 16dp below the handle.
- A card (20dp radius, `Surface`) with 10 rows, each 52dp, icon 24dp at 16dp from the left, label `RowTitle` at 56dp from the left, dividers inset 56dp:
  1. Open (open-external icon)
  2. Share (share icon)
  3. Move to (folder-with-arrow)
  4. Copy to (copy icon)
  5. Rename (pencil icon)
  6. Compress (box-with-lines)
  7. Details (info icon)
  8. Set as Wallpaper (image-frame icon)
  9. Add to Favorites (star icon) — toggles to "Remove from Favorites" when already favourite
  10. Properties (gear icon)
- Availability rules, so every row either works or is absent:
  - Open: single item only.
  - Share: always.
  - Move to, Copy to: always.
  - Rename: single item shows the rename dialog; multiple items open Batch Rename (6.9.2).
  - Compress: always; creates a ZIP next to the selection (name default "Archive.zip", or the folder name for one folder).
  - Details: single item only.
  - Set as Wallpaper: single image only (JPEG, PNG, WebP). Hidden otherwise.
  - Add to Favorites: always, for files and folders.
  - Properties: single item shows Details (6.10); multiple items show the combined size and count.
- Bottom: "Cancel" button, full width minus 40dp, 56dp high, `SurfaceMuted`, 28dp radius, `ButtonLabel` `TextPrimary`, 12dp below the card.
- Tapping a row runs the action and closes the sheet, except Rename and Move which open their own screens or dialogs.
- Sheet opens with the 350 ms spring (4.5).

#### 6.9.2 Batch rename
- Dialog (20dp radius, `Surface`), title "Rename 3 items", body rows:
  - Pattern field with placeholder "Name_{n}".
  - Tokens: {name} (original name without extension), {n} (number), {date} (modified date), {ext} (extension). Chips to insert tokens.
  - Start number (default 1), padding (1 to 6 digits).
  - Preview list showing the first three new names.
- Buttons: Cancel (text, `TextSecondary`) and Rename (primary, `Accent`).
- Conflicts are detected before applying; the conflict dialog (7.3) appears if any new name already exists.

### 6.10 File Details [Reference 5, left]

- Top bar (transparent over the content): back button (44dp round) at the left; share button (44dp round, share icon) and more button (44dp round, three dots) at the right.
- Preview card (20dp radius, 20dp margin, 360dp high):
  - Images: the image fits with its aspect ratio, `Surface` background, 20dp radius clip.
  - Videos: the first frame, with a centred white play button (56dp circle, 30% black fill).
  - PDF and documents: the first page rendered, or a document glyph if rendering fails.
  - Other types: the type icon on `SurfaceMuted`.
  - Page counter pill at the top right of the preview: "1 / 1" in white on `#1C1C1E` at 60%, `Caption`. For multi-page docs, the count shows the current page.
- File summary row (`Surface` card, 20dp radius, 76dp high):
  - Left: type icon 48dp (for JPEG, a purple document-with-mountain glyph, matching reference 5 left; other types use their colour from 4.1).
  - Name in `CardTitle`, metadata "4.8 MB • JPEG Image" in `RowCaption`.
- Details card (`Surface`, 20dp radius), rows 64dp with two lines (label `RowTitle`, value `RowCaption` below), chevron on rows that open something:
  - Location: "Internal Storage / Pictures". Tap opens the containing folder.
  - Modified: "Dec 2, 2025 • 9:41 AM". Tap shows Created, Modified, Accessed in a sheet.
  - Dimensions: "4032 × 3024" (images and video). Not shown for other types.
  - Size: "4.8 MB". Tap shows exact bytes.
  - Duration (video and audio only), MIME type, Checksum (SHA-256, computed on tap, copyable), and Permissions (read and write status) also appear for the relevant types.
- Bottom action bar (64dp pill, 4 items): Open (open-external), Share, Delete (trash, `Destructive`), More. Same behaviour as 6.9 for each.

### 6.11 Move to / Copy to [Reference 6, right]

- Top bar: back button (44dp round) at the left, title "Move to" in `ScreenTitle` centred (title reads "Copy to" in copy mode), search button (44dp round) at the right.
- Source card (`Surface`, 20dp radius, 80dp high, 16dp padding):
  - Thumbnail 56dp at 12dp radius (first item), name "IMG_20251205_094112.jpg" in `RowTitle`, size "2.4 MB" in `RowCaption`. For multiple items: "3 items • 15.6 MB". Chevron opens the selection list for review.
- "Choose Destination" section header (`SectionCaption`, 24dp above the list, 20dp from the left).
- Destination list (`Surface`, 20dp radius, rows 72dp, each row a separate 8dp-spaced card as in the reference, 16dp radius each, `Surface`):
  - Internal Storage (selected in the reference): drive/phone icon (orange outline) with name in `RowTitle`, "72.3 GB / 128 GB" in `RowCaption`. Selected row background `AccentTint`, check circle at the right (24dp, `Accent`).
  - SD Card: SD icon, "12.6 GB / 64 GB". Shown when mounted.
  - Documents: folder icon, "3.2 GB" (free space or item size; the row shows free space, label "3.2 GB free").
  - Download: download icon, "8.1 GB".
  - Movies: play-frame icon, "6.4 GB".
  - Music: note icon, "4.8 GB".
  - Each unselected row has an empty radio (24dp, 1.5dp `TextTertiary` stroke) at the right.
  - Rows are the user's folders plus the default ones. The list ends with "New Folder" (folder-plus icon, `Accent` text) that opens Create Folder (6.12) with this destination.
- Move button (primary, 56dp, `Accent`, "Move", full width minus 40dp, 28dp radius), 24dp below the list. In copy mode the label is "Copy".
- Cancel (text button, centred, `Link`, 16dp below Move).
- Behaviour:
  - Choosing a destination is required before Move is enabled. Destination can be the same as the source folder, in which case Move is disabled with the note "Choose a different folder."
  - Moving into a subfolder of a moved folder is refused: "A folder can't be moved into itself."
  - Move runs as a journalled operation (7.5). Progress appears as a foreground notification and an inline progress card in the Files tab.
  - Conflicts follow 7.3.

### 6.12 Create Folder [Reference 6, left]

- Top bar: back button (44dp round) at the left, title "Create Folder" in `ScreenTitle` centred, "Done" at the right in `Accent` `ButtonLabel` size (17sp SemiBold).
- Hero: vector folder (orange gradient as the splash, 150dp wide), centred, 40dp below the top bar.
- Name field (56dp high, 20dp radius, `Surface`, 16dp horizontal padding):
  - Text "New Folder" pre-filled and selected, with the cursor in `Accent` (2dp wide, 22dp tall).
  - Clear button (20dp circle, `TextTertiary` fill, white X) at the right, shown when text is non-empty.
- "Location" section header (`SectionCaption`, 24dp above, 20dp from the left).
- Location card (`Surface`, 20dp radius, 64dp high): home icon, "Internal Storage" in `RowTitle`, "72.3 GB / 128 GB" in `RowCaption`, chevron. Tapping opens Move to's destination picker in folder-only mode.
- Keyboard: the system keyboard appears below. The area above it is kept clear; the content scrolls so the name field and location card remain visible.
- Done: validates and creates the folder. Validation:
  - Empty name: Done is disabled.
  - Names may not contain / or the characters \ : * ? " < > | on any volume, and may not be "." or "..". Invalid characters show "Folder names can't contain / \\ : * ? \" < > |" under the field.
  - Name already exists in the location: "A folder named '{name}' already exists." with the field kept for editing.
  - Name length above 255 bytes is refused with a message.
- On success: the new folder opens in the Folder browser with its name highlighted for one second, and a snackbar "Folder created".
- Back with a changed name shows the dialog "Discard folder?" with Discard (`Destructive`) and Keep Editing. Back with the unchanged default name leaves without a dialog.

### 6.13 Favourites
- Title "Favorites" in `LargeTitle` with back button and search.
- Filter chips (Images, Videos, Documents, Folders).
- Card list (as Recent). Each row has a filled star at the right; tapping the star removes the item from favourites. Swipe left also removes.
- Empty state: star illustration, "No favorites yet", body "Tap More on a file and choose Add to Favorites."

### 6.14 Safe Folder
- First use: explains "Files here are encrypted and locked with your fingerprint or device lock. They are not shown in other apps." Button "Set up Safe Folder" (primary). Set-up runs BiometricPrompt with device credential fallback, then creates the Keystore key.
- Locked state: vector padlock, title "Safe Folder", body "Unlock to view your private files.", primary button "Unlock". Unlock runs BiometricPrompt; after 5 failed attempts, the system's lockout applies and the app shows the system message.
- Unlocked state: list of files in the same row component, with a lock badge in the top bar and a "Lock now" button in the more menu. Auto-lock after 2 minutes in background (setting: 1, 2, 5, or 10 minutes, or immediately).
- Adding files: "Move to Safe Folder" from More Options. Files are encrypted in 64 KB chunks with AES-256-GCM, each chunk authenticated; the original is deleted only after the encrypted copy verifies (SHA-256 match on decrypt-and-compare). Interruptions leave the original in place (journal, 7.5).
- Opening a file: decrypts to a cache file that is deleted when the viewer closes or the folder locks. The viewer shows a warning once per session: "Opened files are temporarily stored on this device until you close them."
- Safe Folder files are excluded from search results when locked, from Recent, from Duplicates, and from cloud and device backups.
- Recover: "Move out of Safe Folder" restores the file to a chosen folder after decrypt and verify.
- Forgot biometrics: the device credential path always works; the app has no separate password.

### 6.15 Trash
- Title "Trash" in `LargeTitle`, back button, "Empty" text button (`Destructive`) at the right.
- Summary card: "24 items • 1.2 GB" and "Items are kept for 30 days." in `RowCaption`.
- Rows (as Recent) with an extra line "Deleted Dec 3 • from Download" and the days remaining chip "27 days left" (`ChipLabel`, `SurfaceMuted`).
- Row actions: Restore (to original path; if the original folder is gone, asks for a destination), Delete now (confirm).
- Multi-select with the same selection mode as 6.9. Bottom action bar: Restore, Delete, Empty (clear all).
- Retention: items older than the retention setting (default 30 days, options 7, 14, 30, Never) are removed by a daily WorkManager job, with a notification only if the user chose "Notify me before items are removed".
- Empty state: trash icon, "Trash is empty", body "Deleted files are kept here for 30 days so you can restore them."

### 6.16 Me tab
- Title "Me" in `LargeTitle`.
- Storage summary card: the same donut as Home with the internal storage value and a "Storage details" row.
- Tools card (rows 64dp, icon, title, chevron):
  - Safe Folder (padlock), Trash (trash, with count badge), Favorites (star), Duplicates (two-file icon, "Find identical files"), Large Files (box icon, "Files over 100 MB"), Clean Up (broom icon, "Free up space").
- Settings card: Settings (gear), Help (question icon, opens the help page in the browser), Rate App (star, opens Play Store), Share App (share icon, system share sheet with the store link), About (info icon).
- Footer text: "Files stay on this device." in `RowCaption`, centred.

### 6.17 Duplicates
- Scan starts from the Duplicates row or Clean Up. Stage 1 groups by size; Stage 2 hashes only same-size candidates (first 64 KB, then full SHA-256 for matches). Progress shown as "Checking 1,240 of 5,300 files".
- Result: groups of identical files, each group with a header "3 copies • 7.2 MB each • Save 14.4 MB" and rows with the path under the name.
- Each group has "Keep newest" and "Keep oldest" quick actions, plus a manual selection. Actions move the others to Trash after confirmation.
- Default never auto-selects a file to delete; the user must confirm each group.
- Empty result: "No duplicate files found" with a short explanation of what was scanned.

### 6.18 Large Files
- Filter chips: Over 100 MB (default), Over 500 MB, Over 1 GB, Custom.
- List sorted by size, largest first, with size in orange when above 1 GB.
- Multi-select and bottom bar as Selection mode.
- Empty state: "No large files" with the chosen threshold in the body.

### 6.19 Clean Up [Reference 5, right, card "Clean Up Space"]
- Title "Clean Up" in `LargeTitle` with back button.
- Summary card: the donut at 72% used with "Free up space by removing junk files." in `RowCaption`.
- Cleanup categories, each row shows its size and a checkbox:
  - Empty folders (count and size).
  - Temporary files created by this app and by files manager operations (the app's own cache only).
  - Downloaded APK files already installed (APKs whose package is installed with the same version code).
  - Trash older than retention (from 6.15).
  - Duplicate files (links to 6.17).
  - Large files (links to 6.18).
- Everything listed is a suggestion. Nothing is removed until the user taps "Clean" and confirms. Items are moved to Trash except empty folders and the app's own cache, which are removed directly and reported.
- Result: "Freed 1.4 GB" with a list of what changed, and a "Done" button.
- The app does not clean other apps' caches. Android does not allow it, and the screen says so in one line under the title: "Android doesn't allow clearing other apps' data."

### 6.20 Storage Details [Reference 5, right, titled "Storage" per D5]
- Top bar: back button, title "Storage" in `ScreenTitle` centred, more button at the right.
- Donut card: 200dp wide ring, 16dp stroke, arc `Accent` to the used percentage (72%), centre label "72%" in `Storage` and "Used" in `RowCaption`. At the right: "Internal Storage" in `RowTitle`, "72.3 GB / 128 GB" in `RowCaption`, and a 4dp progress bar. The donut and labels are arranged as in the reference.
- Manage Storage row (`Surface`, 20dp radius, 56dp high, chevron): opens Clean Up (6.19).
- "File Properties" section header (`SectionCaption`), then a card with rows 52dp, label at left and count at right in `RowTitle`:
  - Total Files, Folders, Images, Videos, Audio, Documents, Other.
  - Counts come from the index. Tapping a row opens Search pre-filtered to that type.
- Storage by type: a stacked bar below the card, one segment per category in its colour, with a legend. Optional, shown when the index is complete.
- Clean Up Space card at the bottom: broom icon (48dp, orange-black illustration), title "Clean Up Space" in `SectionHeader`, subtitle "Free up space by removing junk files." in `RowCaption`, chevron. Opens Clean Up.

### 6.21 Settings
- Top bar: back button, title "Settings" in `ScreenTitle` centred.
- App header card (`Surface`, 20dp radius, 96dp high): app icon (64dp, rounded 16dp, a folder glyph in orange gradient on white), "File Manager" in `SectionHeader`, "Version 1.0.0" in `RowCaption`.
- Sections with a section header in `SectionCaption` above each card, rows 52dp, dividers inset 16dp:

**Appearance**
- Theme: System (default), Light, Dark.
- Accent colour: Orange (default), Blue, Green, Purple.
- Grid or list view: Default to list (default), or grid.
- Thumbnails: On (default), Off (saves data on slow storage).

**Browsing**
- Show hidden files: switch, default off.
- Show file extensions: switch, default on.
- Folders first: switch, default on.
- Default sort: Name (default), Date, Size, Type.
- Open result in folder: switch, default off.

**Safety**
- Confirm before delete: switch, default on. Cannot be turned off for permanent delete.
- Trash retention: 7, 14, 30 days (default), Never.
- Notify before trash items are removed: switch, default off.
- Safe Folder auto-lock: 1, 2, 5, 10 minutes, or Immediately (default 2 minutes).
- Safe Folder: chevron opens Safe Folder (6.14).

**Operations**
- Conflict default: Ask (default), Keep both, Skip, Replace (Replace is never the default and asks again for system files).
- Verify copies with checksum: switch, default on for move and Safe Folder, off for copy.
- Keep operation notifications: switch, default on.

**Storage**
- All Files Access: status row showing On or Off; tap opens the system page.
- Rebuild search index: row with chevron; shows progress when running.
- Clear thumbnail cache: row with size and chevron.

**General**
- Language: English (default) and the launch languages in Section 18.
- Check for updates: switch, default off. When on, the app checks once per day over the network (the only network use in the app).
- Notifications: opens the system channel settings.

**About**
- About: opens About (6.22).
- Open Source Licenses: opens the list.
- Help: opens the help page in the browser.

- Reset Settings button (full width, 52dp, `Surface`, 20dp radius, reset icon, "Reset Settings" in `ButtonLabel` `TextPrimary`). Confirmation: "Restore all settings to defaults? Your files are not affected." Reset and Cancel.

### 6.22 About
- Top bar: back button, title "About" in `ScreenTitle`.
- App icon (96dp), name "File Manager" in `LargeTitle`, tagline "Smarter File Management for a Better Experience" in `SectionCaption`, centred.
- Info card (rows 52dp): Version "1.0.0", Build number (from BuildConfig, `yyyyMMdd.nnn`), Developer ("Salim Bin Yousuf", from `strings.xml`), Copyright ("© {year} Salim Bin Yousuf. All rights reserved.").
- Links card (chevron rows): Privacy Policy (browser), Terms of Use (browser), Open Source Licenses, Help & Feedback (email draft to the support address in strings).
- Footer: "Your files stay on this device." in `RowCaption`, centred.

### 6.23 Permission and error states
- Storage permission denied on a folder the app needs: a card in the folder: "Can't open this folder. Grant access to continue." with "Grant access" (primary) that opens the relevant system settings page or SAF picker.
- Read-only location (for example a read-only SD card or a write-protected drive): a banner "This location is read-only." and write actions are hidden, not disabled.
- Storage full during an operation: the operation stops, the journal keeps the state, the message reads "Not enough space on {volume}. The operation is paused. Free up space to continue." with Resume and Cancel.
- File in use or locked by the system: "This file is in use and can't be changed right now." with Retry.
- Corrupt archive on extract: "This archive is damaged and can't be extracted. {n} files were extracted before the error." with Keep extracted files and Remove them.

---

## 7. File Operations Engine

### 7.1 Operation types
Copy, Move, Delete (to Trash), Permanent delete, Rename, Create folder, Compress, Extract, Move to Safe Folder, Move out of Safe Folder, Restore from Trash, Batch rename.

### 7.2 Execution
- Each operation is planned first: the planner expands folders into a list of file tasks, counts bytes, checks free space on the destination volume (with a 2% reserve), and detects conflicts. The plan is shown only for operations that run longer than 2 seconds, otherwise it runs straight away.
- Execution runs on `Dispatchers.IO` inside a foreground service for operations that touch more than one file or more than 16 MB.
- Same-volume move uses an atomic rename. Cross-volume move copies then verifies then deletes the source.
- Progress reports bytes and file count. The notification shows the current file name and a determinate bar. Cancel is in the notification and on the screen.
- Pause stops after the current chunk; resume continues from the journal.

### 7.3 Conflicts
- When a destination name exists, the conflict dialog shows both files side by side (name, size, modified date, thumbnail).
- Actions: Replace, Keep both (adds " (2)" to the new name), Skip, and "Apply to all" checkbox. Cancel stops the operation.
- Replace keeps the original in Trash until the operation completes, so the replaced file can be restored.
- Folder conflicts merge contents, then ask per file.

### 7.4 Copy fidelity
- Preserves modified time, file size, and permissions where the destination supports them.
- Metadata that the destination cannot store (for example owner on SD cards) is skipped silently and recorded in the operation log.
- Symbolic links are copied as links when the destination supports them, otherwise skipped with a log entry.

### 7.5 Journal and recovery
- The journal is a Room table: operation ID, type, source, destination, state per file (PENDING, COPYING, VERIFIED, DONE, FAILED), bytes completed, timestamp.
- On process restart, the app reads unfinished journal entries and asks: "An operation didn't finish. Resume or cancel?" It never resumes without asking.
- Partial copies are written to a `.partial` name in the destination folder and renamed on completion. Partial files that are not in the journal are removed at the next scan.
- Move across volumes deletes the source only after the destination verifies.
- Tested by the kill-test suite (Section 17.3).

### 7.6 Compress and extract
- Compress: ZIP with DEFLATE level 6 (default) or stored. Optional password (AES-256 via zip4j). Progress per file.
- Extract: ZIP, TAR, TAR.GZ. Preserves folder structure and modified times. Rejects entries with absolute paths or ".." (zip-slip protection) and reports them.
- Extract to a new folder named after the archive, unless the user picks another destination.
- RAR and 7z: shown in Files with an archive icon; tapping shows "Not supported yet. Extract with another app." and offers Share.
- Extract with a password: prompt field, wrong password message, retry.

### 7.7 Rename
- Single rename validates the same way as folder name validation (6.12).
- Renaming a file changes its extension only when the user confirms the change in a dialog that says "Change extension?"
- Rename updates the search index and favourites immediately.

---

## 8. Indexing and Search

### 8.1 Index content
- File name, path, size, modified time, created time (where available), MIME type, type category, parent folder, favourite flag, trash flag, Safe Folder flag (for Safe Folder items, only the encrypted name is indexed, and only while unlocked).
- Image and video dimensions and duration (read on index, cached).
- Optional content index (Settings, off by default): text content for TXT, MD, CSV, JSON, HTML, XML, and DOCX (text only). Content indexing is capped at 10 MB per file.

### 8.2 Scan and updates
- Initial scan runs in WorkManager at low priority when the device is charging or idle, and immediately in the foreground with a progress banner "Indexing 12,400 files" if the user opens search during indexing.
- Incremental updates listen for MediaStore changes and for the app's own operations. A daily scan repairs missed changes.
- Folders excluded from index: Android/data, Android/obb (system restriction), and the app's own cache.
- Index is stored in Room with FTS5 for name and content.

### 8.3 Query behaviour
- Case-insensitive, diacritic-insensitive.
- Prefix matching on each word; quotes for exact phrase.
- Filters: type, date range, size range, location (folder or volume).
- Results sorted by relevance, then modified time.
- Highlights matched characters in the name.

### 8.4 Limits
- Hidden files are included in search only when Show hidden files is on.
- The index does not store file contents for Safe Folder items.

---

## 9. Trash, Safe Folder, and Recovery

### 9.1 Trash mechanics
- Trash is a folder in the app's private storage on the same volume where possible, using a hidden `.sawlim-trash` folder on each volume the app has write access to, with a manifest in the app database mapping each trashed item to its original path, size, and deletion time.
- Moving to Trash on the same volume is an atomic rename into the trash folder. Cross-volume moves copy and verify.
- Restore moves the item back to the original path. If the path is occupied, the conflict dialog runs.
- Trash items are not indexed as normal files and do not appear in Home categories except through the Trash row.
- The app never trashes items from locations it cannot write to. Those are deleted only after a permanent-delete confirmation.

### 9.2 Safe Folder mechanics
- Encryption key: AES-256 key generated in Android Keystore, hardware-backed where available, requiring user authentication with BiometricPrompt (device credential or biometric), timeout 0 (per use).
- Each file is encrypted in 64 KB chunks with a unique nonce per chunk; a file header stores the original name (encrypted), size, and chunk count.
- Stored under the app's private storage, not on shared storage.
- Decrypt for viewing writes only to a cache folder with restricted permissions and deletes it on close or lock.
- Losing the device credential or biometrics without a device backup means files cannot be recovered. The set-up screen states this in one sentence before the set-up button.

### 9.3 Recovery
- Interrupted Safe Folder encryption: journal resumes or rolls back on next unlock.
- Corrupt encrypted file: detected by GCM tag failure; shown as "This file is damaged" with Delete from Safe Folder (confirm) and the rest of the folder stays usable.

---

## 10. Storage Analysis

- Internal storage total and free from `StatFs`. SD and provider totals from SAF where available.
- Category totals from the index: images, videos, audio, documents, archives, apps (APK files on storage), other.
- Largest folders list on the Storage screen (top 10 by size, tap to open).
- Storage history is not kept. Values update when the index updates.

---

## 11. Archives

Summarised in 7.6. Additional rules:
- Compressed archives show an archive badge in lists.
- Extract never overwrites without the conflict dialog.
- The app caps extracted size at the free space on the destination minus 2%, checked before starting.

---

## 12. Local Data Model

### 12.1 Room tables
- `file_index`: id, volumeId, path (unique with volumeId), name, size, modifiedAt, createdAt, mime, category, parentPath, width, height, durationMs, favourite, trashed, hash (nullable), indexedAt.
- `file_fts`: FTS5 virtual table over name and content text, with rowid linked to `file_index`.
- `trash_entry`: id, originalPath, trashedPath, volumeId, size, deletedAt, expiresAt, sourceFolderName.
- `favourite`: path, addedAt (also reflected in `file_index.favourite`).
- `recent_entry`: path, lastOpenedAt, lastModifiedSeen.
- `search_history`: id, query, filters, createdAt (capped at 20 rows).
- `operation_journal`: operationId, type, state, started, updated, detailsJson.
- `operation_file`: operationId, sourcePath, destinationPath, state, bytesDone, error.
- `safe_entry`: id, encryptedName, originalSize, chunkCount, createdAt, plainNameHint (encrypted, optional).

### 12.2 DataStore
- All settings from Section 6.21 and the last tab, last folder, view mode, sort, onboarding flag, permission flags (as last seen), and the index version.

---

## 13. Permissions, Privacy, and Security

- Permissions and rationale follow Section 3.3. Each permission is requested only after the user turns on the related feature.
- Data stays on device. The app has no account.
- No analytics SDK. Crash reporting, if used, is opt-in and excludes file names, paths, and content.
- Safe Folder: keys in Keystore, content encrypted, excluded from backups (`android:allowBackup` set with backup rules that exclude the Safe Folder directory and the database rows that reference it).
- Backup: app settings and trash manifest are backed up. Index is excluded (rebuilt). Safe Folder excluded. Journal excluded.
- The app never reads contact, call, SMS, location, or camera data.
- The app's file provider uses scoped grants (`FLAG_GRANT_READ_URI_PERMISSION`) for opening and sharing, with paths limited to the storage the user is viewing.
- Security review: every SAF URI is checked for the right tree grant before use; every archive entry is checked against zip-slip; every chunk of the Safe Folder is authenticated.

---

## 14. Architecture

```
com.filemanager.app
├── App.kt
├── MainActivity.kt
├── navigation/
├── ui/
│   ├── theme/                    // Colours (light and dark), typography, shapes, dimens
│   ├── components/               // TabBar, ActionBar, FileRow, FolderRow, ChipRow,
│   │                             // StorageDonut, CategoryTile, CollectionCard, SelectionCheck,
│   │                             // SearchField, SegmentedToggle, BreadcrumbRow, Sheet,
│   │                             // ConfirmDialog, ConflictDialog, EmptyState, Banner,
│   │                             // ProgressCard, Toggle, SettingsRow, HeroIllustration
│   ├── onboarding/               // Splash, Onboarding pages, AllowAccess
│   ├── home/
│   ├── recent/
│   ├── search/
│   ├── files/                    // Roots, Folder browser, Selection, Move to, Create folder
│   ├── details/                  // File details, Storage details
│   ├── safefolder/
│   ├── trash/
│   ├── tools/                    // Favourites, Duplicates, Large files, Clean up
│   ├── me/
│   ├── settings/
│   └── about/
├── domain/
│   ├── model/                    // FileNode, Volume, Category, OperationPlan, Conflict
│   ├── ops/                      // Planner, Executor, ConflictResolver, Journal
│   ├── search/                   // Query builder, ranking
│   ├── archive/                  // Zip, Tar, Extract with safety checks
│   └── safe/                     // Crypto, Chunking, Unlock policy
├── data/
│   ├── fs/                       // PathFs (java.nio), SafFs (DocumentFile), MediaStoreReader
│   ├── index/                    // Scanner, IndexRepository, FTS
│   ├── trash/                    // TrashRepository
│   ├── local/                    // Room database and DAOs
│   ├── prefs/                    // DataStore
│   └── thumbs/                   // Coil setup and thumbnail generation
├── service/                      // OperationService (foreground), IndexWorker, TrashCleanupWorker
└── di/
```

Rules:
- The UI never performs file I/O. It sends intents to the domain layer and observes state.
- Every path passes through `VolumeResolver`, which decides whether to use `PathFs` or `SafFs`.
- Coroutines use `Dispatchers.IO` for disk, `Dispatchers.Default` for hashing and archive work, and never block the main thread.

---

## 15. Capabilities and Fallbacks

| Capability | Check | Fallback |
|---|---|---|
| All Files Access | `Environment.isExternalStorageManager()` (API 30+) | SAF grants and MediaStore only, with banner |
| SD card | `StorageManager` volumes and SAF tree grant | Row hidden until mounted and granted |
| Media thumbnails from MediaStore | `ContentResolver.loadThumbnail` (API 29+) | Decoded thumbnail via Coil at reduced size |
| HEIF/HEIC preview | Decoder present | Type icon |
| PDF preview | `PdfRenderer` available | Document glyph |
| Biometric unlock | `BiometricManager.canAuthenticate` | Device credential only |
| Notifications | `POST_NOTIFICATIONS` granted | Operation progress shown in app only |
| Wallpaper | `WallpaperManager` available | Row hidden |
| Read-only volume | `File.canWrite` and SAF flags | Write actions hidden |
| Archive format | Format detector | "Not supported yet" for RAR and 7z |
| Trash on volume | Write access and free space | Permanent delete with confirmation |

Nothing in the app is left visible on a device that cannot run it.

---

## 16. Performance and Quality Targets

- Section 0 targets apply.
- Scroll: 60 fps in folders of 10,000 items on a mid-range device.
- Thumbnails: first visible row thumbnail under 120 ms from disk cache, under 400 ms when generated.
- Operation start: under 300 ms from confirm to first byte moving, after planning.
- Index updates: under 2 s after a file operation completes.
- Memory: under 220 MB for a 50,000-item folder; thumbnails capped at 64 MB cache.
- Battery: indexing and duplicate scans run only when charging or on a user action; a warning appears if battery is under 15% and a large operation is started.
- Thermal: large hashing jobs pause when the device reports moderate thermal status and resume when it clears.

---

## 17. Testing

### 17.1 Unit tests (JVM)
- Path normalisation and validation (illegal characters, length, dot names, trailing spaces and dots).
- Conflict resolver: replace, keep both name generation, skip, apply to all.
- Batch rename: tokens, numbering, padding, conflicts.
- Sort and grouping: folders first, date groups (Today, Yesterday, Earlier this week, Earlier), size thresholds.
- Search query parsing and filters.
- Archive safety: zip-slip rejection, extract size cap.
- Safe Folder crypto: chunk encryption round-trip, tampered chunk detection.
- Trash retention calculation.
- Duplicate grouping by size and hash.
- Storage donut percentage rounding (72.3 of 128 gives 56%).

### 17.2 Instrumented file-system tests (test volume)
- Copy, move, delete, restore on internal storage.
- Cross-volume move with a mounted test volume.
- SAF tree grant and tree operations.
- Permission denied and read-only locations.
- Full storage: operation pauses and resumes after space is freed.
- Large tree: 10,000 files created, listed, searched, moved, and trashed within performance targets.

### 17.3 Reliability tests
- Kill-test: 1,000 runs killing the process at random points in copy, move, compress, extract, and Safe Folder encryption. After each run: no partial file under a final name, journal consistent, no data loss, resume or rollback as expected.
- Power-loss simulation on the test device through forced stop and reboot.
- Trash: 100 random delete and restore sequences, with a checksum of every file restored byte-identical.

### 17.4 Security tests
- Safe Folder: wrong key, tampered chunk, file read by another app (must be unreadable), backup exclusion check.
- Archive: malicious archives with absolute paths, ".." entries, symlink loops.
- Provider URIs: URI tampering rejected.

### 17.5 UI and screenshot tests
- Every screen in Section 6 at 412 × 915 dp, light and dark, compared with the references (the six reference images) after excluding the status bar. Pass: 99% pixel match after exclusions.
- Compose UI tests for every control, every sheet, every dialog, every empty state.
- Accessibility scan (Accessibility Scanner rules and Compose semantic checks) with zero errors.

### 17.6 Device matrix
- Android 8.0 (API 26) through Android 15 (API 35).
- Phones: 360 × 780 dp, 412 × 915 dp, 480 × 1040 dp.
- Tablet 600 dp and wider: two-pane layout (folders left, contents right).
- Foldable: inner and cover screens.
- Font scale 1.0×, 1.3×, 2.0×.
- Devices with SD cards and without.

---

## 18. Accessibility and Localisation

### 18.1 Accessibility
- Every icon button has a content description: "Search", "More options", "Back", "Close", "Share", "Open", "Move", "Copy", "Delete", "Select file", "Selected", "Not selected".
- Rows announce name, type, size, and date, then the action: "Folder Download, 24 items, December 3, 2025. Double tap to open."
- Selection state announces the count changes: "3 selected".
- Toggles announce on or off and their label.
- Touch targets at least 48dp; round buttons are 44dp visible with 48dp touch area.
- Text scales to 200%; rows grow.
- Colour is never the only cue: selected rows have a check, selected chips have fill and bold text, storage uses number and bar.
- Reduce Motion disables slide and spring animations.
- Drag-select has a non-drag alternative: Select mode with checkboxes and Select All.

### 18.2 Localisation
- Launch languages: English, Spanish, French, German, Portuguese (Brazil), Japanese, Korean, Simplified Chinese, Hindi, Arabic (full RTL), Indonesian, Russian, Turkish, Vietnamese.
- Plurals for every count ("1 item", "2 items").
- Dates and sizes follow the device locale; sizes use decimal units (1 KB = 1,000 bytes) in the Storage screen to match what drives advertise, and binary units elsewhere with a one-line note in About.
- RTL layout mirrors chevrons and breadcrumbs.

---

## 19. Release and Play Compliance

- `versionName "1.0.0"`, `versionCode 1`.
- Signing: Play App Signing. Keystore never committed.
- R8 and resource shrinking enabled. Release build passes all tests in Section 17.
- **All Files Access declaration**: Play requires a declaration form for `MANAGE_EXTERNAL_STORAGE`. Justification: the app is a file manager whose core function is browsing, moving, copying, and deleting files across the device, which cannot be done with scoped storage alone. The app's store listing and in-app Allow Access screen explain this. The app requests the permission only when the user enables Storage Access, and continues to work without it in limited form (Section 3.2). Include a short demo video in the declaration showing the feature.
- **Photo and video permissions**: declare use for displaying and managing media files. Do not use media permissions for anything else.
- **Data Safety**: no data collected, no data shared; files are processed on device; Safe Folder is encrypted on device; update check is optional and sends no personal data.
- **Packages query**: the Apps category lists installed packages to find APK files. Use the package visibility declaration (`QUERY_ALL_PACKAGES` is not requested). If full package listing is needed, the Apps view shows only packages the system exposes and says so. Do not request `QUERY_ALL_PACKAGES` unless a Play exception is approved.
- Store listing: app name "File Manager", category Productivity, content rating questionnaire, privacy policy URL, support email.
- Screenshots come from the built app only, showing Home, Files, Search, Selection, Move, and Safe Folder.
- Staged rollout: 5%, 25%, 50%, 100% with crash, ANR, and policy-warning monitoring. Hold each stage for at least 48 hours.

---

## 20. Build Order (for a Continuous Agent)

Each milestone ends with a demo build, passing tests, and a screenshot comparison for any screen changed. The next milestone starts only when the current gate passes.

1. **Foundation.** Project, Gradle, Hilt, Room, DataStore, CI with lint, unit tests, and licence check. Gate: CI green.
2. **Theme and components.** Colours, typography, shapes, all components in Section 14. Gate: previews match Section 4 sizes.
3. **Onboarding and permissions.** Splash, pages 2 and 3, Allow Access, permission flows, limited-access mode. Gate: flow tests pass on API 26, 30, 33, 35.
4. **Storage access layer.** `PathFs`, `SafFs`, `VolumeResolver`, MediaStore reader, volume discovery. Gate: browse internal storage and a test SD card.
5. **Folder browser and roots.** Files tab, Folder browser with grid and list, sort, breadcrumbs, pagination. Gate: 10,000-item scroll test at 60 fps.
6. **Operations engine.** Planner, executor, journal, conflicts, foreground service, copy, move, delete to Trash. Gate: kill-test suite passes 1,000 runs.
7. **Trash.** Manifest, restore, retention worker, Trash screen. Gate: 100-sequence restore test passes.
8. **Selection and More Options.** Selection mode, drag-select, bottom action bar, More Options sheet, Batch rename, Details. Gate: UI tests and screenshot compare pass.
9. **File Details and Storage Details.** Preview, rows, actions, storage donut, file properties counts. Gate: screenshots match references 5.
10. **Create Folder and Move to.** Validation, destination list, conflicts. Gate: screenshots match references 6.
11. **Index and Search.** Scanner, FTS5, search screen, filters, results. Gate: 100,000-file query under 150 ms.
12. **Recent and Home.** Recent grouping, chips, Quick Access; Home with storage card, categories, collections, locations. Gate: screenshots match references 1 and 2.
13. **Archives.** Zip create and extract with password, TAR and TAR.GZ extract, safety checks. Gate: archive security tests pass.
14. **Safe Folder.** Setup, unlock, encryption, viewer, auto-lock, recovery. Gate: security tests pass.
15. **Me, Favourites, Duplicates, Large Files, Clean Up.** Gate: each feature's tests pass.
16. **Settings, About, Help.** All rows persist; reset works. Gate: screenshot compare at 99%.
17. **Accessibility and localisation.** Section 18. Gate: TalkBack walkthrough passes; launch languages render without clipping at 150% text.
18. **Hardening.** Device matrix, performance targets, thermal and battery tests, storage-full tests, memory profiling. Gate: zero open critical or high defects.
19. **Release.** Release build, Play declarations, store assets, internal track, staged rollout. Gate: Play policy review passes.

### 20.1 Working rules for the agent
- Work from this document. If a decision is missing, add it to Section 2 with the reason and default before building it.
- No placeholder screens, empty handlers, or TODO comments in merged code.
- Every change to a screen updates its screenshot baseline and passes Section 17.5.
- Every operation change passes the kill-test suite before merge.
- Keep a changelog per milestone with test evidence.
- Do not request a permission before the feature needing it is switched on by the user.
- Do not add a feature that is not in this document. Propose it in Section 2 first.

---

## 21. Acceptance Checklist

- [ ] Splash, onboarding pages 1 to 3, and Allow Access match references 4 (left and right) with the decisions in Section 2.
- [ ] Home matches reference 2 (left), with storage card, categories, collections, and storage locations working.
- [ ] Recent matches reference 1 (left), with chips, grouped lists, and Quick Access working.
- [ ] Search matches reference 1 (right), with type tiles, history, advanced filters, and results working.
- [ ] Internal Storage browser matches reference 2 (right), with sort, view toggle, and actions working.
- [ ] Selection mode matches reference 3 (left), with the bottom action bar working.
- [ ] More Options matches reference 3 (right), with every row either working or absent by rule.
- [ ] File Details matches reference 5 (left), with the bottom action bar working.
- [ ] Storage Details matches reference 5 (right), with Manage Storage and Clean Up Space working.
- [ ] Create Folder matches reference 6 (left), with validation and creation working.
- [ ] Move to matches reference 6 (right), with destination choice, conflicts, and journalled move working.
- [ ] Trash, Safe Folder, Favourites, Duplicates, Large Files, Clean Up, Me, Settings, About work end to end.
- [ ] Every destructive action confirms and goes to Trash first.
- [ ] Kill-test suite and trash restore test pass.
- [ ] Performance targets in Section 0 are measured and met.
- [ ] Security tests for Safe Folder and archives pass.
- [ ] Accessibility checks and launch languages pass.
- [ ] Play declaration for All Files Access is prepared with demo video; Data Safety matches the behaviour.

---

## 22. Honest Limits

- Android restricts access to Android/data and Android/obb. The app shows these folders as limited and does not bypass the restriction.
- All Files Access is a sensitive permission. Google Play may reject or require changes to the declaration. The app works in a limited mode without it, but the full feature set depends on approval.
- Cloud drives are reached through the system picker. The app does not sync or cache cloud content, and cloud operations depend on each provider's behaviour.
- RAR and 7z are not supported in v1.0. Network shares (SMB, FTP) are planned for v1.2.
- Safe Folder protects files on this device. If the device credential or biometrics are lost and no device backup exists, files cannot be recovered.
- Duplicate detection and indexing take time on large storage. The app shows progress and never blocks browsing.
- The reference images include a 3D-style folder render and an iOS keyboard. The app uses a vector folder and the system keyboard, at the same layout size.
- Performance targets are design targets until measured on real devices. Results vary by device, storage type, and file system.
- Clean Up cannot clear other apps' caches on Android 11 and later. It shows that limit in the app.

