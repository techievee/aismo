package aismo.sms.data.mms

import aismo.sms.domain.ConversationKeys
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A copy of the user's own sent MMS can come back as an "incoming" message: an MMSC re-delivers a
 * group message to every member, and some networks return a delivery echo. Such a copy is recognised
 * by its sender being one of the user's own numbers, and must never be indexed as received mail.
 */
class MmsEchoTest {
    private val own = setOf(ConversationKeys.of("0411000001"))

    // The Mms provider box values: 1 = inbox, 2 = outbox, 3 = sent.
    private fun row(box: Int, from: String?) = StoredMms(
        rawId = 1, threadId = 0, box = box, dateMs = 0, read = false, subId = -1,
        messageType = 0, subject = null, contentLocation = null, transactionId = null,
        sizeBytes = 0, expirySeconds = null, from = from, to = listOf("+61412000002"), cc = emptyList(),
    )

    @Test fun anInboxRowSentByOneOfMyOwnNumbersIsAnEcho() {
        assertTrue(row(1, "+61411000001").isOwnEcho(own))
    }

    @Test fun spellingVariantsOfMyNumberStillMatch() {
        assertTrue(row(1, "+61 411 000 001").isOwnEcho(own))
        assertTrue(row(1, "0061411000001").isOwnEcho(own))
    }

    @Test fun anInboxRowFromSomeoneElseIsNotAnEcho() {
        assertFalse(row(1, "+61412000002").isOwnEcho(own))
    }

    @Test fun anInboxRowWithoutASenderIsNotAnEcho() {
        assertFalse(row(1, null).isOwnEcho(own))
    }

    @Test fun rowsTheUserSentThemselvesAreNeverEchoes() {
        // An outbox or sent row may carry one of the user's own numbers as its sender; it is outgoing mail, not an echo.
        assertFalse(row(2, "+61411000001").isOwnEcho(own))
        assertFalse(row(3, "+61411000001").isOwnEcho(own))
    }
}
