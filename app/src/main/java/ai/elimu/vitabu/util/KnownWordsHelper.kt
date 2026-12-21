package ai.elimu.vitabu.util

import ai.elimu.analytics.utils.EventProviderUtil
import ai.elimu.content_provider.utils.ContentProviderUtil
import ai.elimu.model.v2.enums.analytics.ContentType
import ai.elimu.model.v2.enums.content.LiteracySkill
import ai.elimu.model.v2.srs.SpacedRepetitionHelper
import ai.elimu.vitabu.BuildConfig
import android.content.Context
import android.util.Log
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * Calculates the percentage of words in a storybook that the student is able to read, based on
 * the student's memorization of the LetterSounds in each word.
 *
 * A word is considered known if the student has memorized all of its LetterSounds, i.e. if the
 * recall probability of every LetterSound is at least [MASTERY_THRESHOLD].
 *
 * Results are cached per instance (a LetterSound is shared by many words, and a word by many
 * storybooks), so use a new instance each time the student's memorization might have changed.
 * It is safe to call [getKnownWordsPercentage] from multiple threads.
 */
class KnownWordsHelper(private val context: Context) {

    /** The IDs of each Word's LetterSounds. */
    private val letterSoundIdsByWordId = ConcurrentHashMap<Long, List<Long>>()

    /** The recall probability (0.0..1.0) of each LetterSound. */
    private val recallProbabilityByLetterSoundId = ConcurrentHashMap<Long, Float>()

    /**
     * Returns the percentage (0..100) of the words in the given storybook that are known.
     *
     * Blocking, so it must not be called from the main thread.
     */
    fun getKnownWordsPercentage(storyBookId: Long): Int {
        Log.i(TAG, "getKnownWordsPercentage, storyBookId: $storyBookId")

        // Words that could not be matched with a Word entity are represented by null
        val wordIds = ContentProviderUtil.getStoryBookChapterGsons(
            storyBookId,
            context,
            BuildConfig.CONTENT_PROVIDER_APPLICATION_ID
        )
            .flatMap { it.storyBookParagraphs.orEmpty() }
            .flatMap { it.words.orEmpty() }
            .filterNotNull()
            .map { it.id }
            .distinct()
        Log.i(TAG, "wordIds.size: ${wordIds.size}")

        val knownWordsPercentage = calculateKnownWordsPercentage(
            letterSoundIdsPerWord = wordIds.map { getLetterSoundIds(it) },
            getRecallProbability = { getRecallProbability(it) }
        )
        Log.i(TAG, "knownWordsPercentage: $knownWordsPercentage")
        return knownWordsPercentage
    }

    /**
     * The LetterSounds are fetched separately, since they are not set on the WordGsons returned
     * from the Content Provider by default.
     */
    private fun getLetterSoundIds(wordId: Long): List<Long> {
        return letterSoundIdsByWordId.getOrPut(wordId) {
            ContentProviderUtil.getLetterSoundGsons(
                wordId,
                context,
                BuildConfig.CONTENT_PROVIDER_APPLICATION_ID
            ).map { it.id }
        }
    }

    private fun getRecallProbability(letterSoundId: Long): Float {
        return recallProbabilityByLetterSoundId.getOrPut(letterSoundId) {
            // Without the Analytics app, nothing has been memorized. This also avoids
            // `EventProviderUtil` showing a Toast, which crashes when called from a background thread.
            val isAnalyticsInstalled = context.packageManager.resolveContentProvider(
                "${BuildConfig.ANALYTICS_APPLICATION_ID}.provider.literacy_assessment_event_provider",
                0
            ) != null
            if (!isAnalyticsInstalled) {
                Log.w(TAG, "The Analytics app is not installed")
                return@getOrPut 0f
            }

            // The events are returned with the most recent ones first, which is what
            // `SpacedRepetitionHelper` expects
            val assessmentEventGsons = EventProviderUtil.getLiteracyAssessmentEventGsons(
                literacySkill = LiteracySkill.LETTER_IDENTIFICATION,
                contentIds = listOf(letterSoundId),
                contentType = ContentType.LETTER_SOUND,
                context = context,
                analyticsApplicationId = BuildConfig.ANALYTICS_APPLICATION_ID
            )
            SpacedRepetitionHelper.getRecallProbability(assessmentEventGsons, Calendar.getInstance())
        }
    }

    companion object {
        private const val TAG = "KnownWordsHelper"

        /** LetterSounds with a recall probability at or above this value are considered memorized. */
        const val MASTERY_THRESHOLD = 0.80f

        /**
         * Returns the percentage (0..100) of words that are known.
         *
         * A word is known if all of its LetterSounds are memorized. A word without any
         * LetterSounds cannot be decoded by the student, so it is never considered known.
         *
         * @param letterSoundIdsPerWord The IDs of the LetterSounds of each word.
         * @param getRecallProbability Returns the recall probability (0.0..1.0) of a LetterSound.
         */
        fun calculateKnownWordsPercentage(
            letterSoundIdsPerWord: Collection<List<Long>>,
            getRecallProbability: (letterSoundId: Long) -> Float
        ): Int {
            if (letterSoundIdsPerWord.isEmpty()) {
                return 0
            }
            val knownWordsCount = letterSoundIdsPerWord.count { letterSoundIds ->
                letterSoundIds.isNotEmpty() && letterSoundIds.all {
                    getRecallProbability(it) >= MASTERY_THRESHOLD
                }
            }
            return (knownWordsCount * 100f / letterSoundIdsPerWord.size).roundToInt()
        }
    }
}
