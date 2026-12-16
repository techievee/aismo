package aismo.sms.data

import aismo.sms.domain.mms.ConversionRules
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * How a reply goes out, whatever the thread it is sent from: plain words stay an ordinary SMS, and
 * only the content upgrades the route — an attached picture, a group, or a long text.
 */
class OutgoingRouteTest {
    /** The app's defaults: long texts convert, the usual five-segment trigger, MMS available. */
    private val defaults = ConversionRules(enabled = true, maxSegments = 4, maxChars = null, mmsAvailable = true, maxTextBytes = null)
    private val short = "On my way, see you soon"
    private val long = "x".repeat(1200) // well past four 160-character segments

    @Test fun aPlainReplyStaysAnSms() {
        assertEquals(SendRoute.SMS, OutgoingMessages.routeFor(1, false, short, defaults))
    }

    @Test fun aReplyWithAnAttachmentIsAnMms() {
        assertEquals(SendRoute.MMS, OutgoingMessages.routeFor(1, true, short, defaults))
        assertEquals(SendRoute.MMS, OutgoingMessages.routeFor(1, true, "", defaults))
    }

    @Test fun aLongTextIsConvertedToOneMms() {
        assertEquals(SendRoute.MMS_LONG_TEXT, OutgoingMessages.routeFor(1, false, long, defaults))
    }

    @Test fun aLongTextStaysSmsWhenTheConversionIsSwitchedOff() {
        assertEquals(SendRoute.SMS, OutgoingMessages.routeFor(1, false, long, defaults.copy(enabled = false)))
    }

    @Test fun aCarrierCharacterThresholdAlsoConverts() {
        assertEquals(SendRoute.MMS_LONG_TEXT, OutgoingMessages.routeFor(1, false, "y".repeat(100), defaults.copy(maxChars = 50)))
    }

    @Test fun aGroupAlwaysGoesOutAsMms() {
        assertEquals(SendRoute.MMS, OutgoingMessages.routeFor(2, false, short, defaults))
    }

    @Test fun anAttachmentWinsOverALongText() {
        assertEquals(SendRoute.MMS, OutgoingMessages.routeFor(1, true, long, defaults))
    }
}
