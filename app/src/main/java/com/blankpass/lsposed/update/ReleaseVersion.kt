package com.blankpass.lsposed.update

/** Semantic ordering for GitHub tags, including prereleases and ignored build metadata. */
data class ReleaseVersion(
    val major: Long,
    val minor: Long,
    val patch: Long,
    val prerelease: List<String>
) : Comparable<ReleaseVersion> {
    override fun compareTo(other: ReleaseVersion): Int {
        compareValues(major, other.major).takeIf { it != 0 }?.let { return it }
        compareValues(minor, other.minor).takeIf { it != 0 }?.let { return it }
        compareValues(patch, other.patch).takeIf { it != 0 }?.let { return it }
        if (prerelease.isEmpty() || other.prerelease.isEmpty()) {
            return when {
                prerelease.isEmpty() && other.prerelease.isEmpty() -> 0
                prerelease.isEmpty() -> 1
                else -> -1
            }
        }
        for (index in 0 until minOf(prerelease.size, other.prerelease.size)) {
            val left = prerelease[index]
            val right = other.prerelease[index]
            val leftNumeric = left.all(Char::isDigit)
            val rightNumeric = right.all(Char::isDigit)
            val result = when {
                leftNumeric && rightNumeric -> compareValues(left.length, right.length).takeIf { it != 0 }
                    ?: left.compareTo(right)
                leftNumeric -> -1
                rightNumeric -> 1
                else -> left.compareTo(right)
            }
            if (result != 0) return result
        }
        return prerelease.size.compareTo(other.prerelease.size)
    }

    companion object {
        private val FORMAT = Regex("""[vV]?(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)(?:\.(0|[1-9][0-9]*))?(?:-([0-9A-Za-z-]+(?:\.[0-9A-Za-z-]+)*))?(?:\+[0-9A-Za-z-]+(?:\.[0-9A-Za-z-]+)*)?""")

        fun parse(value: String): ReleaseVersion? {
            val match = FORMAT.matchEntire(value.trim()) ?: return null
            val parts = match.groupValues
            val prerelease = parts[4].takeIf(String::isNotEmpty)?.split('.') ?: emptyList()
            if (prerelease.any { it.length > 1 && it[0] == '0' && it.all(Char::isDigit) }) return null
            return ReleaseVersion(
                parts[1].toLongOrNull() ?: return null,
                parts[2].toLongOrNull() ?: return null,
                parts[3].ifEmpty { "0" }.toLongOrNull() ?: return null,
                prerelease
            )
        }
    }
}
