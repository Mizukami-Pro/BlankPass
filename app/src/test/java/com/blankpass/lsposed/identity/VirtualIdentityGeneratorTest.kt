package com.blankpass.lsposed.identity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VirtualIdentityGeneratorTest {
    @Test
    fun telephonyAndAdvertisingIdentifiersUseTheirOwnApiFormats() {
        val profile = VirtualIdentityGenerator.generateDeterministic("com.example.formats", actualSdk = 37)
        assertTrue(profile.meid.matches(Regex("[0-9A-F]{14}")))
        val advertisingId = java.util.UUID.fromString(profile.advertisingId)
        assertEquals(4, advertisingId.version())
        assertEquals(2, advertisingId.variant())
        assertNotEquals(profile.oaid, profile.advertisingId)
        assertEquals(32, profile.aaid.length)
    }

    @Test
    fun generatedProfileIsPlausible() {
        val profile = VirtualIdentityGenerator.generate("com.example.app", actualSdk = 35)

        assertTrue(profile.isPlausible)
        assertTrue(profile.sdkInt <= 35)
        assertTrue(VirtualIdentityGenerator.isLuhnValid(profile.udid))
        assertEquals(16, profile.androidId.length)
        assertEquals(43, profile.vaid.length)
        assertTrue(profile.fingerprint.contains(profile.brand))
        assertTrue(profile.fingerprint.contains(profile.device))
        assertTrue(profile.fingerprint.contains(profile.buildId))
    }

    @Test
    fun deterministicFallbackIsStableAndPackageSpecific() {
        val first = VirtualIdentityGenerator.generateDeterministic("com.example.one", actualSdk = 34)
        val again = VirtualIdentityGenerator.generateDeterministic("com.example.one", actualSdk = 34)
        val other = VirtualIdentityGenerator.generateDeterministic("com.example.two", actualSdk = 34)

        assertEquals(first.androidId, again.androidId)
        assertEquals(first.serial, again.serial)
        assertEquals(first.fingerprint, again.fingerprint)
        assertNotEquals(first.androidId, other.androidId)
        assertNotEquals(first.oaid, other.oaid)
    }

    @Test
    fun knownLuhnImeiIsAccepted() {
        assertTrue(VirtualIdentityGenerator.isLuhnValid("490154203237518"))
        assertFalse(VirtualIdentityGenerator.isLuhnValid("490154203237519"))
    }

    @Test
    fun oldDeviceNeverGetsNewerSdk() {
        val profile = VirtualIdentityGenerator.generate("com.example.old", actualSdk = 26)
        assertTrue(profile.sdkInt <= 26)
    }

    @Test
    fun everyTemplateCanGenerateAProfileAtItsOwnSdkLevel() {
        DeviceCatalog.templates.forEach { template ->
            template.osVariants.forEach { variant ->
                val profile = VirtualIdentityGenerator.generateDeterministic(
                    "com.example.${template.id}.${variant.sdkInt}",
                    actualSdk = variant.sdkInt
                )
                assertTrue(profile.sdkInt <= variant.sdkInt)
                assertFalse(profile.androidId == "9774d56d682e549c")
            }
        }
    }
}
