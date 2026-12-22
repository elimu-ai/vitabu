package ai.elimu.vitabu.util

import ai.elimu.model.v2.gson.content.StoryBookGson

/**
 * Sorts the storybooks within each reading level, with the highest known words percentage first.
 * The order of the reading levels is unchanged, as is the order of books with equal percentages.
 */
fun sortByKnownWordsPercentage(
    storyBooks: List<StoryBookGson>,
    getKnownWordsPercentage: (storyBookId: Long) -> Int
): List<StoryBookGson> {
    return storyBooks
        .groupBy { it.readingLevel }
        .values
        .flatMap { booksInLevel ->
            booksInLevel.sortedByDescending { getKnownWordsPercentage(it.id) }
        }
}
