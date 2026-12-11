package com.qirshak.app

import com.qirshak.app.domain.sync.SyncAction
import com.qirshak.app.domain.sync.SyncPlanner
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncPlannerTest {

    @Test
    fun noRemoteFileUploadsLocal() {
        assertEquals(SyncAction.UPLOAD_LOCAL, SyncPlanner.decide(false, 0L, 1_000L))
        assertEquals(SyncAction.UPLOAD_LOCAL, SyncPlanner.decide(false, 0L, 0L))
    }

    @Test
    fun freshDeviceRestoresRemote() {
        assertEquals(SyncAction.RESTORE_REMOTE, SyncPlanner.decide(true, 5_000L, 0L))
    }

    @Test
    fun newerRemoteRestores() {
        assertEquals(SyncAction.RESTORE_REMOTE, SyncPlanner.decide(true, 9_000L, 8_000L))
    }

    @Test
    fun olderRemoteKeepsLocalAndUploads() {
        assertEquals(SyncAction.UPLOAD_LOCAL, SyncPlanner.decide(true, 7_000L, 8_000L))
    }

    @Test
    fun sameTimestampDoesNothing() {
        assertEquals(SyncAction.NOTHING, SyncPlanner.decide(true, 8_000L, 8_000L))
    }
}
