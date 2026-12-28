/*
 * Copyright (C) 2026 Metrolist Project & MetroSpot Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

package com.metrolist.shared.hifi

import com.metrolist.shared.equalizer.AudioSpectrumMeter
import com.metrolist.shared.equalizer.EqualizerProfiles
import com.metrolist.shared.settings.Settings
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlin.concurrent.Volatile

/** Immutable state read by the realtime audio thread without touching settings storage. */
data class HiFiDspSnapshot(
    val enabled: Boolean = false,
    val pureMode: Boolean = false,
    val dspActive: Boolean = false,
    val profile: HiFiProfile = HiFiProfile.BALANCED,
    val parameters: HiFiParameters? = null,
) {
    val bypass: Boolean get() = !dspActive
}

object HiFiEngine {
    private val lock = SynchronizedObject()

    @Volatile
    private var currentDeviceKey: String = DEFAULT_HIFI_DEVICE_KEY

    @Volatile
    private var snapshot: HiFiDspSnapshot? = null

    val deviceKey: String get() = currentDeviceKey

    fun dspSnapshot(): HiFiDspSnapshot = snapshot ?: synchronized(lock) { snapshot ?: computeSnapshot().also { snapshot = it } }

    fun refresh(): HiFiDspSnapshot =
        synchronized(lock) {
            val next = computeSnapshot()
            snapshot = next
            syncRuntime(next)
            next
        }

    private fun computeSnapshot(): HiFiDspSnapshot {
        val settings = Settings.shared
        val config = config()
        val profile = activeProfile(config)
        val enabled = settings.hiFiEnabled
        val parameters = HiFiProfiles.parametersFor(profile, config).sanitized()
        val pureMode = enabled && profile == HiFiProfile.PURE_HIFI
        val dspActive = enabled && !pureMode && !parameters.isIdentity
        return HiFiDspSnapshot(
            enabled = enabled,
            pureMode = pureMode,
            dspActive = dspActive,
            profile = profile,
            parameters = if (dspActive) parameters else null,
        )
    }

    private fun syncRuntime(snapshot: HiFiDspSnapshot) {
        val current = HiFiRuntime.state.value
        val legacyEqActive = !snapshot.enabled && !EqualizerProfiles.configuration.isIdentity
        HiFiRuntime.update(
            current.copy(
                activeProfile = snapshot.profile,
                dspActive = snapshot.dspActive,
                pureBypass = snapshot.pureMode || !snapshot.enabled,
                legacyEqActive = legacyEqActive,
                normalizationActive = Settings.shared.audioNormalization && !snapshot.pureMode,
            ),
        )
    }

    fun config(): HiFiConfig = HiFiConfigCodec.decode(Settings.shared.hiFiConfigJson)

    fun activeProfile(config: HiFiConfig = config()): HiFiProfile =
        config.deviceProfiles[currentDeviceKey]
            ?.let { name -> HiFiProfile.entries.firstOrNull { it.name == name } }
            ?: Settings.shared.hiFiActiveProfile

    fun parameters(
        profile: HiFiProfile = activeProfile(),
        config: HiFiConfig = config(),
    ): HiFiParameters = HiFiProfiles.parametersFor(profile, config).sanitized()

    /** Legacy MetroEQ is preserved but bypassed while the Hi-Fi engine owns the DSP chain. */
    fun isLegacyEqualizerSuppressed(): Boolean = dspSnapshot().enabled

    fun isNormalizationSuppressed(): Boolean = snapshot?.pureMode == true

    fun isUiActive(): Boolean = snapshot?.enabled ?: Settings.shared.hiFiEnabled

    fun setEnabled(enabled: Boolean) {
        Settings.shared.hiFiEnabled = enabled
        refresh()
    }

    fun setCurrentDevice(deviceKey: String?): Boolean {
        val next = deviceKey?.trim()?.takeIf { it.isNotEmpty() }?.take(120) ?: DEFAULT_HIFI_DEVICE_KEY
        if (next == currentDeviceKey) return false
        currentDeviceKey = next
        refresh()
        return true
    }

    fun selectProfile(profile: HiFiProfile) {
        val config = config()
        val next =
            config
                .copy(
                    deviceProfiles = config.deviceProfiles + (currentDeviceKey to profile.name),
                ).sanitized()
        if (currentDeviceKey == DEFAULT_HIFI_DEVICE_KEY) {
            Settings.shared.hiFiActiveProfile = profile
        }
        Settings.shared.hiFiConfigJson = HiFiConfigCodec.encode(next)
        refresh()
    }

    fun updateParameters(
        profile: HiFiProfile,
        parameters: HiFiParameters,
    ) {
        if (profile == HiFiProfile.PURE_HIFI) return
        val config = config()
        val next =
            config.copy(
                overrides = config.overrides + (profile.name to parameters.sanitized()),
            )
        Settings.shared.hiFiConfigJson = HiFiConfigCodec.encode(next)
        refresh()
    }

    fun editBand(
        profile: HiFiProfile,
        index: Int,
        transform: (HiFiBandConfig) -> HiFiBandConfig,
    ) {
        val parameters = parameters(profile)
        if (index !in parameters.bands.indices) return
        val updated =
            parameters.copy(
                bands =
                    parameters.bands.mapIndexed { bandIndex, band ->
                        if (bandIndex == index) transform(band).sanitized() else band
                    },
            )
        updateParameters(profile, updated)
    }

    fun updateSettings(
        profile: HiFiProfile,
        transform: (HiFiParameters) -> HiFiParameters,
    ) {
        updateParameters(profile, transform(parameters(profile)))
    }

    fun resetProfile(profile: HiFiProfile) {
        if (profile == HiFiProfile.PURE_HIFI) return
        val config = config()
        if (profile.name !in config.overrides) return
        val next = config.copy(overrides = config.overrides - profile.name)
        Settings.shared.hiFiConfigJson = HiFiConfigCodec.encode(next)
        refresh()
    }

    fun resetAllDefaults() {
        Settings.shared.hiFiActiveProfile = HiFiProfile.BALANCED
        Settings.shared.hiFiConfigJson = ""
        refresh()
    }

    fun savePreset(
        name: String,
        profile: HiFiProfile = activeProfile(),
    ): HiFiPreset? {
        val cleanName = name.trim().take(48)
        if (cleanName.isEmpty()) return null
        val config = config()
        val preset =
            HiFiPreset(
                id = "hifi_preset_${config.presets.size}_${cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(24)}",
                name = cleanName,
                parameters = parameters(profile, config),
            )
        val uniqueId = if (config.presets.any { it.id == preset.id }) "${preset.id}_${config.presets.size + 1}" else preset.id
        val stored = preset.copy(id = uniqueId)
        val next = config.copy(presets = (config.presets + stored).takeLast(64))
        Settings.shared.hiFiConfigJson = HiFiConfigCodec.encode(next)
        refresh()
        return stored
    }

    fun applyPreset(
        presetId: String,
        profile: HiFiProfile = activeProfile(),
    ) {
        if (profile == HiFiProfile.PURE_HIFI) return
        val preset = config().presets.firstOrNull { it.id == presetId } ?: return
        updateParameters(profile, preset.parameters)
    }

    fun deletePreset(presetId: String) {
        val config = config()
        if (config.presets.none { it.id == presetId }) return
        val next = config.copy(presets = config.presets.filterNot { it.id == presetId })
        Settings.shared.hiFiConfigJson = HiFiConfigCodec.encode(next)
        refresh()
    }

    fun resetRuntimeForTests() {
        synchronized(lock) {
            snapshot = null
            currentDeviceKey = DEFAULT_HIFI_DEVICE_KEY
        }
        HiFiRuntime.update(HiFiStatusSnapshot())
        AudioSpectrumMeter.reset()
    }
}
