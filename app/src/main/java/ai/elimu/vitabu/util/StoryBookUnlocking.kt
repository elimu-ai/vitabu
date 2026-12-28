package ai.elimu.vitabu.util

import ai.elimu.model.v2.enums.ReadingLevel

/**
 * The percentage of known words required for unlocking a storybook. The more advanced the reading
 * level, the higher the percentage. A storybook without a reading level requires none.
 */
fun getRequiredKnownWordsPercentage(readingLevel: ReadingLevel?): Int {
    return when (readingLevel) {
        ReadingLevel.LEVEL1 -> 50
        ReadingLevel.LEVEL2 -> 60
        ReadingLevel.LEVEL3 -> 70
        ReadingLevel.LEVEL4 -> 80
        null -> 0
    }
}

/** Returns `true` if the student knows enough of the words in a storybook to be able to read it */
fun isStoryBookUnlocked(readingLevel: ReadingLevel?, knownWordsPercentage: Int): Boolean {
    return knownWordsPercentage >= getRequiredKnownWordsPercentage(readingLevel)
}
