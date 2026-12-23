package com.rodrigomontenegro.retrorental.data.player

import org.junit.Assert.*
import org.junit.Test

class LaunchPlanTest {
    private val defaults = LaunchOptions()
    private fun plan(id: String) = KnownEmulators.all.single { it.id == id }.attempts(defaults)

    @Test fun dolphinUsesMainAndTvBeforeView() {
        val attempts = plan("dolphin")
        assertEquals(listOf(Route.MainExtra, Route.MainExtra, Route.View), attempts.map { it.route })
        assertEquals("AutoStartFile", attempts.first().extra)
        assertTrue(attempts[1].activity!!.endsWith(".TvMainActivity"))
        assertEquals(Route.ViewExtra, plan("dolphin-handheld").first().route)
    }

    @Test fun cemuAndYuzuHaveDistinctContractsAndPackageFallback() {
        for (id in listOf("cemu", "cemu-odin")) {
            assertEquals("info.cemu.cemu.emulation.EmulationActivity", plan(id).first().activity)
            assertEquals(LaunchAttempt(Route.View), plan(id).last())
        }
        for (id in listOf("yuzu", "yuzu-ea")) {
            assertEquals(Route.Yuzu, plan(id).first().route)
            assertEquals("org.yuzu.yuzu_emu.activities.EmulationActivity", plan(id).first().activity)
            assertEquals(LaunchAttempt(Route.View), plan(id).last())
        }
    }

    @Test fun retroArchUsesActualDataDirectoryAndRespectsOverrides() {
        val dir = "/data/user/10/com.retroarch.ra32"
        assertEquals(Route.RetroArch, plan("retroarch-ra32").single().route)
        assertEquals("$dir/cores/mesen_libretro_android.so", defaults.corePath("com.retroarch.ra32", "nes", dir))
        assertNull(defaults.corePath("pkg", "unknown", dir))
        assertEquals("/cores/game.so", defaults.copy(core = "/cores/game.so").corePath("pkg", "unknown", dir))
        assertEquals("$dir/cores/game.so", defaults.copy(core = "game.so").corePath("pkg", "unknown", dir))
    }

    @Test fun pathsRejectTraversalAndOpaqueProviderIds() {
        assertEquals("/sd/Games/a b", storagePath("primary:Games/a b", "/sd"))
        assertEquals("/storage/ABCD-0123/a", storagePath("ABCD-0123:a", "/sd"))
        for (id in listOf("primary:../x", "primary:/x", "unknown:secret", "primary:", "raw:/storage/file")) {
            assertNull(storagePath(id, "/sd"))
        }
        assertFalse(defaults.copy(core = "/tmp/../bad.so").valid())
        assertFalse(defaults.copy(config = "bad.cfg").valid())
        assertTrue(defaults.copy(config = "/custom folder/retroarch.cfg").valid())
    }

    @Test fun genericPlayerStaysInSelectedPackage() {
        val player = EmulatorDefinition.generic(InstalledAppInfo("Secret", "private.app", "private.app.Start"))
        assertEquals(LaunchAttempt(Route.View), player.attempts(defaults).single())
        val options = LaunchOptions(LaunchMode.View, ".Play", mime = "application/zip")
        assertEquals(LaunchAttempt(Route.View, "private.app.Play", mime = "application/zip"), player.attempts(options).first())
        assertFalse(options.copy(activity = "other.app/.Play").valid())
        assertFalse(options.copy(extra = "key\nvalue").valid())
        assertTrue(player.attempts(LaunchOptions(LaunchMode.AppOnly)).isEmpty())
        assertEquals("ROM", player.attempts(LaunchOptions(LaunchMode.MainExtra)).first().extra)
    }

    @Test fun onlyExplicitFeedbackCanConfirmARequest() {
        assertEquals(LaunchStatus.Requested, LaunchStatus.Requested.reported(null))
        assertEquals(LaunchStatus.UserConfirmed, LaunchStatus.Requested.reported(true))
        assertEquals(LaunchStatus.UserReportedFailure, LaunchStatus.Requested.reported(false))
        assertEquals(LaunchStatus.AppOnly, LaunchStatus.AppOnly.reported(true))
        assertEquals(LaunchStatus.AccessDenied, LaunchStatus.AccessDenied.reported(true))
    }

    @Test fun reportsOnlyUseCatalogIds() {
        assertEquals("custom", diagnosticPlayer("generic:private.app"))
        assertEquals("custom", diagnosticPlayer("content://provider/private.rom"))
        assertEquals("dolphin", diagnosticPlayer("dolphin"))
        assertNull(diagnosticPlayer(null))
    }
}
