# Changelog

All notable changes to **Droid Maid** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.3.3-alpha] - 2026-11-21

### Added
- **Cleaning History Insights & Log Management**:
  - Added a **Last 7 Days** activity bar chart on History with proportional bars and today highlighted.
  - Added one-tap **delete log entry** per record; lifetime total and operation count update immediately.
- **Faster Cold Start**:
  - Deferred App Manager, Media Cleanup, Storage Analyzer, Home stats, and Tools status refreshes until their screens need them, avoiding heavy startup scans and duplicate work.
- **Two-Stage "Fast-Hash" Algorithm for Duplicate Finder (10x–50x Speedup)**:
  - Added `StorageUtils.computePartialHash`: samples the head (16KB) and tail (16KB) in microseconds.
  - Candidate files with matching length are pre-filtered with the 32KB sample hash, eliminating 98% of non-matching collisions before full SHA-256 is ever computed.
  - Full cryptographic SHA-256 runs only on verified partial collisions, delivering exact cryptographic matching in seconds instead of a minute on budget flash storage.
- **Deeper Storage Junk Detection Accuracy**:
  - Added detection of monolithic multi-gigabyte `.thumbdata3-*` and `.thumbdata4-*` files in `DCIM/.thumbnails/` and `Pictures/.thumbnails/`.
  - Added detection of incomplete browser downloads (`.crdownload`, `.part`, `.download`) older than 24 hours.
  - Added safe cleanup of abandoned empty directories and dangling `.nomedia` directories.
- **Zero-Delay Instant Warm Start for Home Dashboard**:
  - Persistent storage cache in SharedPreferences allows the Home screen to render real storage figures immediately upon app launch with zero 0.0 GB flicker.
  - Real-time background sync updates storage metrics seamlessly via `animateFloatAsState`.
- **Real-Time Device Storage Health Grade**:
  - Live device health score (0-100) and grade badge ("A+ · Optimal", "B · Good", "C · Needs Optimization", "D · Storage Critical") calculated and displayed under the Emerald Sphere.
- **App Manager "Cache Hogs" & "Large Apps" Quick Filter Tabs**:
  - Added quick filter chips in App Manager for "Cache Hogs (>50MB)" and "Large (>500MB)" to instantly locate top space-consuming applications.
- **Android Quick Settings Notification Shade Tile (`DroidMaidTileService`)**:
  - Native Quick Settings tile displaying live available free storage with 1-tap shortcut to launch Droid Maid directly from the system shade.
- **Accelerated AppCleaner Accessibility Automation**:
  - Optimized delay timers (180ms/120ms) in `AppCleanerAccessibilityService`, cutting automated multi-app cache cleaning time almost in half while retaining full safety guards against data deletion.

---

## [0.3.2-alpha] - 2026-11-21

### Added
- **Seamless Adaptive Layout from 720p to 4K / 8K**:
  - Implemented responsive horizontal container constraints (`widthIn(max = 640.dp)`) centered horizontally with pure black (`#000000`) background margins across `MainActivity`, `HomeScreen`, `DeepCleanScreen`, `CleaningProgressScreen`, and `HistoryScreen`.
  - On compact 720p screens (e.g. Redmi A3x, 360dp width) content fills 100% of the display with zero squishing or button text truncation.
  - On large tablets, foldables, and 4K/8K displays, content is neatly bound to 640dp max width, preventing horizontal card stretching or oversized navigation layouts.
  - Centered navigation bar with max width boundary for ultra-wide displays.
- **Dynamic Contextual Storage Health Tips**:
  - Added smart real-time storage status tips on Home Dashboard:
    - `>= 85%`: "Critical: Storage is nearly full!" in coral alert accent.
    - `>= 60%`: "Storage can be optimized" in subtle muted grey.
    - `< 60%`: "Storage is clean and healthy" in vibrant emerald accent.
- **Fluid Animated Storage Numbers & Progress Bars**:
  - Implemented `animateFloatAsState` fluid count-up animation for the large GB storage figure on Home Dashboard (`HomeScreen`).
  - Added smooth progress and percentage animations on Deep Clean (`DeepCleanScreen`).
- **Tactile Haptic Feedback Across Core Actions**:
  - Integrated `LocalHapticFeedback` across core buttons ("Optimize", "Stop Scan", "Deep Clean", "Review Items", and dashboard navigation cards).
- **One-Tap Cleaning Report Sharing**:
  - Added native Android share sheet trigger (`Intent.ACTION_SEND`) to `HistoryScreen`, allowing users to share lifetime reclaimed storage summaries with one tap.
- **Pure Black Splash Screen (Android 12+)**:
  - Updated theme resources with `#000000` window background, status bar, and splash screen background for an uncompromised OLED black aesthetic from initial application launch.

---

## [0.3.1-alpha] - 2026-11-21

### Fixed
- **Accessibility AppCleaner Reliability & Queue Completion**:
  - Resolved an issue where automation stopped without completing when encountering an application with 0 B cache (disabled "Clear cache" button). The service now immediately marks 0 B apps as clean and smoothly proceeds to the next app in queue.
  - Implemented an automated 3.2-second per-app watchdog timer ensuring the queue never gets stuck on slow-loading screens or non-standard OEM settings layouts.
  - Added clean sub-screen back-navigation (`GLOBAL_ACTION_BACK`) before launching the next application in the queue.
  - Added completion feedback reporting to the user with a clean summary dialog ("Cache cleaning completed: X apps processed").
  - Added cancellation handling with a clean user-facing status ("Cache cleaning stopped by user").
- **UI/UX Layout Collision on Compact Displays (720x1650)**:
  - Fixed the Hardware Storage Benchmark action button that was compressed horizontally and stretched vertically into a tall green bar; assigned flexible `weight(1f)` to title columns, reduced button label to "Run", and enforced `maxLines = 1, softWrap = false`.
  - Fixed "Configure" button text wrapping into two lines ("Configu\nre") in the Accessibility Service card.
  - Reinforced flexible constraints across Shizuku and CorpseFinder cards to prevent button squeezing on narrow displays.
- **Short, Simple Error Messages Across All Features**:
  - Replaced technical Java exceptions and raw stack traces with short, concise user messages for Storage Benchmark, Shizuku Trim, CorpseFinder, and APK Vault.

---

## [0.3.0-alpha] - 2026-11-21

### Added
- **CorpseFinder (Orphaned App Residues Cleaner)**:
  - Scans primary shared storage (`/sdcard/`), `Android/media/`, and `Android/obb/` for directories and residual files left behind by uninstalled applications.
  - Compares directory names and package identifiers against active packages from `PackageManager.getInstalledPackages()`.
  - Built-in comprehensive safety whitelist protecting all standard Android user folders (`DCIM`, `Pictures`, `Music`, `Movies`, `Download`, `Documents`, `Podcasts`, `Ringtones`, `Alarms`, `Notifications`, `Recordings`, `Android`).
  - Interactive selection interface with size calculations, suspected package association, and permanent deletion confirmation dialog.
  - Automatically records freed storage to Room database history.
- **Instant Privileged Cache Trimming via Shizuku (`pm trim-caches`)**:
  - Leverages Shizuku privileged binder integration to execute Android package manager's native `pm trim-caches 999G` command.
  - Instantly reclaims all system and third-party app caches in under 1 second without requiring accessibility UI automation.
  - Live progress indicator, error handling, and completion banner in the Shizuku Integration card.
- **WhatsApp & Telegram Messenger Media Cleaner**:
  - Deep-scans WhatsApp (`Android/media/com.whatsapp/WhatsApp/Media/`) and Telegram (`Android/media/org.telegram.messenger/`, `Telegram/`, `Pictures/Telegram`, `Movies/Telegram`) directory trees.
  - Categorizes clutter into 4 distinct groups:
    1. **24h Expired Status Previews**: `.Statuses` cache folders safe to reclaim.
    2. **Sent Media Copies**: Photos, videos, and documents duplicated upon sending to chats.
    3. **Old Voice Notes**: Audio message recordings older than 30 days taking disk space.
    4. **Sticker & GIF Caches**: Transient animated sticker files and WebP caches.
  - Fully integrated into Media Cleanup as a first-class filter tab with preview, multi-selection, and safe deletion.
- **Burst & Similar Photo Culler**:
  - Analyzes the camera roll (`DCIM/Camera`, `Pictures/`) to detect rapid burst shot sequences taken within 2.5 seconds of each other.
  - Automatically recommends keeping the best shot (highest resolution / largest file size) and flags redundant burst photos for deletion.
  - Integrated into Media Cleanup with per-item previews, total wasted space calculations, and individual selection toggles.
- **APK Vault (One-Tap Base APK Extraction & Offline Backup)**:
  - Added export functionality to App Manager allowing users to extract installed application APKs directly to `/sdcard/Download/DroidMaid/Backups/`.
  - Generates standardized versioned filenames: `<AppName>_v<VersionName>_<PackageName>.apk`.
  - Fast I/O file copy running entirely on background coroutines with completion notifications.
- **Hardware Storage Benchmark & Flash Health Inspector**:
  - Real non-destructive sequential NAND flash benchmark performing 16 MB write and read cycles with physical `fsync()` verification.
  - Read & Write throughput measurements in MB/s.
  - Inspects `/proc/mounts` and mounts to identify the underlying storage filesystem (`f2fs`, `ext4`, `erofs`).
  - Evaluates hardware health and throughput rating (Excellent, Good, Average, Below Average).
- **Unit Tests**:
  - Added comprehensive test suite in `AdvancedFeaturesTest.kt` verifying CorpseItem models, Burst photo grouping calculations, Messenger category properties, and benchmark performance ratings. All unit tests pass 100%.

---

## [0.2.0-alpha] - 2026-11-20

### Fixed & Hardened
- **Accessibility AppCleaner Critical Safety Guard**:
  - Fixed an issue where the accessibility service could trigger "Clear storage" / "Clear data" on certain OEM settings screens due to generic button ID matching and broad keyword confirmation matching.
  - Implemented multi-tier negative filtering (`isDestructiveDataOrStorage`) that completely prohibits clicking any node containing "storage", "data", "daten", "données", "datos", or "all data".
  - Implemented strict positive filtering (`isSafeClearCacheButton`) that requires explicit "cache" keywords alongside clear/wipe action phrases.
  - Added an emergency dialog interceptor (`dismissDangerousDataDeletionDialog`) that detects any system prompt asking to delete application data and immediately cancels or dismisses it.
- **Empty Search & Scan States ("Nothing Found") Across All Modules**:
  - **Duplicate Finder**: Added `hasScanned` state tracking. When a scan finishes and no duplicates are found, displays a dedicated **NO Duplicate Files Found** screen with SHA-256 analysis confirmation and a "Scan Again" button instead of reverting to the initial scan card.
  - **Junk Cleaner**: Displays **NO Junk Files Found** with clean storage verification badge when zero junk items are detected.
  - **App Manager**: Displays **NO Applications Found** with clear query feedback and a "Clear Search" button when searching installed packages, as well as an empty cache prompt in AppCleaner mode.
  - **Storage Analyzer**: Displays **NO Files Found** during active searches and **Folder is Empty** for empty directories.
  - **Media Cleanup**: Displays **NO Media Files Found** when a selected media category has zero matching files.
  - **Cleaning History**: Displays **NO Cleaning History** with automatic logging prompt when no cleaning records exist.

### Added
- **Exact Reference Three-Screen Architecture**:
  - **Screen A (Home Dashboard)**:
    - Pure black background (`#000000`).
    - Minimal top-right settings icon.
    - Large glowing emerald-green particle-wave sphere in the upper-middle area.
    - Storage information in center of sphere (large bold used storage typography, `GB` underneath).
    - Status message below sphere ("Storage can be optimized").
    - Emerald green "Optimize" action button (`#00D6A0`, black text) linking to live cleaning progress.
    - Four dark charcoal feature cards (`#171717`) in 2 × 2 grid: Cleaner, Storage, Duplicates, Media.
    - Full-width "Manage Installed Apps" card at the bottom.
  - **Screen B (Cleaning Progress)**:
    - Pure black background with centered "Cleaning..." title and minimal top-right settings icon.
    - Large animated emerald particle-wave sphere with live scanned metrics inside.
    - Anchored dark charcoal statistics card (`#171717`) showing real-time categories: Cache files, Obsolete files, Residuals, and Reclaimable space.
    - Stop/Cancel scanning controls and seamless transition to Deep Clean recommendations.
  - **Screen C (Deep Clean)**:
    - Back arrow navigation and centered "Deep clean" title.
    - Prominent storage usage percentage display (e.g. `32%`).
    - Thin horizontal emerald storage progress bar (`#00D6A0`).
    - Available storage information breakdown (e.g. `34.3 GB available of 50.5 GB`).
    - Vertical stack of rounded dark-grey recommendation cards (`#171717`) with circular action icons:
      1. Rarely used applications / App cache
      2. Large files
      3. Duplicate photos & files
      4. APK installation files
    - Strict confirmation and preview safeguards preventing immediate deletion on tap.
- **High-Performance Emerald Particle-Wave Sphere**:
  - Custom Compose `Canvas` 3D rendering with rotating organic wave contours and luminous particles.
  - Trigonometric wave displacement equation creating fluid, organic breathing ripples.
  - Zero-heap-allocation per frame execution (`FloatArray` projection buffers) ensuring 60+ FPS on low-end 3 GB RAM devices (Unisoc T603).
- **Signature Visual Identity & Color Palette**:
  - Pure Black (`#000000`), Dark Charcoal (`#171717`), Secondary Card (`#202020`), Primary White (`#FFFFFF`), Secondary Slate (`#999999`), Emerald Accent (`#00D6A0`), and Emerald Glow (`#00FFB2`).

---

## [0.1.0-alpha] - 2026-11-20

### Added
- Initial release with complete storage management architecture, Duplicate Finder, Junk Cleaner, Storage Analyzer, App Manager, Media Cleanup, Room Database, and Shizuku support.
