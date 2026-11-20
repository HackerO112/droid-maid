# Changelog

All notable changes to **Droid Maid** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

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
