package com.blankpass.lsposed.update

import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class UpdateCheckerTest {
    private val current = checkNotNull(ReleaseVersion.parse("1.0.2"))
    private fun release(tag: String) = ReleaseInfo(tag, "https://github.com/Mizukami-Pro/BlankPass/releases/tag/$tag", "Changes")

    private class MemoryStore : UpdateStore {
        override var quietDay: String? = null
        override var lastDay: String? = null
        override var cachedRelease: ReleaseInfo? = null
        override var lastError: UpdateError? = null
    }

    @Test
    fun versionsAreComparedNumericallyAndPrereleasesRemainOlder() {
        fun version(value: String) = checkNotNull(ReleaseVersion.parse(value))
        assertTrue(version("v1.0.10") > current)
        assertTrue(version("1.0.2-rc.10") > version("1.0.2-rc.2"))
        assertTrue(current > version("1.0.2-rc.10"))
        assertEquals(0, current.compareTo(version("v1.0.2+build.20")))
        assertNull(ReleaseVersion.parse("latest"))
        assertNull(ReleaseVersion.parse("1.0.02"))
    }

    @Test
    fun noUpdateSurvivesAppRestartButManualCheckAlwaysRetries() = runBlocking {
        val store = MemoryStore()
        var requests = 0
        fun checker() = UpdateChecker(store, current, { requests++; release("v1.0.1") }, { LocalDate.of(2026, 12, 14) })
        assertFalse(checker().check(automatic = true).state.hasUpdate)
        assertTrue(checker().check(automatic = true).skipped)
        assertEquals(1, requests)
        assertFalse(checker().check(automatic = false).skipped)
        assertEquals(2, requests)
    }

    @Test
    fun networkFailureIsQuietForTheDayAndRetriesNextDay() = runBlocking {
        val store = MemoryStore()
        var date = LocalDate.of(2026, 12, 14)
        var requests = 0
        fun checker() = UpdateChecker(store, current, { requests++; throw IOException("offline") }, { date })
        assertEquals(UpdateError.NETWORK, checker().check(automatic = true).state.error)
        assertTrue(checker().check(automatic = true).skipped)
        assertEquals(1, requests)
        checker().check(automatic = false)
        assertEquals(2, requests)
        date = date.plusDays(1)
        assertFalse(checker().check(automatic = true).skipped)
        assertEquals(3, requests)
    }

    @Test
    fun newerReleaseIsAvailableWithoutRepeatedRequestsInTheSameSession() = runBlocking {
        val store = MemoryStore()
        var requests = 0
        fun checker() = UpdateChecker(store, current, { requests++; release("v1.0.3") }, { LocalDate.of(2026, 12, 14) })
        val firstSession = checker()
        assertTrue(firstSession.check(automatic = true).state.hasUpdate)
        assertTrue(firstSession.check(automatic = true).skipped)
        assertEquals(1, requests)
        assertTrue(checker().check(automatic = true).state.hasUpdate)
        assertEquals(2, requests)
        assertNull(store.quietDay)
    }
}
