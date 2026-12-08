package aismo.sms

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The dialer's "message" button sends `smsto:` URIs, and this is where aismo used to crash: it
 * called [android.net.Uri.getQueryParameter], which throws on *opaque* URIs, and `smsto:+61…` is
 * opaque (its scheme-specific part does not start with `/`). These tests pin down the raw-string
 * parsing that replaced it.
 */
class ParseSmsUriTest {
    @Test fun anOpaqueNumberWithNoQueryGivesTheNumberAndNoBody() {
        val (to, body) = parseSmsUri("smsto:+61411000001", "")
        assertEquals("+61411000001", to)
        assertEquals("", body)
    }

    @Test fun anOpaqueUriWithAQueryPicksOutTheBodyStillEncoded() {
        val (to, body) = parseSmsUri("smsto:+61411000001?body=Hi%20there", "")
        assertEquals("+61411000001", to)
        assertEquals("Hi%20there", body)
    }

    @Test fun aHierarchicalUriLosesItsLeadingSlash() {
        val (to, body) = parseSmsUri("sms:/+61411000001?body=x", "")
        assertEquals("+61411000001", to)
        assertEquals("x", body)
    }

    @Test fun aGroupNumberKeepsAllItsParticipants() {
        val (to, _) = parseSmsUri("mmsto:+61411000001,+61411000002", "")
        assertEquals("+61411000001,+61411000002", to)
    }

    @Test fun aLocalNumberWithoutAPlusSignWorks() {
        val (to, _) = parseSmsUri("smsto:12345", "")
        assertEquals("12345", to)
    }

    @Test fun otherQueryParametersAreSkippedAndTheBodyIsFoundAmongThem() {
        val (to, body) = parseSmsUri("smsto:+61411000001?subject=hello&body=world%21", "")
        assertEquals("+61411000001", to)
        assertEquals("world%21", body)
    }

    @Test fun aQueryWithoutABodyFallsBackToTheSmsBodyExtra() {
        val (_, body) = parseSmsUri("smsto:+61411000001", "draft text")
        assertEquals("draft text", body)
    }

    @Test fun aTrailingFragmentIsDropped() {
        val (to, body) = parseSmsUri("smsto:+61411000001?body=x#frag", "")
        assertEquals("+61411000001", to)
        assertEquals("x", body)
    }

    @Test fun theBodyParameterNameIsCaseInsensitive() {
        val (_, body) = parseSmsUri("smsto:+61411000001?BODY=Hi", "")
        assertEquals("Hi", body)
    }
}
