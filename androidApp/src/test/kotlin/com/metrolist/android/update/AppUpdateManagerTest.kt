package com.metrolist.android.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {
    @Test
    fun apkSelectionPicksTheUniversalApk() {
        assertEquals("Elegant-release.apk", releaseWithAssets("Elegant-release.apk", "MetroSpot-release.apk").apk?.name)
        assertEquals("Elegant.apk", releaseWithAssets("Elegant.apk", "Elegant-android-1.0.0-arm64-v8a.apk").apk?.name)
        assertEquals(
            "Elegant.apk",
            releaseWithAssets("Metrolist-izzy.apk", "Metrolist-with-Google-Cast.apk", "Elegant.apk").apk?.name,
        )
        assertEquals("Elegant-android-1.0.0.apk", releaseWithAssets("Elegant-android-1.0.0.apk").apk?.name)
        assertEquals("Elegant-android-1.0.0-universal.apk", releaseWithAssets("Elegant-android-1.0.0-universal.apk").apk?.name)
    }

    @Test
    fun numberingResetIgnoresLegacyReleasesAndRecognizesTheNextAndroidBuild() {
        val old = releaseWithAssets("Elegant-v14.0.9.apk").copy(tagName = "v14.0.9")
        val next = releaseWithAssets("Elegant-android-1.1.1.apk").copy(tagName = "v1.1.1")
        assertFalse(AppUpdateManager.isUpgrade(old, "1.1.0"))
        assertFalse(AppUpdateManager.isUpgrade(old, "1.1.0", crashRecovery = true))
        assertTrue(AppUpdateManager.isUpgrade(next, "1.1.0"))
        assertFalse(AppUpdateManager.isUpgrade(next, "1.1.1"))
        assertFalse(AppUpdateManager.isUpgrade(next.copy(draft = true), "1.1.0"))
    }

    @Test
    fun apkSelectionRejectsAbiSpecificIncompleteAndAmbiguousAssets() {
        assertNull(releaseWithAssets("Elegant-android-1.0.0-arm64-v8a.apk").apk)
        assertNull(releaseWithAssets("Elegant-android-1.0.0-debug.apk").apk)
        assertNull(releaseWithAssets("Elegant-android-13.0.0.apk").apk)
        assertNull(releaseWithAssets("unknown.apk").apk)
        assertNull(releaseWithAssets("ElegantDisc.apk", "metrolist-android-1.0.0.apk").apk)
        val incomplete = releaseWithAssets("Elegant.apk")
        assertNull(incomplete.copy(assets = incomplete.assets.map { it.copy(state = "new") }).apk)
        assertNull(releaseWithAssets("Elegant.apk", "ELEGANT.APK").apk)
    }

    private fun releaseWithAssets(vararg names: String) =
        GitHubRelease(
            tagName = "v1.0.0",
            htmlUrl = "https://github.com/darwinsin822/Elegant/releases/tag/v1.0.0",
            assets = names.map { GitHubReleaseAsset(it, "uploaded", 100, downloadUrl = "https://example.com/$it") },
        )

    @Test
    fun apkSignerMustMatchCurrentSignerOrProveForwardRotation() {
        val old = "old".encodeToByteArray()
        val current = "current".encodeToByteArray()
        val next = "next".encodeToByteArray()

        assertTrue(AppUpdateManager.signerDigestsMatch(listOf(current), listOf(current), listOf(old, current)))
        assertTrue(AppUpdateManager.signerDigestsMatch(listOf(current), listOf(next), listOf(old, current, next)))
        assertFalse(AppUpdateManager.signerDigestsMatch(listOf(current), listOf(old), listOf(old)))
        assertFalse(AppUpdateManager.signerDigestsMatch(listOf(current), listOf(next), listOf(next)))
        assertTrue(AppUpdateManager.signerDigestsMatch(listOf(old, current), listOf(current, old), emptyList()))
        assertFalse(AppUpdateManager.signerDigestsMatch(listOf(old, current), listOf(current), listOf(old, current)))
        assertFalse(AppUpdateManager.signerDigestsMatch(emptyList(), listOf(current), listOf(current)))
        assertFalse(AppUpdateManager.signerDigestsMatch(listOf(current), emptyList(), listOf(current)))
        assertFalse(AppUpdateManager.signerDigestsMatch(emptyList(), emptyList(), listOf(current)))
    }
}
