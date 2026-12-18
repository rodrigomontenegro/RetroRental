package com.rodrigomontenegro.retrorental.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RomIdentityTest {
    private val detector = RomConflictDetector()

    @Test
    fun parserRemovesRegionAndRevisionFromCanonicalTitle() {
        val parsed = RomNameParser.parse("Chrono Trigger (USA) (Rev 1).sfc")

        assertEquals("Chrono Trigger", parsed.displayTitle)
        assertEquals("chrono trigger", parsed.canonicalTitle)
        assertEquals("USA", parsed.region)
        assertEquals("1", parsed.revision)
    }

    @Test
    fun parserDetectsHackAndTranslationTags() {
        val parsed = RomNameParser.parse("Super Mario World (USA) [Hack] [Spanish Translation].sfc")

        assertTrue("Hack" in parsed.modificationTags)
        assertTrue("Translation" in parsed.modificationTags)
        assertTrue("Spanish" in parsed.languages)
    }

    @Test
    fun regionalFilesBecomeOneVariantConflict() {
        val conflicts = detector.detect(
            listOf(
                rom("a", "Sonic the Hedgehog (USA).md"),
                rom("b", "Sonic the Hedgehog (Europe).md"),
            ),
        )

        assertEquals(1, conflicts.size)
        assertEquals(RomConflictType.RegionalOrRevisionVariant, conflicts.single().type)
    }

    @Test
    fun matchingHashesAreExactDuplicates() {
        val conflicts = detector.detect(
            listOf(
                rom("a", "Final Fantasy IX (USA) (Disc 1).chd", sha1 = "same"),
                rom("b", "Final Fantasy IX (USA) (Disc 1).chd", sha1 = "same"),
            ),
        )

        assertEquals(RomConflictType.ExactDuplicate, conflicts.single().type)
    }

    @Test
    fun unrelatedTitlesAreNotGrouped() {
        val conflicts = detector.detect(
            listOf(
                rom("a", "Wild Guns (USA).sfc"),
                rom("b", "Chrono Trigger (USA).sfc"),
            ),
        )

        assertTrue(conflicts.isEmpty())
    }

    private fun rom(id: String, name: String, sha1: String? = null) = RomDescriptor(
        id = id,
        platformId = "test",
        fileName = name,
        size = 1024,
        sha1 = sha1,
    )
}
