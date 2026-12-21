package ai.elimu.vitabu.util

import ai.elimu.model.v2.gson.content.LetterSoundGson
import ai.elimu.model.v2.gson.content.WordGson
import org.junit.Assert.assertEquals
import org.junit.Test

class ReadingReadinessHelperTest {
    @Test
    fun returnsZeroForNoWords() {
        assertEquals(0, ReadingReadinessHelper.calculate(emptyList(), setOf(1L)))
    }

    @Test
    fun calculatesPercentageForKnownWords() {
        val letterSoundOne = LetterSoundGson().apply { id = 1L }
        val letterSoundTwo = LetterSoundGson().apply { id = 2L }
        val knownWord = WordGson().apply {
            letterSounds = listOf(letterSoundOne, letterSoundTwo)
        }
        val unknownWord = WordGson().apply {
            letterSounds = listOf(letterSoundOne)
        }
        unknownWord.letterSounds = listOf(
            LetterSoundGson().apply { id = 3L }
        )

        val words = listOf(knownWord, unknownWord)

        assertEquals(50, ReadingReadinessHelper.calculate(words, setOf(1L, 2L)))
    }

    @Test
    fun ignoresNullWordsWhenCalculatingPercentage() {
        val knownWord = WordGson().apply {
            letterSounds = listOf(LetterSoundGson().apply { id = 1L })
        }
        val unknownWord = WordGson().apply {
            letterSounds = listOf(LetterSoundGson().apply { id = 2L })
        }

        assertEquals(
            50,
            ReadingReadinessHelper.calculate(
                listOf(knownWord, null, unknownWord),
                setOf(1L)
            )
        )
    }

    @Test
    fun wordWithoutLetterSoundsIsUnknown() {
        val word = WordGson().apply { letterSounds = emptyList() }

        assertEquals(0, ReadingReadinessHelper.calculate(listOf(word), setOf(1L)))
    }

    @Test
    fun allKnownWordsReturnOneHundredPercent() {
        val letterSound = LetterSoundGson().apply { id = 1L }
        val word = WordGson().apply {
            letterSounds = listOf(letterSound)
        }

        assertEquals(100, ReadingReadinessHelper.calculate(listOf(word), setOf(1L)))
    }
}
