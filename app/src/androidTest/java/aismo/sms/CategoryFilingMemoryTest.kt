package aismo.sms

import android.app.role.RoleManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import aismo.sms.domain.ConversationKeys
import aismo.sms.domain.SmsCategory

/**
 * A category the user files a sender under outlives the thread's last message: the emptied conversation
 * is kept (hidden) so the sender's next message lands back in the chosen category, refiling moves the
 * filing, and unfiling drops it with the thread.
 */
@RunWith(AndroidJUnit4::class)
class CategoryFilingMemoryTest {
    private val app get() = ApplicationProvider.getApplicationContext<AismoApp>()
    private val c get() = app.container
    private val friend = "+61411000001"
    private val key = ConversationKeys.of(friend)

    @Before fun setUp() {
        assumeTrue("needs the default SMS role", app.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_SMS))
        runBlocking {
            c.db.conversations().allKeys().forEach { c.repository.deleteConversation(it) }
            c.db.conversations().clear() // a filed conversation keeps an empty row; drop the remnants too
            c.db.config().allRules().forEach { c.db.config().deleteRule(it.id) }
            c.provider.delete(c.provider.allIds().orEmpty())
            c.repository.syncRecent()
        }
    }

    @After fun tearDown() = runBlocking {
        c.db.conversations().allKeys().forEach { c.repository.deleteConversation(it) }
        c.db.conversations().clear()
        c.db.config().allRules().forEach { c.db.config().deleteRule(it.id) }
        c.provider.delete(c.provider.allIds().orEmpty())
        c.repository.syncRecent()
        Unit
    }

    private suspend fun receive(address: String, body: String) {
        val now = System.currentTimeMillis()
        c.provider.insertIncoming(address, body, now, now, -1)
        c.repository.syncNew()
    }

    @Test fun aFilingSurvivesTheThreadBeingDeleted() = runBlocking {
        receive(friend, "Are we still on for lunch?")
        assertEquals(SmsCategory.PERSONAL.key, c.db.conversations().get(key)?.category)

        c.repository.setConversationCategory(key, SmsCategory.FINANCE.key)
        assertEquals(SmsCategory.FINANCE.key, c.db.conversations().get(key)?.category)
        assertTrue(c.db.conversations().get(key)?.categoryLocked == true)

        c.repository.deleteConversation(key)
        assertEquals("the filing is kept, with no messages", SmsCategory.FINANCE.key, c.db.conversations().get(key)?.category)
        assertEquals(0, c.db.messages().countIn(key))
        assertFalse("the emptied thread is out of the list", c.db.conversations().observeAll().first().any { it.key == key })

        receive(friend, "Are we still on for lunch?")
        assertEquals(SmsCategory.FINANCE.key, c.db.conversations().get(key)?.category)
        assertTrue(c.db.conversations().observeByCategory(SmsCategory.FINANCE.key).first().any { it.key == key })
    }

    @Test fun refilingMovesTheFiling() = runBlocking {
        receive(friend, "Are we still on for lunch?")
        c.repository.setConversationCategory(key, SmsCategory.FINANCE.key)
        c.repository.setConversationCategory(key, SmsCategory.BILL.key)
        assertEquals(SmsCategory.BILL.key, c.db.conversations().get(key)?.category)

        c.repository.deleteConversation(key)
        receive(friend, "Are we still on for lunch?")
        assertEquals(SmsCategory.BILL.key, c.db.conversations().get(key)?.category)
    }

    @Test fun unfilingForgetsTheMemory() = runBlocking {
        receive(friend, "Are we still on for lunch?")
        c.repository.setConversationCategory(key, SmsCategory.FINANCE.key)

        c.repository.unlockConversationCategory(key)
        assertFalse(c.db.conversations().get(key)?.categoryLocked == true)

        c.repository.deleteConversation(key)
        assertNull("an unfilled thread is dropped with its last message", c.db.conversations().get(key))

        receive(friend, "Are we still on for lunch?")
        assertEquals("the parser decides again", SmsCategory.PERSONAL.key, c.db.conversations().get(key)?.category)
    }

    @Test fun aFilingUnderOtherKeepsTheThreadOutOfSpam() = runBlocking {
        receive(friend, "Are we still on for lunch?")
        c.repository.setConversationCategory(key, SmsCategory.OTHER.key) // the "Not spam" action files under Other
        c.repository.deleteConversation(key)
        receive(friend, "Are we still on for lunch?")
        assertEquals(SmsCategory.OTHER.key, c.db.conversations().get(key)?.category)
        assertEquals(SmsCategory.PERSONAL.key, c.db.messages().newestIn(key)?.category) // the message itself is parsed as usual
    }
}
