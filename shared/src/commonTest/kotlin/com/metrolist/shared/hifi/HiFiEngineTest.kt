package com.metrolist.shared.hifi

import com.metrolist.shared.settings.Settings
import com.russhwolf.settings.MapSettings
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HiFiEngineTest {
    @BeforeTest
    fun setUp() {
        Settings.replaceSharedForTest(Settings(MapSettings()))
        HiFiEngine.resetRuntimeForTests()
    }

    @AfterTest
    fun tearDown() {
        HiFiEngine.resetRuntimeForTests()
        Settings.replaceSharedForTest(null)
    }

    @Test
    fun freshInstallEnablesBalancedWhileExistingInstallKeepsLegacyChain() {
        assertTrue(Settings.shared.hiFiEnabled)
        assertEquals(HiFiProfile.BALANCED, Settings.shared.hiFiActiveProfile)
        assertEquals(HiFiProfile.BALANCED, HiFiEngine.activeProfile())

        val fresh = MapSettings()
        assertTrue(Settings(fresh).hiFiEnabled)
        assertTrue(Settings(fresh).hiFiEnabled)
        Settings(fresh).hiFiEnabled = false
        assertFalse(Settings(fresh).hiFiEnabled)
        val existing = MapSettings("equalizerEnabled" to true)
        Settings.replaceSharedForTest(Settings(existing))
        HiFiEngine.resetRuntimeForTests()
        assertFalse(Settings.shared.hiFiEnabled)
        val snapshot = HiFiEngine.dspSnapshot()
        assertFalse(snapshot.enabled)
        assertTrue(snapshot.bypass)
    }

    @Test
    fun selectingProfilesIsIndependentPerOutputDevice() {
        HiFiEngine.setCurrentDevice("type=1:name=speaker")
        HiFiEngine.selectProfile(HiFiProfile.DEEP_BASS)
        assertEquals(HiFiProfile.DEEP_BASS, HiFiEngine.activeProfile())

        HiFiEngine.setCurrentDevice("type=11:name=usb dac")
        assertEquals(HiFiProfile.BALANCED, HiFiEngine.activeProfile())
        HiFiEngine.selectProfile(HiFiProfile.STUDIO_PRO)
        assertEquals(HiFiProfile.STUDIO_PRO, HiFiEngine.activeProfile())

        HiFiEngine.setCurrentDevice("type=1:name=speaker")
        assertEquals(HiFiProfile.DEEP_BASS, HiFiEngine.activeProfile())
        HiFiEngine.setCurrentDevice("type=11:name=usb dac")
        assertEquals(HiFiProfile.STUDIO_PRO, HiFiEngine.activeProfile())
    }

    @Test
    fun pureHiFiBypassesDspAndSuppressesLegacyEngineAndNormalization() {
        Settings.shared.audioNormalization = true
        HiFiEngine.selectProfile(HiFiProfile.PURE_HIFI)
        val snapshot = HiFiEngine.refresh()
        assertTrue(snapshot.enabled)
        assertTrue(snapshot.pureMode)
        assertFalse(snapshot.dspActive)
        assertNull(snapshot.parameters)
        assertTrue(HiFiEngine.isLegacyEqualizerSuppressed())
        assertTrue(HiFiEngine.isNormalizationSuppressed())
    }

    @Test
    fun editingBandUpdatesProfileAndResetsIndependently() {
        HiFiEngine.setCurrentDevice("type=1:name=speaker")
        HiFiEngine.selectProfile(HiFiProfile.STUDIO_PRO)
        HiFiEngine.editBand(HiFiProfile.STUDIO_PRO, 3) { band -> band.copy(gainDb = 4.5f, q = 2.2f) }
        val edited = HiFiEngine.parameters(HiFiProfile.STUDIO_PRO)
        assertEquals(4.5f, edited.bands[3].gainDb)
        assertEquals(2.2f, edited.bands[3].q)
        assertTrue(HiFiEngine.refresh().dspActive)

        HiFiEngine.resetProfile(HiFiProfile.STUDIO_PRO)
        val reset = HiFiEngine.parameters(HiFiProfile.STUDIO_PRO)
        assertEquals(0f, reset.bands[3].gainDb)

        HiFiEngine.selectProfile(HiFiProfile.DEEP_BASS)
        HiFiEngine.resetAllDefaults()
        assertEquals(HiFiProfile.BALANCED, HiFiEngine.activeProfile())
        assertTrue(HiFiEngine.config().overrides.isEmpty())
        assertTrue(HiFiEngine.config().deviceProfiles.isEmpty())
    }

    @Test
    fun presetsCanBeSavedAppliedAndDeleted() {
        HiFiEngine.selectProfile(HiFiProfile.STUDIO_PRO)
        HiFiEngine.editBand(HiFiProfile.STUDIO_PRO, 0) { it.copy(gainDb = 3f) }
        val preset = HiFiEngine.savePreset("Warm  budget")
        assertNotNull(preset)
        assertTrue(preset.name == "Warm  budget")
        HiFiEngine.resetProfile(HiFiProfile.STUDIO_PRO)
        assertEquals(0f, HiFiEngine.parameters(HiFiProfile.STUDIO_PRO).bands[0].gainDb)

        HiFiEngine.applyPreset(preset.id, HiFiProfile.STUDIO_PRO)
        assertEquals(3f, HiFiEngine.parameters(HiFiProfile.STUDIO_PRO).bands[0].gainDb)

        HiFiEngine.deletePreset(preset.id)
        assertTrue(HiFiEngine.config().presets.isEmpty())
        assertNull(HiFiEngine.savePreset("   "))
    }

    @Test
    fun engineSwitchChangesActiveDspState() {
        HiFiEngine.setEnabled(false)
        assertFalse(Settings.shared.hiFiEnabled)
        assertFalse(HiFiEngine.refresh().dspActive)
        assertFalse(HiFiEngine.isLegacyEqualizerSuppressed())
        HiFiEngine.setEnabled(true)
        assertTrue(HiFiEngine.refresh().dspActive)
        assertNotEquals(HiFiBitPerfectState.CONFIRMED, HiFiRuntime.state.value.bitPerfect.state)
    }
}
