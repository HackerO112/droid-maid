# Changelog

All notable changes to **Droid Maid** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.2.0-alpha] - 2026-11-20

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
- **SD Maid 2 / SE-Style Accessibility AppCleaner Engine**:
  - Automated cache wiper (`AppCleanerAccessibilityService`) simulating user navigation through Android system Settings to clear app caches automatically.
  - `StorageStatsManager` integration checking `PACKAGE_USAGE_STATS` with direct intent to settings.

### Changed
- **Adaptive Layout**:
  - Streamlined bottom navigation bar to 5 items with `maxLines = 1` and `softWrap = false`, eliminating label-wrapping bugs on 720 × 1650 screens.
  - Updated all secondary screens (Storage Analyzer, Duplicate Finder, App Manager, Media Cleanup, Advanced Tools, History, Settings) to adopt the unified `#000000` / `#171717` / `#00D6A0` color scheme.

---

## [0.1.0-alpha] - 2026-11-20

### Added
- **Home Dashboard**: Live storage metrics (`StatFs`, free, used, total space), category breakdown, and lifetime reclaimed space.
- **Junk Cleaner**: Real filesystem scanner for caches, logs, obsolete APKs, thumbnail caches, and empty directories.
- **Storage Analyzer**: Recursive directory exploration with breadcrumbs, bounded-depth folder sizing, top 10 largest files, and exportable reports.
- **Duplicate Finder**: Staged exact matching algorithm (size grouping -> 32KB streaming SHA-256 calculation -> exact clustering).
- **App Manager**: Inventory of installed apps with `StorageStatsManager` code/data/cache sizes, APK export, and uninstaller.
- **Media Cleanup**: Large photo/video detection, screenshots filter, old downloads, and built-in safe image compressor.
- **Advanced Tools**: Shizuku IPC binder pinging, custom exclusion rules, and custom scan rules in Room DB.
- **Cleaning History**: Persistent SQLite/Room logging of every cleaning operation with timestamp, files count, bytes reclaimed, and status.
