package aismo.sms.domain.reaction

/**
 * Quick reactions to a message: the emojis the user can apply by long-pressing, and the recognition
 * of the other side's reactions. When the other person likes or hearts a message, the reply arrives
 * as a small message of its own — either the bare emoji, or the emoji (or a word like "Liked")
 * together with a quote of the message it reacts to. [tokenOf] and [quotedOf] recognise these forms
 * so the app can attach the emoji to the original message instead of showing another bubble.
 */
object Reaction {
    /** The quick-reaction emojis offered in the long-press bar. */
    val EMOJI = listOf("👍", "❤️", "😂", "😮", "😢", "👏")

    /** Word forms seen on the wire, mapped onto the same emojis. */
    private val WORDS = mapOf(
        "like" to "👍", "liked" to "👍",
        "heart" to "❤️", "love" to "❤️",
        "lol" to "😂", "haha" to "😂",
        "wow" to "😮",
        "sad" to "😢",
        "clap" to "👏",
    )

    /** The emoji when the whole body is a reaction token (a bare "❤️", or "Liked"); null otherwise. */
    fun tokenOf(body: String): String? {
        val t = unquote(body)
        EMOJI.firstOrNull { it == t }?.let { return it }
        return WORDS[t.lowercase()]
    }

    /**
     * The reaction emoji and the quoted message it reacts to, when the body is a token followed by
     * a quote, a word like "Liked:" followed by a quote, or a quote followed by a token; null
     * otherwise. The quote comes back with its wrapping marks removed.
     */
    fun quotedOf(body: String): Pair<String, String>? {
        val t = body.trim()
        for (candidate in EMOJI + WORDS.values) {
            if (t.startsWith(candidate)) {
                val rest = t.removePrefix(candidate).trimStart(':', ' ', '—', ' ')
                if (rest.isNotEmpty()) return candidate to unquote(rest)
            }
        }
        for ((word, emoji) in WORDS) {
            if (t.lowercase().startsWith("$word:")) {
                val rest = t.substring(word.length + 1).trim()
                if (rest.isNotEmpty()) return emoji to unquote(rest)
            }
        }
        for (candidate in EMOJI + WORDS.values) {
            if (t.endsWith(candidate)) {
                val head = t.removeSuffix(candidate).trimEnd(':', ' ', '—', ' ')
                if (head.isNotEmpty()) return candidate to unquote(head)
            }
        }
        return null
    }

    /** Strips the quote marks a client wraps around a quoted message. */
    private fun unquote(s: String): String = s.trim().trim('"', '“', '”', '«', '»').trim()
}
