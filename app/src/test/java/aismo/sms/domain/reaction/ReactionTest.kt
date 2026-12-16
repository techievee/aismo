package aismo.sms.domain.reaction

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReactionTest {
    @Test fun aBareEmojiIsAToken() {
        assertEquals("❤️", Reaction.tokenOf("❤️"))
        assertEquals("👍", Reaction.tokenOf("  👍  "))
        assertEquals("😂", Reaction.tokenOf("😂"))
    }

    @Test fun wordFormsAreTokens() {
        assertEquals("👍", Reaction.tokenOf("Liked"))
        assertEquals("👍", Reaction.tokenOf("liked"))
        assertEquals("❤️", Reaction.tokenOf("Heart"))
        assertEquals("😂", Reaction.tokenOf("LOL"))
    }

    @Test fun ordinaryTextIsNotAToken() {
        assertNull(Reaction.tokenOf("Like it?"))
        assertNull(Reaction.tokenOf("I liked the photo"))
        assertNull(Reaction.tokenOf("Hello"))
        assertNull(Reaction.tokenOf(""))
    }

    @Test fun anEmojiFollowedByTheQuotedMessageIsSplit() {
        assertEquals("👍" to "Nice picture", Reaction.quotedOf("👍 Nice picture"))
        assertEquals("❤️" to "Nice picture", Reaction.quotedOf("❤️: Nice picture"))
        assertEquals("😂" to "Nice picture", Reaction.quotedOf("😂 “Nice picture”"))
    }

    @Test fun aWordFollowedByTheQuotedMessageIsSplit() {
        assertEquals("👍" to "Nice picture", Reaction.quotedOf("Liked: Nice picture"))
        assertEquals("❤️" to "Nice picture", Reaction.quotedOf("Heart: “Nice picture”"))
    }

    @Test fun aQuoteFollowedByAnEmojiIsSplit() {
        assertEquals("❤️" to "Nice picture", Reaction.quotedOf("“Nice picture” ❤️"))
        assertEquals("👍" to "Nice picture", Reaction.quotedOf("Nice picture 👍"))
    }

    @Test fun aPlainQuotedMessageIsNotASplit() {
        // No reaction token anywhere: a quoted reply is an ordinary message.
        assertNull(Reaction.quotedOf("“Nice picture”"))
        assertNull(Reaction.quotedOf("Reply: thanks for the help"))
        assertNull(Reaction.quotedOf("Nice picture and a long explanation follows here"))
    }
}
