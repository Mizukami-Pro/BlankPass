package com.blankpass.lsposed.identity

import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Random
import java.util.UUID

/**
 * Generates a coherent virtual identity. Every random value comes from the supplied [random]
 * instance, which makes deterministic fallback generation possible when Remote Preferences are
 * not available yet.
 */
object VirtualIdentityGenerator {
    private const val FALLBACK_SEED_SALT = "blank-pass-v1"
    private const val HEX = "0123456789abcdef"
    private val secureRandom by lazy { SecureRandom() }

    fun generate(
        packageName: String,
        actualSdk: Int,
        random: Random = secureRandom
    ): IdentityProfile {
        val eligible = DeviceCatalog.eligible(actualSdk)
        require(eligible.isNotEmpty()) { "No device template supports SDK $actualSdk" }

        // Prefer devices from the current Android generation, but keep the whole catalog as a
        // fallback for old devices.
        val preferred = eligible.filter { (_, variants) -> variants.any { it.sdkInt >= actualSdk - 5 } }
        val pool = preferred.ifEmpty { eligible }
        val (template, allVariants) = pool[random.nextInt(pool.size)]

        val recentVariants = allVariants.filter { it.sdkInt >= actualSdk - 5 }
        val variantPool = recentVariants.ifEmpty { allVariants }
        val variant = variantPool[random.nextInt(variantPool.size)]

        val androidId = randomHex(random, 8)
        val installationUuid = randomUuid(random).toString()
        val oaid = randomUuid(random).toString()
        val aaid = randomHex(random, 16)
        val vaid = randomVaid(random)
        val udid = createLuhnImei(template.imeiPrefix, random)
        val serial = createSerial(template.serialPrefix, random)
        val fingerprint = buildFingerprint(template, variant)

        return IdentityProfile(
            templateId = template.id,
            manufacturer = template.manufacturer,
            brand = template.brand,
            model = template.model,
            device = template.device,
            product = template.product,
            board = template.board,
            hardware = template.hardware,
            osRelease = variant.osRelease,
            sdkInt = variant.sdkInt,
            securityPatch = variant.securityPatch,
            buildId = variant.buildId,
            incremental = variant.incremental,
            displayId = variant.displayId,
            bootloader = template.bootloader,
            radio = template.radio,
            host = template.host,
            user = template.user,
            tags = template.tags,
            buildType = template.buildType,
            androidId = androidId,
            installationUuid = installationUuid,
            udid = udid,
            serial = serial,
            oaid = oaid,
            vaid = vaid,
            aaid = aaid,
            fingerprint = fingerprint,
            generatedAt = System.currentTimeMillis()
        )
    }

    /**
     * Stable offline fallback used when the module UI has never written a profile. It uses only
     * the package name and a public salt, never any real device identifier.
     */
    fun generateDeterministic(packageName: String, actualSdk: Int): IdentityProfile {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$packageName|$FALLBACK_SEED_SALT".toByteArray(Charsets.UTF_8))
        val seed = ByteBuffer.wrap(digest, 0, 8).long
        return generate(packageName, actualSdk, Random(seed))
    }

    fun createLuhnImei(prefix: String, random: Random): String {
        require(prefix.length == 8 && prefix.all(Char::isDigit)) { "IMEI prefix must contain 8 digits" }
        val body = buildString(14) {
            append(prefix)
            repeat(6) { append(random.nextInt(10)) }
        }
        return body + luhnCheckDigit(body)
    }

    fun isLuhnValid(number: String): Boolean {
        if (number.length != 15 || number.any { !it.isDigit() }) return false
        val body = number.substring(0, 14)
        return luhnCheckDigit(body) == number.last()
    }

    private fun luhnCheckDigit(body: String): Char {
        var sum = 0
        body.forEachIndexed { index, char ->
            var digit = char.digitToInt()
            if (index % 2 == 1) {
                digit *= 2
                if (digit > 9) digit -= 9
            }
            sum += digit
        }
        return '0' + ((10 - (sum % 10)) % 10)
    }

    private fun buildFingerprint(template: VirtualDeviceTemplate, variant: OsVariant): String =
        "${template.brand}/${template.product}/${template.device}:${variant.osRelease}/" +
            "${variant.buildId}/${variant.incremental}:${template.buildType}/${template.tags}"

    private fun randomHex(random: Random, byteCount: Int): String {
        val bytes = ByteArray(byteCount)
        random.nextBytes(bytes)
        val chars = CharArray(byteCount * 2)
        bytes.forEachIndexed { index, byte ->
            val value = byte.toInt() and 0xff
            chars[index * 2] = HEX[value ushr 4]
            chars[index * 2 + 1] = HEX[value and 0x0f]
        }
        return String(chars)
    }

    private fun randomUuid(random: Random): UUID {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        bytes[6] = ((bytes[6].toInt() and 0x0f) or 0x40).toByte()
        bytes[8] = ((bytes[8].toInt() and 0x3f) or 0x80).toByte()
        val buffer = ByteBuffer.wrap(bytes)
        return UUID(buffer.long, buffer.long)
    }

    private fun randomVaid(random: Random): String {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private fun createSerial(prefix: String, random: Random): String {
        val alphabet = "0123456789ABCDEFGHJKLMNPQRSTUVWXYZ"
        return buildString(prefix.length + 8) {
            append(prefix)
            repeat(8) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
    }
}
