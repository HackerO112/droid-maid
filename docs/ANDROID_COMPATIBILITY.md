# Android Compatibility & Device Target Guide

## Target Specifications

| Parameter | Value |
| --- | --- |
| Target OS | Android 16 (API 36) |
| Minimum Supported OS | Android 8.0 (API 26) |
| Compile SDK | 36 |
| Target Device | Xiaomi Redmi A3x |
| SoC / CPU | Unisoc T603 (8-core ARM Cortex-A55) |
| RAM | 3 GB LPDDR4X |
| Storage | 64 GB eMMC 5.1 |
| Display | 720 × 1650 (20:9 aspect ratio, 268 ppi) |

---

## Operating System Compatibility Matrix

### Android 16 (API 36) & Android 15 (API 35)
- **Permissions**: Requires user grant for `MANAGE_EXTERNAL_STORAGE` (All Files Access) via system settings to perform full directory traversal.
- **Media Access**: Supported through granular `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, and `READ_MEDIA_AUDIO` permissions.
- **Notifications**: Requires `POST_NOTIFICATIONS` runtime permission for scan alerts.
- **Edge-to-Edge**: Full edge-to-edge support with dynamic insets handling.

### Android 11 to 14 (API 30–34)
- **Scoped Storage**: Supported using `MANAGE_EXTERNAL_STORAGE` for deep cleaning and Storage Access Framework (SAF) tree intents.
- **StorageStats**: Accurate app cache and data size calculations via `StorageStatsManager` when `PACKAGE_USAGE_STATS` is granted.

### Android 8.0 to 10 (API 26–29)
- **Legacy Storage**: Supported using `READ_EXTERNAL_STORAGE` and `WRITE_EXTERNAL_STORAGE` with `android:requestLegacyExternalStorage="true"`.
- **Package Visibility**: Unrestricted access to package inventory.

---

## Low-Memory Optimizations for 3 GB Devices

Devices with 3 GB of RAM, like the Xiaomi Redmi A3x, can experience memory pressure if applications allocate large object graphs or uncompressed bitmaps. Droid Maid implements:

1. **Chunked Streaming SHA-256**:
   - Files are hashed in 32 KB byte chunks using `FileInputStream`.
   - Never loads entire file contents into RAM.
2. **Bounded Depth & Iterative Stacks**:
   - Folder size calculations use iterative `ArrayDeque` with stack depth bounds to prevent `StackOverflowError` on deep directories.
3. **Lazy UI Rendering**:
   - Compose `LazyColumn` and `LazyRow` recycle view items efficiently.
   - Bitmaps are decoded using sample sizing (`inSampleSize`) to fit small icon dimensions.
4. **Cooperative Coroutine Cancellation**:
   - Every loop checks `isActive` or `ensureActive()` so cancelling a scan immediately halts file operations and releases memory.
