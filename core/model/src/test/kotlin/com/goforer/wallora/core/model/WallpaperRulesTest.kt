package com.goforer.wallora.core.model

import org.junit.Assert.*
import org.junit.Test

class WallpaperRulesTest {
    private val member = AuthSession(isAuthenticated = true, accountId = "A", loggedInAtMillis = 7)
    private val hour = AutoWallpaperInterval.HOURS_1
    private val off = AutoWallpaperInterval.OFF
    private fun photo(id: String) = Photo(id, 10, 20, "#000000", null, 0,
        PhotoUrls("", "", "", "", ""), PhotoUser("a", "a", "a", null), "")

    @Test fun keepDeviceResolution() {
        for (size in listOf(720 to 1600, 1080 to 1920, 1080 to 2400, 1440 to 3200, 2208 to 1768)) {
            assertEquals(size, WallpaperRules.fit(size.first, size.second))
        }
    }
    @Test fun rejectEmptyScreen() {
        assertThrows(IllegalArgumentException::class.java) { WallpaperRules.fit(0, 960) }
    }
    @Test fun reduceDecodeSize() {
        assertEquals(2, WallpaperRules.sample(2160, 3840, 720, 1600))
    }
    @Test fun rejectGuest() {
        assertFalse(WallpaperRules.canRun(AuthSession(), ":0", false, off))
    }
    @Test fun rejectStaleJobEvenForSameAccount() {
        assertFalse(WallpaperRules.canRun(member, "A:6", true, hour))
        assertFalse(WallpaperRules.canRun(member, "B:7", true, hour))
    }
    @Test fun scheduledAndManual() {
        assertTrue(WallpaperRules.canRun(member, "A:7", true, hour))
        assertTrue(WallpaperRules.canRun(member, "A:7", false, off))
        assertFalse(WallpaperRules.canRun(member, "A:7", true, off))
    }
    @Test fun avoidRepeatWithoutExhaustion() {
        val a = photo("a")
        val b = photo("b")
        assertEquals(listOf(b), WallpaperRules.candidates(listOf(a, a, b), "a"))
        assertEquals(listOf(a), WallpaperRules.candidates(listOf(a), "a"))
        assertTrue(WallpaperRules.candidates(emptyList(), "a").isEmpty())
    }
    @Test fun bindStateProviderPurposeAndTime() {
        val token = "signup_random"
        assertTrue(WallpaperRules.validCallback(token,token,"kakao","kakao",300))
        assertFalse(WallpaperRules.validCallback(token,token,"kakao","facebook",300))
        assertFalse(WallpaperRules.validCallback(token,token,"kakao","kakao",600001))
        assertFalse(WallpaperRules.validCallback(token,"login_random","kakao","kakao",400))
    }
}
