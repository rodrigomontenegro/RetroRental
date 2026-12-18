package com.rodrigomontenegro.retrorental.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformCatalogTest {
    @Test
    fun platformIdsAreUnique() {
        assertEquals(
            InitialPlatforms.all.size,
            InitialPlatforms.all.map { it.id }.toSet().size,
        )
    }

    @Test
    fun everyPlatformHasExtensionsAndDisplayInformation() {
        InitialPlatforms.all.forEach { platform ->
            assertTrue(platform.displayName.isNotBlank())
            assertTrue(platform.mediaDescription.isNotBlank())
            assertTrue(platform.acceptedExtensions.isNotEmpty())
            assertTrue(platform.acceptedExtensions.all { it == it.lowercase() })
        }
    }

    @Test
    fun keepsOriginalStableIdsAndAddsBroadCatalog() {
        assertNotNull(InitialPlatforms.find("nes"))
        assertNotNull(InitialPlatforms.find("psx"))
        assertNotNull(InitialPlatforms.find("psp"))
        assertNotNull(InitialPlatforms.find("dreamcast"))
        assertNotNull(InitialPlatforms.find("arcade"))
        assertTrue(InitialPlatforms.all.size >= 60)
    }
}
