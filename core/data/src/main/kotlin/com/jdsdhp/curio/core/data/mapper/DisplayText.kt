package com.jdsdhp.curio.core.data.mapper

/**
 * Turns a raw API string into plain display text, or `null` when nothing meaningful is left.
 *
 * Some catalogue texts contain light HTML (`<i>`, `<br>`, entities) and Windows line breaks.
 * This keeps paragraphs, removes tags, decodes entities and tidies whitespace, so the UI never
 * has to render markup. Blank values become `null`: the domain never carries empty strings.
 */
internal fun String?.toDisplayText(): String? {
    if (isNullOrBlank()) return null
    val plain = replace(LINE_ENDING, "\n")
        .replace(LINE_BREAK_TAG, "\n")
        .replace(PARAGRAPH_TAG, "\n\n")
        .replace(ANY_TAG, "")
        .decodeEntities()
    return plain.lineSequence()
        .map { it.replace(HORIZONTAL_SPACE, " ").trim() }
        .joinToString("\n")
        .replace(EXTRA_BLANK_LINES, "\n\n")
        .trim()
        .ifEmpty { null }
}

private val LINE_ENDING = Regex("\r\n?")
private val LINE_BREAK_TAG = Regex("<\\s*br\\s*/?\\s*>", RegexOption.IGNORE_CASE)
private val PARAGRAPH_TAG = Regex("<\\s*/?\\s*p(\\s[^<>]*)?>", RegexOption.IGNORE_CASE)

// Only things shaped like tags, so text such as "a < b" survives.
private val ANY_TAG = Regex("</?[a-zA-Z][^<>]*>")
private val ENTITY = Regex("&(#[0-9]{1,7}|#[xX][0-9a-fA-F]{1,6}|[a-zA-Z]+);")
private val HORIZONTAL_SPACE = Regex("[ \\t\\u00A0]+")
private val EXTRA_BLANK_LINES = Regex("\n{3,}")

private val NAMED_ENTITIES = mapOf(
    "amp" to "&",
    "lt" to "<",
    "gt" to ">",
    "quot" to "\"",
    "apos" to "'",
    "nbsp" to " ",
)

private fun String.decodeEntities(): String = replace(ENTITY) { match ->
    val body = match.groupValues[1]
    val decoded = when {
        body.startsWith("#x", ignoreCase = true) -> body.substring(2).toIntOrNull(16)?.toCodePointString()
        body.startsWith("#") -> body.substring(1).toIntOrNull()?.toCodePointString()
        else -> NAMED_ENTITIES[body.lowercase()]
    }
    decoded ?: match.value
}

private fun Int.toCodePointString(): String? = if (Character.isValidCodePoint(this) && this != 0) {
    String(Character.toChars(this))
} else {
    null
}
