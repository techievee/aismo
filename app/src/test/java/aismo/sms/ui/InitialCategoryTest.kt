package aismo.sms.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * What the inbox opens with on every start of the app: a notification's request beats the user's default category,
 * and a locked one resolves to All, so its messages stay hidden until the user unlocks it from the bar.
 */
class InitialCategoryTest {
    private val unlocked: (String) -> Boolean = { false }
    private val onlyFinanceLocked: (String) -> Boolean = { it == "finance" }

    @Test fun noRequestAndNoDefaultOpensAll() {
        assertNull(initialCategory(null, "", unlocked))
    }

    @Test fun noRequestOpensTheDefault() {
        assertEquals("finance", initialCategory(null, "finance", unlocked))
    }

    @Test fun aRequestBeatsTheDefault() {
        assertEquals("spam", initialCategory("spam", "finance", unlocked))
    }

    @Test fun aLockedRequestFallsBackToAllNotToTheDefault() {
        assertNull(initialCategory("finance", "personal", onlyFinanceLocked))
    }

    @Test fun aLockedDefaultFallsBackToAll() {
        assertNull(initialCategory(null, "finance", onlyFinanceLocked))
    }

    @Test fun anUnlockedDefaultStaysWhenOtherCategoriesAreLocked() {
        assertEquals("personal", initialCategory(null, "personal", onlyFinanceLocked))
    }
}
