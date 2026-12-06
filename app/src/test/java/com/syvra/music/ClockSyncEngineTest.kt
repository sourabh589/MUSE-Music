package com.syvra.music

import com.syvra.music.musicroom.ClockSyncEngine
import com.syvra.music.musicroom.ClockSyncSample
import org.junit.Assert.assertEquals
import org.junit.Test

class ClockSyncEngineTest {

    @Test
    fun computeSample_calculatesOffsetAndRttAccurately() {
        // Guest clock is 500ms behind Host clock, network delay is 20ms each way
        val t1 = 1000L
        val t2 = 1520L
        val t3 = 1522L
        val t4 = 1042L

        val sample = ClockSyncEngine.computeSample(t1, t2, t3, t4)
        assertEquals(500L, sample.offsetMs)
        assertEquals(40L, sample.rttMs)
    }

    @Test
    fun selectBestSample_picksLowestRtt() {
        val samples = listOf(
            ClockSyncSample(offsetMs = 490L, rttMs = 85L),
            ClockSyncSample(offsetMs = 502L, rttMs = 18L),
            ClockSyncSample(offsetMs = 515L, rttMs = 45L)
        )
        val best = ClockSyncEngine.selectBestSample(samples)
        assertEquals(18L, best.rttMs)
        assertEquals(502L, best.offsetMs)
    }
}
