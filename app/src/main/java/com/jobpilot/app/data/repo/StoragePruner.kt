package com.jobpilot.app.data.repo

import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Pure JVM-testable helper for removing stale, unreferenced PDF artifacts.
 */
object StoragePruner {

    /**
     * Deletes `.pdf` files directly inside [directories] that are strictly older than [maxAgeDays]
     * relative to [nowMs] and whose canonical/absolute path is not in [referencedPaths].
     *
     * Never throws on missing directories, unreadable entries, or invalid reference paths.
     */
    fun pruneOrphanedPdfs(
        directories: List<File>,
        referencedPaths: Set<String>,
        nowMs: Long,
        maxAgeDays: Long = 30L
    ): Int {
        val maxAgeMs = TimeUnit.DAYS.toMillis(maxAgeDays.coerceAtLeast(0L))
        val cutoffMs = nowMs - maxAgeMs

        val normalizedRefs = buildSet {
            referencedPaths.forEach { raw ->
                val trimmed = raw.trim()
                if (trimmed.isNotEmpty()) {
                    val refFile = File(trimmed)
                    add(refFile.absolutePath)
                    runCatching { refFile.canonicalPath }.getOrNull()?.let { add(it) }
                }
            }
        }

        var deletedCount = 0
        for (dir in directories) {
            val entries = runCatching {
                if (!dir.exists() || !dir.isDirectory) return@runCatching null
                dir.listFiles()
            }.getOrNull() ?: continue

            for (file in entries) {
                if (!runCatching { file.isFile }.getOrDefault(false)) continue
                if (!file.name.endsWith(".pdf", ignoreCase = true)) continue

                val lastModified = runCatching { file.lastModified() }.getOrDefault(0L)
                if (lastModified <= 0L || lastModified >= cutoffMs) continue

                val absPath = file.absolutePath
                val canonPath = runCatching { file.canonicalPath }.getOrNull()
                if (absPath in normalizedRefs || (canonPath != null && canonPath in normalizedRefs)) {
                    continue
                }

                if (runCatching { file.delete() }.getOrDefault(false)) {
                    deletedCount++
                }
            }
        }

        return deletedCount
    }
}
