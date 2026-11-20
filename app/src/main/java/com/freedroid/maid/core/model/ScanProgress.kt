package com.freedroid.maid.core.model

enum class ScanPhase(val title: String) {
    IDLE("Idle"),
    PREPARING("Preparing scan..."),
    CACHE("Scanning system & app caches..."),
    EMPTY_DIRS("Scanning empty directories..."),
    LOGS_TEMPS("Scanning temporary files & logs..."),
    THUMBNAILS("Scanning thumbnail caches..."),
    OBSOLETE_APKS("Scanning leftover APKs..."),
    DUPLICATES("Analyzing potential duplicates..."),
    CUSTOM_RULES("Scanning custom user rules..."),
    COMPLETED("Scan completed")
}

data class ScanProgress(
    val phase: ScanPhase = ScanPhase.IDLE,
    val currentPath: String = "",
    val filesScannedCount: Long = 0L,
    val itemsFoundCount: Int = 0,
    val bytesFound: Long = 0L,
    val isScanning: Boolean = false
)
