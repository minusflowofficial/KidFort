package kidfort.rarestudio.com.util

/**
 * Explicit content detection for the Caption Reader (round 10,
 * item 84). Matches whole words only, so "sex" never matches
 * "Essex" and "adult" never matches "adulting". The list is
 * caption keywords, not page content: the Caption Reader only
 * ever sees on-screen caption text, so this is the reliable
 * signal. Video frames themselves are not analysed on device,
 * so a reel with no caption and no readable text cannot be
 * caught by this check. That limit is stated honestly in the
 * service KDoc and in the Reels screen.
 */
object ExplicitContent {

    val KEYWORDS = listOf(
        "porn", "porno", "xxx", "sex", "sexy", "sexual",
        "nude", "naked", "erotic", "onlyfans", "hentai",
        "camgirl", "escort", "hookup", "stripper", "nsfw",
        "adult", "lust", "seduce", "seductive",
        "threesome", "orgasm"
    )

    private val patterns = KEYWORDS.map { kw ->
        Regex("\\b" + Regex.escape(kw) + "\\b", RegexOption.IGNORE_CASE)
    }

    /** True when the caption contains an explicit keyword as a whole word. */
    fun isExplicit(caption: String): Boolean {
        if (caption.isBlank()) return false
        return patterns.any { it.containsMatchIn(caption) }
    }
}
