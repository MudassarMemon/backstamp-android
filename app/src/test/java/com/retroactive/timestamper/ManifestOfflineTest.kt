package com.retroactive.timestamper

import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

class ManifestOfflineTest {
    @Test
    fun manifestHasNoInternetPermission() {
        val candidates = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml"),
            File("../app/src/main/AndroidManifest.xml"),
        )
        val manifest = candidates.first { it.exists() }.readText()
        assertFalse(manifest.contains("android.permission.INTERNET"))
        assertFalse(manifest.contains("android.permission.ACCESS_NETWORK_STATE"))
        assertFalse(manifest.contains("android.permission.ACCESS_WIFI_STATE"))
    }
}
