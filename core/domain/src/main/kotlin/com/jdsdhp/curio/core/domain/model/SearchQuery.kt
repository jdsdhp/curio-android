package com.jdsdhp.curio.core.domain.model

/**
 * A validated, normalised search query: the single home of query normalisation.
 *
 * Instances only come from [from], so every [SearchQuery] is non-blank, trimmed and has its inner
 * whitespace collapsed to single spaces. Two inputs that differ only in spacing are therefore
 * equal, and inputs that also differ in case share the same [cacheKey].
 */
@JvmInline
value class SearchQuery private constructor(
    /** The normalised text, with the user's casing preserved; this is what is sent to the API. */
    val text: String,
) {
    /**
     * Case-insensitive identity of the query, for keying cached results: "Dragon Robe" and
     * "dragon  robe" map to the same key, because the collection search ignores case.
     */
    val cacheKey: String get() = text.lowercase()

    /** Factory for [SearchQuery]. */
    companion object {
        // Control whitespace plus every Unicode space separator, such as a pasted non-breaking
        // space: the same set Kotlin's `trim()` removes at the ends.
        private val WHITESPACE = Regex("[\\s\\p{Z}]+")

        /** Normalises [raw] into a query, or returns `null` when it has nothing to search for (blank). */
        fun from(raw: String): SearchQuery? {
            val normalised = raw.trim().replace(WHITESPACE, " ")
            return if (normalised.isEmpty()) null else SearchQuery(normalised)
        }
    }
}
