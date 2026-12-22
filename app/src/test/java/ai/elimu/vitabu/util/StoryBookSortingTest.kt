package ai.elimu.vitabu.util

import ai.elimu.model.v2.enums.ReadingLevel
import ai.elimu.model.v2.gson.content.StoryBookGson
import org.junit.Assert.assertEquals
import org.junit.Test

class StoryBookSortingTest {

    private fun storyBook(id: Long, level: ReadingLevel?) = StoryBookGson().apply {
        this.id = id
        readingLevel = level
    }

    @Test
    fun sortsWithinEachReadingLevel() {
        val storyBooks = listOf(
            storyBook(1, ReadingLevel.LEVEL1),
            storyBook(2, ReadingLevel.LEVEL1),
            storyBook(3, ReadingLevel.LEVEL2),
            storyBook(4, ReadingLevel.LEVEL2)
        )
        val percentages = mapOf(1L to 10, 2L to 50, 3L to 80, 4L to 90)

        val sorted = sortByKnownWordsPercentage(storyBooks) { percentages.getValue(it) }

        assertEquals(listOf(2L, 1L, 4L, 3L), sorted.map { it.id })
    }

    @Test
    fun keepsOrderOfEqualPercentages() {
        val storyBooks = listOf(storyBook(2, null), storyBook(1, null), storyBook(3, null))

        val sorted = sortByKnownWordsPercentage(storyBooks) { 0 }

        assertEquals(listOf(2L, 1L, 3L), sorted.map { it.id })
    }
}
