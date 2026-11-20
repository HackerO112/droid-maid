# Droid Maid — Complete Features Specification

This document details the features implemented in **Droid Maid v0.1.0-alpha**.

---

## 1. Home Dashboard
- **Storage Overview Gauge**: Visual circular/linear progress bar displaying total, used, and available bytes derived directly from `StatFs`.
- **Storage Breakdown**: Content category breakdown for Images, Videos, Audio, Documents, Apps, and System/Other.
- **Lifetime Statistics**: Summary of total bytes freed and cleaning count tracked in Room database.
- **Permission Alert Banners**: Contextual cards prompting the user to grant `MANAGE_EXTERNAL_STORAGE` or `PACKAGE_USAGE_STATS` with direct deep-links to system settings.
- **Module Launchers**: Direct access to Cleaner, Analyzer, Duplicates, Apps, Media, Tools, and History.

---

## 2. Junk Cleaner
- **Actual Filesystem Scanning**: Scans internal app cache, external cache dirs, empty directories in user storage, temporary `.tmp`/`.bak`/`.temp` files, `.log` files, `.thumbnails`, `LOST.DIR`, and obsolete `.apk` files.
- **Real-Time Progress**: Live UI updates displaying current directory/file path, total files examined, items found, and accumulated junk bytes.
- **Categorized Management**: Collapsible category groups with aggregate counters and byte totals.
- **Selection Controls**: Select All, Deselect All, category-level selection, and individual item selection.
- **Item Detail Dialog**: Inspect file name, category, exact byte size, modification timestamp, and full path.
- **Safe Deletion Execution**: Confirmation dialog displaying exact count and size before deletion. Verified deletion via Android filesystem APIs.

---

## 3. Storage Analyzer
- **Folder Hierarchy Explorer**: Interactive folder traversal with clickable breadcrumb bar (`Internal Storage > Folder > Subfolder`).
- **Category Distribution Bar**: Multi-color horizontal ratio bar visualizing space consumed by different media types in the current directory.
- **Directory Sorting & Filtering**:
  - Sort by Size (Descending / Ascending)
  - Sort by Name (A to Z)
  - Sort by Date Modified (Newest First)
  - Live search filter by filename.
- **Top 10 Largest Files**: Dedicated tab revealing the largest individual files inside the scanned location.
- **Exportable Scan Report**: Saves a detailed plain-text analysis report with timestamps and paths to external app storage.

---

## 4. Duplicate Finder
- **Exact Matching Engine**:
  1. Filters by exact file length; skips zero-byte and singleton files.
  2. Calculates SHA-256 digests in 32 KB streaming chunks.
  3. Groups files with identical cryptographic hashes.
- **Smart Recommendations**: Identifies original copies by prioritizing files in camera directories (`DCIM`) and older modification times.
- **Protection Logic**: Automatically prevents the deletion of all copies in any group so user data is never lost.
- **Explicit Confirmation**: Pre-deletion warning showing total files and reclaimed space.

---

## 5. App Manager
- **Complete Application Inventory**: Uses `<queries>` and `QUERY_ALL_PACKAGES` to list installed apps without artificial package restrictions.
- **Classification**: Categorizes applications into User Apps and System Apps.
- **Storage Statistics**: Uses `StorageStatsManager` to display APK size, user data size, and cache size when `PACKAGE_USAGE_STATS` is enabled.
- **App Actions**:
  - Open application (`getLaunchIntentForPackage`)
  - Open system application settings (`ACTION_APPLICATION_DETAILS_SETTINGS`)
  - Trigger uninstallation flow (`ACTION_DELETE`).

---

## 6. Media Cleanup
- **Targeted Discovery**:
  - Large Images (>5 MB)
  - Large Videos (>50 MB)
  - Screenshots (detected by name or path pattern)
  - Old Downloads (>30 days old in Downloads directory).
- **Safe Image Compressor**:
  - Adjustable quality slider (40%–95%).
  - Safe destination: saves compressed images to `Pictures/DroidMaid_Compressed/`.
  - Option to preserve or replace original files upon confirmation.

---

## 7. Advanced Tools
- **Shizuku Integration**: Real-time binder status, API version reporting, and authorization flow.
- **Permissions Audit**: Status indicators for All Files Access, Usage Stats, and Shizuku.
- **Custom Folder Exclusions**: Add paths or regex patterns that are permanently excluded from scanning.
- **Custom Scanning Rules**: Define custom directories, file extensions, and minimum age thresholds.
- **Background Scheduled Scans**: WorkManager periodic worker running weekly maintenance checks with system notifications.

---

## 8. Cleaning History
- **Persistent Room Database**: Records every cleaning session with timestamp, operation name, file count, bytes freed, and error details.
- **History Export**: Generates and saves comprehensive history reports.
- **Clear History**: Clean logs with double-confirmation dialog.
