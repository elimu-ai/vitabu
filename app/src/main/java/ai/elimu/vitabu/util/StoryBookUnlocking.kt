package ai.elimu.vitabu.util

import ai.elimu.model.v2.enums.ReadingLevel

/**
 * Returns `true` if the student knows enough of the words in a storybook to be able to read it.
 * The more advanced the reading level, the higher the required percentage of known words.
 * A storybook without a reading level is never locked.
 */
fun isStoryBookUnlocked(readingLevel: ReadingLevel?, knownWordsPercentage: Int): Boolean {
    val requiredPercentage = when (readingLevel) {
        ReadingLevel.LEVEL1 -> 50
        ReadingLevel.LEVEL2 -> 60
        ReadingLevel.LEVEL3 -> 70
        ReadingLevel.LEVEL4 -> 80
        null -> 0
    }
    return knownWordsPercentage >= requiredPercentage
}
