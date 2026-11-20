# Droid Maid — Architecture Overview

Droid Maid follows modern Android Architecture patterns, enforcing clean separation of concerns, reactive data streams, and bounded concurrency.

```
                      +-----------------------------+
                      |       Jetpack Compose       |
                      |       (Material 3 UI)       |
                      +--------------+--------------+
                                     |
                                     v
                      +-----------------------------+
                      |          ViewModels         |
                      |  (Kotlin StateFlow & Coroutines)
                      +--------------+--------------+
                                     |
               +---------------------+---------------------+
               |                     |                     |
               v                     v                     v
+-----------------------------+ +--------------------+ +--------------------+
|     Local Database (Room)   | | Filesystem Scanner | | Android System APIs|
|  - CleaningRecordDao        | | - Cache traversal  | | - StatFs           |
|  - ExclusionDao             | | - Chunked SHA-256  | | - MediaStore       |
|  - CustomRuleDao            | | - Bounded size calc| | - PackageManager   |
+-----------------------------+ +--------------------+ | - StorageStatsMgr  |
                                                       | - Shizuku Binder   |
                                                       +--------------------+
```

## 1. Presentation Layer
- **Jetpack Compose**: Declarative UI built with Material 3 components.
- **Single Activity Scaffold**: `MainActivity` orchestrates top-level navigation using `NavHost` with smooth fade transitions.
- **Edge-to-Edge Design**: Full immersive status and navigation bar adaptation.

## 2. Business & State Layer
- **MVVM Architecture**: Each module (`home`, `junk`, `analyzer`, `duplicate`, `apps`, `media`, `tools`, `history`, `settings`) is backed by a dedicated AndroidViewModel.
- **StateFlow & Coroutines**: State is represented as immutable data classes published via `StateFlow` and consumed in Compose with `collectAsState()`.

## 3. Storage & Processing Engine
- **Streaming Filesystem Scanner**: Operates asynchronously using Kotlin `Flow` on `Dispatchers.IO`. Yields real-time progress callbacks without blocking UI threads.
- **Staged Duplicate Finder**:
  - Size pre-clustering filters out unique files without reading contents.
  - Streaming SHA-256 hash calculation using 32 KB byte buffers prevents large RAM allocations.
  - Smart original recommendation evaluates timestamps and directory hierarchy.
- **Bounded Folder Traversal**: Folder size calculations use iterative queue/stack traversal with coroutine cancellation checks.

## 4. Low-Memory Optimization Strategy
The primary target device (Xiaomi Redmi A3x, Unisoc T603) has 3 GB of RAM. The app implements:
- Zero bitmap caching of raw camera photos; uses bounded sample decoding for image previews.
- Bounded concurrency: background jobs are pinned to a limited thread pool.
- Stream-based hash computation.
- Automatic memory reclamation on Activity pauses.

## 5. Security & Isolation
- **No Internet Permission**: Complete offline isolation.
- **Verified Deletions**: Files are checked with `file.exists()` before confirming deletion metrics.
- **Shizuku Isolation**: All Shizuku binder calls are wrapped in defensive try/catch handlers to eliminate crashes when Shizuku is not running.
