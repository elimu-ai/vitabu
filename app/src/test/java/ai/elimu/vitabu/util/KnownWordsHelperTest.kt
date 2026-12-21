package ai.elimu.vitabu.util

import org.junit.Assert.assertEquals
import org.junit.Test

class KnownWordsHelperTest {

    private val recallProbabilities = mapOf(
        1L to 0.95f, // memorized
        2L to 0.80f, // memorized (exactly at the threshold)
        3L to 0.79f, // not yet memorized
        4L to 0.0f // never practiced
    )

    private fun percentage(vararg letterSoundIdsPerWord: List<Long>) =
        KnownWordsHelper.calculateKnownWordsPercentage(
            letterSoundIdsPerWord = letterSoundIdsPerWord.toList(),
            getRecallProbability = { recallProbabilities.getValue(it) }
        )

    @Test
    fun noWords_returnsZero() {
        assertEquals(0, percentage())
    }

    @Test
    fun allLetterSoundsMemorized_wordIsKnown() {
        assertEquals(100, percentage(listOf(1L, 2L)))
    }

    @Test
    fun oneLetterSoundNotMemorized_wordIsNotKnown() {
        assertEquals(0, percentage(listOf(1L, 2L, 3L)))
    }

    @Test
    fun wordWithoutLetterSounds_isNotKnown() {
        assertEquals(0, percentage(emptyList()))
    }

    @Test
    fun mixOfKnownAndUnknownWords() {
        assertEquals(50, percentage(listOf(1L), listOf(2L, 1L), listOf(3L), listOf(4L, 1L)))
    }

    @Test
    fun percentageIsRounded() {
        assertEquals(33, percentage(listOf(1L), listOf(3L), listOf(4L)))
        assertEquals(67, percentage(listOf(1L), listOf(2L), listOf(3L)))
    }
}
