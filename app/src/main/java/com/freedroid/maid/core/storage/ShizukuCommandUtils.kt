package com.freedroid.maid.core.storage

data class DexoptStatus(
    val filter: String,
    val reason: String?
)

internal fun isSafePackageIdentifier(value: String): Boolean =
    value.length <= 255 && value.split('.').all { segment ->
        segment.isNotEmpty() && segment.all {
            it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '_'
        }
    }

internal fun parseDexoptStatus(dump: String, packageName: String): DexoptStatus? {
    if (!isSafePackageIdentifier(packageName)) return null
    val stateStart = dump.indexOf("Dexopt state:")
    if (stateStart < 0) return null

    val state = dump.substring(stateStart)
    val packageHeaders = Regex("(?m)^ {2}\\[([^]\\r\\n]+)]\\s*$").findAll(state).toList()
    val packageIndex = packageHeaders.indexOfFirst { it.groupValues[1] == packageName }
    if (packageIndex < 0) return null

    val blockStart = packageHeaders[packageIndex].range.last + 1
    val blockEnd = packageHeaders.getOrNull(packageIndex + 1)?.range?.first
        ?: state.indexOf("Compiler stats:").takeIf { it >= 0 }
        ?: state.length
    val packageBlock = state.substring(blockStart, blockEnd)
    val matches = Regex("\\[status=([^]\\r\\n]+)](?:\\s+\\[reason=([^]\\r\\n]+)])?")
        .findAll(packageBlock)
        .toList()
    if (matches.isEmpty()) return null

    return DexoptStatus(
        filter = matches.map { it.groupValues[1] }.distinct().joinToString(" / "),
        reason = matches.map { it.groupValues[2] }.filter { it.isNotBlank() }.distinct()
            .joinToString(" / ").takeIf { it.isNotBlank() }
    )
}
