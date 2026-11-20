# Changelog

All notable changes to **Droid Maid** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.1.0-alpha] - 2026-11-20

### Added
- **Home Dashboard**:
  - Live storage metrics (`StatFs`, free, used, total space).
  - Storage breakdown by content type (Images, Videos, Audio, Documents, Apps, Other).
  - Lifetime reclaimed space metrics powered by Room database.
  - Quick action launcher cards to all modules.
- **Junk Cleaner**:
  - Real filesystem scanner traversing accessible application caches, log files, leftover APKs, thumbnail caches, and empty directories.
  - Multi-selection and category-level selection toggles.
  - Safe deletion runner verifying successful deletion before incrementing counters.
  - Item detail preview inspection.
- **Storage Analyzer**:
  - Recursive directory exploration with live breadcrumb bar navigation.
  - Bounded-depth folder size calculation.
  - Top 10 largest files list.
  - Storage report generation and plain-text export.
- **Duplicate Finder**:
  - Staged exact matching algorithm (size grouping -> 32KB streaming SHA-256 calculation -> exact clustering).
  - Smart original recommendation preserving primary photos or older files.
  - Batch duplicate selection with safety check preventing accidental deletion of the original.
- **App Manager**:
  - Complete installed applications inventory (User vs System classification).
  - Code, data, and cache metrics using `StorageStatsManager` where `PACKAGE_USAGE_STATS` is granted.
  - Launch app, open settings, and trigger uninstallation.
- **Media Cleanup**:
  - Discovery of large photos (>5 MB), large videos (>50 MB), screenshots, and old downloads (>30 days).
  - Built-in safe image compressor with configurable JPEG quality and original photo preservation.
- **Advanced Tools**:
  - Shizuku service status, permission checking, and IPC binder pinging.
  - System permission status matrix (All Files Access, Usage Stats, Shizuku).
  - Custom exclusion rules management (stored in Room).
  - Custom junk scanning rules editor (folder path, extension, age).
  - Periodic background scan reminders via `WorkManager`.
- **Cleaning History**:
  - Persistent SQLite/Room logging of every cleaning operation with timestamp, files count, bytes reclaimed, and status.
  - History export to file and clear logs options.
- **Architecture & Build**:
  - Target SDK 36 (Android 16), Min SDK 26 (Android 8.0).
  - Low-memory optimizations for 3 GB RAM devices (Unisoc T603).
  - Comprehensive unit test suite covering storage calculations, duplicate logic, and exclusion filters.
  - Production signed release APK and debug APK generation.
