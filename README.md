<img src=".github/readme-cover.svg" width="100%" alt="Droid Maid — See what takes up space." />

[Visual tour](#tour)　·　[What you can do](#guide-1)　·　[Install](#guide-2)　·　[Signing](#guide-3)

# Droid Maid

Use Storage Analyzer to find the biggest categories. Review duplicates or old downloads before choosing what to remove. Standard cleaning works without root or Shizuku.

> **Review before removing**  
> Use Duplicate Finder to compare copies. Keep the file in the location you actually use.

<sub>I built this project with substantial help from AI tools, from early design through code and revisions.</sub>

---

<a name="tour"></a>

## Review storage before cleanup

<a href=".github/walkthrough.jpg"><img src=".github/walkthrough.jpg" width="100%" alt="A storage breakdown beside a review screen with selected cleanup categories." /></a>

<sub>UI illustrations based on the Android source. File sizes are examples.</sub>

1. Open **Storage Analyzer** and locate the categories using the most space.
2. Use **Scan junk** to identify cleanup candidates.
3. Review the selection before cleaning. Check **Cleaning History** afterwards.

## ✨ Highlights

- **Real Filesystem Operations**: No simulated animations or mock cleaners. Every byte freed is verified directly against Android filesystem APIs.
- **Privacy By Design**: 100% offline. Scans, hashes, and files remain strictly on your device.
- **Low-Memory Optimization**: Tailored to run smoothly on 3 GB RAM devices (such as the Unisoc T603 Redmi A3x) using bounded-memory coroutines and chunked streaming SHA-256 computation.
- **Shizuku Support (Optional)**: Seamlessly integrates with Shizuku for elevated system capabilities when available, but never requires root or Shizuku for standard cleaning.
- **Safety Guarantee**: Transparent deletion confirmation dialogs displaying exact item counts and byte values. Personal user directories and unique files are protected from accidental deletion.
- **Fast Cold Start**: Heavy screens (Apps, Media Cleanup, Storage Analyzer) load on demand instead of blocking launch.

---

<a name="guide-1"></a>

## 🧰 What you can do

### 1. Home Dashboard
- Live internal and external storage usage metrics via `StatFs` and `StorageStatsManager`.
- Real-time breakdown of storage by categories (Images, Videos, Audio, Documents, Apps, Other).
- Lifetime space reclaimed metrics tracked via persistent SQLite/Room logs.
- Quick navigation to every system module.

### 2. Junk Cleaner
- Scans system and application caches, obsolete APKs, empty folders, orphaned temp files, and logs.
- Categorized collapsible views with individual and batch selection toggles.
- Custom exclusion rules and user-defined matching patterns.

### 3. Storage Analyzer
- Interactive folder hierarchy traversal with breadcrumb navigation.
- Real-time folder size aggregation using efficient, bounded traversal.
- Top 10 largest files ranking across scanned folders.
- Exportable storage analysis reports saved directly to device storage.

### 4. Duplicate Finder
- Staged exact matching algorithm:
  1. Size-based pre-filtering to eliminate unique files without disk reads.
  2. 32 KB chunked streaming SHA-256 hash generation for candidate files.
  3. Exact hash clustering into duplicate sets.
  4. Automatic "Recommended Original" tagging based on folder priority and file age.
  5. Guaranteed preservation of at least one copy in every duplicate group.

### 5. App Manager
- Inventory of all installed user and system applications using modern package visibility declarations.
- Package size breakdown (Code, Data, Cache) via `StorageStatsManager`.
- Direct app launching, system app details navigation, and uninstallation triggers.

### 6. Media Cleanup
- Identification of large images (>5 MB), large videos (>50 MB), screenshots, and old downloads (>30 days).
- Built-in safe image compressor: adjust compression quality (50%–95%) with before/after size savings and automatic backup of original photos.

### 7. Cleaning History
- Lifetime reclaimed storage total with a **Last 7 Days** activity bar chart (today highlighted).
- Per-record cleaning log with one-tap delete.
- Export and native share of the cleaning history report.

### 8. Advanced Tools & Settings
- Shizuku service status, permission authorization, and binder status checking.
- Per-app dexopt status and explicitly confirmed `speed` compilation; no force flag or automatic bulk compilation.
- Dangerous runtime-permission grant/revoke through Shizuku with confirmation per change; special permissions remain in Android Settings.
- System permissions audit (All Files Access, Usage Stats, Notifications).
- Custom exclusions manager and custom scanning rules editor.
- Automated weekly scan scheduling via `WorkManager`.

---

<a name="guide-3"></a>

## 🔐 Release signing

Release signing credentials are read from `DROID_MAID_STORE_PASSWORD` and `DROID_MAID_KEY_PASSWORD`; `DROID_MAID_KEYSTORE` and `DROID_MAID_KEY_ALIAS` can override the default local keystore path and alias. Without the password variables, release artifacts are unsigned. Keep the keystore and credentials out of source control. A signing key whose password has been exposed must not be treated as private; plan any rotation around Android's app-signing/update requirements.

<a name="guide-2"></a>

## 📲 Installation & Artifacts

Build a debug APK locally with `./gradlew assembleDebug`. Release artifacts in `release/` are optional build outputs; follow the signing instructions above before creating a signed release.

---

## 🛠️ Tech Stack

- **Kotlin**: 2.0.20
- **Jetpack Compose**: BOM 2024.09.03 with Material 3 design system
- **Android Gradle Plugin**: 8.5.2
- **Coroutines & Flow**: 1.8.1
- **Room Database**: 2.6.1 with KSP
- **WorkManager**: 2.9.1
- **Shizuku API**: 13.1.5
- **Compile SDK**: 36 (Android 16)
- **Min SDK**: 26 (Android 8.0)

---

## 🆓 Free alternative to paid tools

Droid Maid is free and open source under GPLv3. It replaces paid Android cleaner subscriptions with on-device tools:

| Paid tool | What people pay for | Free alternative in Droid Maid |
| :--- | :--- | :--- |
| **SD Maid 2 / SE Pro** | Paid Pro features for Android cleaning and storage analysis | Free junk cleaner, duplicate finder, storage analyzer, app manager and media cleanup |
| **CCleaner Pro** | Subscription for automated cleaning and support | Free offline scanning and verified cleaning with no ads |
| **Avast Cleanup Premium** | Subscription for junk cleaning and app management | Free cache, APK, log and leftover cleanup plus app size breakdown |
| **Norton Utilities Ultimate** | Subscription for Android cleanup and performance tools | Free duplicate finder, large-media cleanup, image compression and cleaning history |

## 📄 License

Droid Maid is licensed under the [GNU General Public License v3.0](LICENSE).
Developed by **FreeDroid Studio**.
