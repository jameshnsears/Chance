package com.github.jameshnsears.chance.ui.common

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DevicePlatformTest {
    @Test
    fun detectsHyperOsOnXiaomiAndSubBrands() {
        assertTrue(
            isHyperOsDevice(
                manufacturer = "Xiaomi",
                brand = "Xiaomi",
                incremental = "OS3.0.302.0.WOCCNXM",
                display = "AQ3A.240812.002",
            ),
        )
        assertTrue(
            isHyperOsDevice(
                manufacturer = "Xiaomi",
                brand = "Redmi",
                incremental = "OS4.0.16.0.XBMCNXM",
                display = "AQ3A.240812.002",
            ),
        )
        assertTrue(
            isHyperOsDevice(
                manufacturer = "Xiaomi",
                brand = "POCO",
                incremental = "V816.0.5.0.UNCMIXM",
                display = "HyperOS 2.0",
            ),
        )
    }

    @Test
    fun rejectsNonHyperOsDevices() {
        assertFalse(
            isHyperOsDevice(
                manufacturer = "Google",
                brand = "google",
                incremental = "OS3.0.302.0.WOCCNXM",
                display = "AP4A.250105.002",
            ),
        )
        assertFalse(
            isHyperOsDevice(
                manufacturer = "Xiaomi",
                brand = "Xiaomi",
                incremental = "V14.0.5.0.TMCMIXM",
                display = "TKQ1.221114.001",
            ),
        )
    }
}
