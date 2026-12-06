package com.syvra.music

import com.syvra.music.musicroom.RoomConstants
import org.junit.Assert.assertEquals
import org.junit.Test

class RoomProtocolTest {

    @Test
    fun roomConstants_enforcesSixDeviceMaximum() {
        assertEquals(6, RoomConstants.MAX_DEVICES)
        assertEquals("192.168.49.1", RoomConstants.WIFI_DIRECT_GROUP_OWNER_IP)
    }
}
