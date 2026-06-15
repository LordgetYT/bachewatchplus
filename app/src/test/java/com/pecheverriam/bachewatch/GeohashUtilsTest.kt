package com.pecheverriam.bachewatch

import com.pecheverriam.bachewatch.core.utils.GeohashUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeohashUtilsTest {

    @Test
    fun testGeohashEncoding() {
        val latitude = 19.4326
        val longitude = -99.1332
        
        val hash = GeohashUtils.encode(latitude, longitude, 8)
        
        assertEquals(8, hash.length)
        assertTrue(hash.all { it in "0123456789bcdefghjkmnpqrstuvwxyz" })
    }

    @Test
    fun testGeohashProximity() {
        val zocaloHash = GeohashUtils.encode(19.4326, -99.1332, 6)
        val cathedralHash = GeohashUtils.encode(19.4330, -99.1330, 6)

        assertEquals(zocaloHash, cathedralHash)
    }
}
