package ai.elimu.vitabu.util

import ai.elimu.model.v2.enums.ReadingLevel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryBookUnlockingTest {

    @Test
    fun isStoryBookUnlocked_atThreshold_returnsTrue() {
        assertTrue(isStoryBookUnlocked(ReadingLevel.LEVEL1, 50))
        assertTrue(isStoryBookUnlocked(ReadingLevel.LEVEL2, 60))
        assertTrue(isStoryBookUnlocked(ReadingLevel.LEVEL3, 70))
        assertTrue(isStoryBookUnlocked(ReadingLevel.LEVEL4, 80))
    }

    @Test
    fun isStoryBookUnlocked_belowThreshold_returnsFalse() {
        assertFalse(isStoryBookUnlocked(ReadingLevel.LEVEL1, 49))
        assertFalse(isStoryBookUnlocked(ReadingLevel.LEVEL2, 59))
        assertFalse(isStoryBookUnlocked(ReadingLevel.LEVEL3, 69))
        assertFalse(isStoryBookUnlocked(ReadingLevel.LEVEL4, 79))
    }

    @Test
    fun isStoryBookUnlocked_withoutReadingLevel_returnsTrue() {
        assertTrue(isStoryBookUnlocked(null, 0))
    }
}
