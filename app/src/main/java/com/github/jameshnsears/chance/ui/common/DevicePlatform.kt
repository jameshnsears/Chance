package com.github.jameshnsears.chance.ui.common

import android.os.Build

internal fun isHyperOsDevice(): Boolean =
    isHyperOsDevice(
        manufacturer = Build.MANUFACTURER,
        brand = Build.BRAND,
        incremental = Build.VERSION.INCREMENTAL,
        display = Build.DISPLAY,
    )

internal fun isHyperOsDevice(
    manufacturer: String?,
    brand: String?,
    incremental: String?,
    display: String?,
): Boolean {
    val xiaomiDevice =
        listOf(manufacturer, brand).any { value ->
            value.equals("Xiaomi", ignoreCase = true) ||
                value.equals("Redmi", ignoreCase = true) ||
                value.equals("POCO", ignoreCase = true)
        }
    if (!xiaomiDevice) return false
    return listOf(incremental, display).any { value ->
        value?.startsWith("OS", ignoreCase = true) == true ||
            value?.contains("HyperOS", ignoreCase = true) == true
    }
}
