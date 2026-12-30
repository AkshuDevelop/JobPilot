package com.jobpilot.app

import com.jobpilot.app.data.repo.StoragePruner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.TimeUnit

class V26StoragePrunerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val nowMs = 1_800_000_000_000L
    private val dayMs = TimeUnit.DAYS.toMillis(1L)

    private fun createAgedFile(dir: File, name: String, ageMs: Long): File {
        val file = File(dir, name)
        file.writeText("dummy content")
        assertTrue("Failed to set lastModified on $name", file.setLastModified(nowMs - ageMs))
        return file
    }

    @Test
    fun prunesOldUnreferencedPdfs_keepsRecentAndReferencedPdfs() {
        val resumesDir = tempFolder.newFolder("resumes")
        val oldUnreferenced = createAgedFile(resumesDir, "old_orphan.pdf", 31L * dayMs)
        val oldUnreferencedUpper = createAgedFile(resumesDir, "old_orphan_upper.PDF", 45L * dayMs)
        val recentUnreferenced = createAgedFile(resumesDir, "recent_orphan.pdf", 5L * dayMs)
        val oldReferenced = createAgedFile(resumesDir, "old_active.pdf", 60L * dayMs)
        val oldNonPdf = createAgedFile(resumesDir, "notes.txt", 90L * dayMs)

        val deleted = StoragePruner.pruneOrphanedPdfs(
            directories = listOf(resumesDir),
            referencedPaths = setOf(oldReferenced.absolutePath),
            nowMs = nowMs,
            maxAgeDays = 30L
        )

        assertEquals(2, deleted)
        assertFalse(oldUnreferenced.exists())
        assertFalse(oldUnreferencedUpper.exists())
        assertTrue(recentUnreferenced.exists())
        assertTrue(oldReferenced.exists())
        assertTrue(oldNonPdf.exists())
    }

    @Test
    fun preservesOldReferencedPdfMatchedByCanonicalPath() {
        val resumesDir = tempFolder.newFolder("resumes")
        val subDir = File(resumesDir, "sub").apply { mkdirs() }
        val referenced = createAgedFile(resumesDir, "canonical_keep.pdf", 40L * dayMs)
        val nonCanonicalRef = "${subDir.absolutePath}/../canonical_keep.pdf"

        val deleted = StoragePruner.pruneOrphanedPdfs(
            directories = listOf(resumesDir),
            referencedPaths = setOf(nonCanonicalRef),
            nowMs = nowMs,
            maxAgeDays = 30L
        )

        assertEquals(0, deleted)
        assertTrue(referenced.exists())
    }

    @Test
    fun handlesBoundaryAgeCorrectly() {
        val cacheDir = tempFolder.newFolder("cache")
        val exactlyThirtyDays = createAgedFile(cacheDir, "exact_30d.pdf", 30L * dayMs)
        val strictlyOlder = createAgedFile(cacheDir, "older_30d_plus_1s.pdf", 30L * dayMs + 1_000L)

        val deleted = StoragePruner.pruneOrphanedPdfs(
            directories = listOf(cacheDir),
            referencedPaths = emptySet(),
            nowMs = nowMs,
            maxAgeDays = 30L
        )

        assertEquals(1, deleted)
        assertTrue(exactlyThirtyDays.exists())
        assertFalse(strictlyOlder.exists())
    }

    @Test
    fun ignoresMissingDirectoriesAndFilesAndPrunesAcrossMultipleDirs() {
        val dirA = tempFolder.newFolder("dirA")
        val dirB = tempFolder.newFolder("dirB")
        val missingDir = File(tempFolder.root, "does_not_exist")
        val regularFileAsDir = createAgedFile(dirA, "not_a_dir.txt", 40L * dayMs)

        val oldA = createAgedFile(dirA, "a.pdf", 35L * dayMs)
        val oldB = createAgedFile(dirB, "b.pdf", 35L * dayMs)
        val keepB = createAgedFile(dirB, "keep.pdf", 35L * dayMs)

        val deleted = StoragePruner.pruneOrphanedPdfs(
            directories = listOf(missingDir, regularFileAsDir, dirA, dirB),
            referencedPaths = setOf(keepB.absolutePath, "   ", "/nonexistent/ref.pdf"),
            nowMs = nowMs,
            maxAgeDays = 30L
        )

        assertEquals(2, deleted)
        assertFalse(oldA.exists())
        assertFalse(oldB.exists())
        assertTrue(keepB.exists())
        assertTrue(regularFileAsDir.exists())
    }
}
