package com.blankpass.lsposed.identity

/**
 * One OS/build combination belonging to a device template.
 */
data class OsVariant(
    val osRelease: String,
    val sdkInt: Int,
    val securityPatch: String,
    val buildId: String,
    val incremental: String,
    val displayId: String
)

/**
 * A real-world-style device template. All build fields in one template are kept consistent with
 * the chosen [OsVariant] so that Build.FINGERPRINT never mixes unrelated values.
 */
data class VirtualDeviceTemplate(
    val id: String,
    val manufacturer: String,
    val brand: String,
    val model: String,
    val device: String,
    val product: String,
    val board: String,
    val hardware: String,
    val bootloader: String,
    val radio: String,
    val host: String,
    val user: String,
    val tags: String,
    val buildType: String,
    val imeiPrefix: String,
    val serialPrefix: String,
    val osVariants: List<OsVariant>
)