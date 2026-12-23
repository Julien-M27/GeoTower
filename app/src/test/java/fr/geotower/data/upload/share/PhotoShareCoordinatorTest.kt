package fr.geotower.data.upload.share

import fr.geotower.data.upload.SignalQuestUploadFile
import fr.geotower.data.upload.SignalQuestUploadFileStatus
import fr.geotower.data.upload.SignalQuestUploadManifest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoShareCoordinatorTest {

    private fun manifest(uploadId: String, fileNames: List<String>): SignalQuestUploadManifest {
        return SignalQuestUploadManifest(
            uploadId = uploadId,
            siteId = "12345",
            operator = "orange",
            description = "Test",
            createdAtMillis = 1000L,
            files = fileNames.map { name ->
                SignalQuestUploadFile(
                    sourceFileName = name,
                    sourceMimeType = "image/jpeg",
                    sourceSizeBytes = 1024L,
                    status = SignalQuestUploadFileStatus.PENDING
                )
            }
        )
    }

    @Test
    fun distributesFilesAcrossThreeRelaysWithoutDuplicates() {
        val coordinator = PhotoShareCoordinator(leaseDurationMs = 60_000L)
        coordinator.setManifests(listOf(manifest("u1", listOf("a.jpg", "b.jpg", "c.jpg"))))

        val c1 = coordinator.claimNext("r1", "Phone 1", nowMs = 1_000L)
        val c2 = coordinator.claimNext("r2", "Phone 2", nowMs = 1_000L)
        val c3 = coordinator.claimNext("r3", "Phone 3", nowMs = 1_000L)
        val c4 = coordinator.claimNext("r4", "Phone 4", nowMs = 1_000L)

        assertNotNull(c1.task)
        assertNotNull(c2.task)
        assertNotNull(c3.task)
        assertNull(c4.task)
        assertFalse(c4.done) // 3 files still leased, not done yet!

        val assigned = setOf(c1.task!!.sourceFileName, c2.task!!.sourceFileName, c3.task!!.sourceFileName)
        assertEquals(setOf("a.jpg", "b.jpg", "c.jpg"), assigned)
        assertTrue(coordinator.hasActiveLease("u1", "a.jpg", nowMs = 1_500L))
    }

    @Test
    fun expiredLeaseBecomesAvailableAgain() {
        val coordinator = PhotoShareCoordinator(leaseDurationMs = 10_000L)
        coordinator.setManifests(listOf(manifest("u1", listOf("only.jpg"))))

        val first = coordinator.claimNext("r1", "Phone 1", nowMs = 1_000L)
        assertEquals("only.jpg", first.task?.sourceFileName)

        val blocked = coordinator.claimNext("r2", "Phone 2", nowMs = 5_000L)
        assertNull(blocked.task)

        val reclaimed = coordinator.claimNext("r2", "Phone 2", nowMs = 12_000L)
        assertEquals("only.jpg", reclaimed.task?.sourceFileName)
        assertFalse(coordinator.canDownload("r1", "u1", "only.jpg", nowMs = 12_000L))
        assertTrue(coordinator.canDownload("r2", "u1", "only.jpg", nowMs = 12_000L))
    }

    @Test
    fun ackUpdatesStatsAndCompletesQueue() {
        val coordinator = PhotoShareCoordinator(leaseDurationMs = 60_000L)
        coordinator.setManifests(listOf(manifest("u1", listOf("a.jpg", "b.jpg"))))

        val c1 = coordinator.claimNext("r1", "Phone 1", nowMs = 1_000L)
        val (ack1, updated1) = coordinator.ack(
            clientId = "r1",
            clientName = "Phone 1",
            uploadId = "u1",
            sourceFileName = c1.task!!.sourceFileName,
            status = SignalQuestUploadFileStatus.AWAITING_VALIDATION,
            remotePhotoId = "p1",
            nowMs = 2_000L
        )
        assertTrue(ack1.ok)
        assertNotNull(updated1)

        val c2 = coordinator.claimNext("r1", "Phone 1", nowMs = 2_100L)
        val (ack2, _) = coordinator.ack(
            clientId = "r1",
            clientName = "Phone 1",
            uploadId = "u1",
            sourceFileName = c2.task!!.sourceFileName,
            status = SignalQuestUploadFileStatus.UPLOADED,
            remotePhotoId = "p2",
            nowMs = 3_000L
        )
        assertTrue(ack2.ok)

        val finalClaim = coordinator.claimNext("r1", "Phone 1", nowMs = 3_100L)
        assertNull(finalClaim.task)
        assertTrue(finalClaim.done)

        val snap = coordinator.snapshot(nowMs = 3_100L)
        assertEquals(2, snap.uploadedCount)
        assertEquals(0, snap.pendingCount)
        assertEquals(0, snap.leasedCount)
        assertEquals(2, snap.activeClients.first().uploadedCount)
    }
}
