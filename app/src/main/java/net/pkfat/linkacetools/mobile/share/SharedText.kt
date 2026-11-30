/*
 * LinkAce Tools: Mobile Browser
 * A production of The Ministry of Digital Affairs
 */
package net.pkfat.linkacetools.mobile.share

/**
 * Apps share links in all sorts of shapes: a bare URL, "Title https://…",
 * "Check this out: https://… via @someone". This pulls out the URL and uses
 * the leftover text (or the share's subject) as a title guess.
 */
object SharedText {
    data class Parsed(val url: String, val title: String)

    private val URL_REGEX = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)

    fun parse(text: String?, subject: String?): Parsed {
        val raw = text.orEmpty().trim()
        val match = URL_REGEX.find(raw)
        val url = match?.value?.let(::trimTrailingPunctuation) ?: raw

        val leftover = if (match != null) {
            raw.removeRange(match.range).trim().trim('-', '–', '—', '|', ':', '·').trim()
        } else {
            ""
        }
        val title = subject?.trim()?.takeIf { it.isNotEmpty() && it != url } ?: leftover
        return Parsed(url, title)
    }

    // A URL at the end of a sentence picks up the full stop. Only strip a
    // closing bracket if it isn't part of the URL, e.g. Wikipedia's "(film)".
    private fun trimTrailingPunctuation(url: String): String {
        var result = url.trimEnd('.', ',', '!', '?', ';', ':', '"', '\'')
        while (result.endsWith(')') && result.count { it == ')' } > result.count { it == '(' }) {
            result = result.dropLast(1)
        }
        while (result.endsWith(']') && result.count { it == ']' } > result.count { it == '[' }) {
            result = result.dropLast(1)
        }
        return result
    }
}
