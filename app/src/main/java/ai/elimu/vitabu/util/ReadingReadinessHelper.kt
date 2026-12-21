package ai.elimu.vitabu.util

import ai.elimu.analytics.utils.EventProviderUtil
import ai.elimu.model.v2.enums.analytics.ContentType
import ai.elimu.model.v2.enums.content.LiteracySkill
import ai.elimu.model.v2.gson.content.StoryBookChapterGson
import ai.elimu.model.v2.gson.content.WordGson
import android.content.Context
import kotlin.math.roundToInt

object ReadingReadinessHelper {
    const val MASTERY_THRESHOLD = 0.8f

    fun calculate(
        words: List<WordGson?>,
        memorizedLetterSoundIds: Set<Long>
    ): Int {
        val nonNullWords = words.filterNotNull()
        if (nonNullWords.isEmpty()) return 0

        val knownWordCount = nonNullWords.count { word ->
            val letterSoundIds = word.letterSounds
                ?.filterNotNull()
                ?.mapNotNull { it.id }
                .orEmpty()

            letterSoundIds.isNotEmpty() &&
                letterSoundIds.all { it in memorizedLetterSoundIds }
        }

        return ((knownWordCount.toFloat() / nonNullWords.size) * 100).roundToInt()
    }

    fun calculateForChapters(
        chapters: List<StoryBookChapterGson>,
        memorizedLetterSoundIds: Set<Long>
    ): Int {
        val words = chapters.flatMap { chapter ->
            chapter.storyBookParagraphs?.flatMap { paragraph ->
                paragraph.words.orEmpty().filterNotNull()
            }.orEmpty()
        }

        return calculate(words, memorizedLetterSoundIds)
    }

    fun calculate(
        context: Context,
        storyBookId: Long,
        contentProviderApplicationId: String,
        analyticsApplicationId: String
    ): Int {
        val chapters = ai.elimu.content_provider.utils.ContentProviderUtil
            .getStoryBookChapterGsons(
                storyBookId,
                context,
                contentProviderApplicationId
            )

        val letterSoundIds = chapters
            .flatMap { chapter ->
                chapter.storyBookParagraphs?.flatMap { paragraph ->
                    paragraph.words.orEmpty()
                }.orEmpty()
            }
            .filterNotNull()
            .flatMap { word -> word.letterSounds.orEmpty() }
            .filterNotNull()
            .mapNotNull { it.id }
            .distinct()

        val memorizedLetterSoundIds = letterSoundIds.filterTo(mutableSetOf()) { letterSoundId ->
            val events = EventProviderUtil.getLiteracyAssessmentEventGsons(
                LiteracySkill.LETTER_IDENTIFICATION,
                listOf(letterSoundId),
                ContentType.LETTER_SOUND,
                context,
                analyticsApplicationId
            )

            val latestMasteryScore = events.firstOrNull()?.masteryScore
            latestMasteryScore != null && latestMasteryScore >= MASTERY_THRESHOLD
        }

        return calculateForChapters(chapters, memorizedLetterSoundIds)
    }
}
