package ai.elimu.vitabu.ui.storybook

import ai.elimu.common.utils.getParcelableCompat
import ai.elimu.content_provider.utils.ContentProviderUtil
import ai.elimu.model.v2.enums.ReadingLevel
import ai.elimu.model.v2.gson.content.StoryBookChapterGson
import ai.elimu.vitabu.BuildConfig
import ai.elimu.vitabu.R
import ai.elimu.vitabu.databinding.ActivityStorybookBinding
import ai.elimu.vitabu.ui.BookCompletedActivity
import ai.elimu.vitabu.ui.viewpager.ZoomOutPageTransformer
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.viewpager.widget.ViewPager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class StoryBookActivity : AppCompatActivity() {

    private val TAG = javaClass.name
    private lateinit var binding: ActivityStorybookBinding
    private var startReadingTime = SystemClock.elapsedRealtime()
    private val timeSpent by lazy { mutableMapOf<Int, Int>() }

    override fun onCreate(savedInstanceState: Bundle?) {
        Log.i(TAG, "onCreate")
        super.onCreate(savedInstanceState)

        binding = ActivityStorybookBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val storyBookId = intent.getLongExtra(EXTRA_KEY_STORYBOOK_ID, 0)
        Log.i(TAG, "storyBookId: $storyBookId")
        val readingLevel = intent.extras?.getParcelableCompat(
            EXTRA_KEY_STORYBOOK_LEVEL, ReadingLevel::class.java
        )
        val description = intent.getStringExtra(EXTRA_KEY_STORYBOOK_DESCRIPTION) ?: ""
        var storyBookChapters: List<StoryBookChapterGson> = emptyList()

        binding.loadingProgressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                storyBookChapters = withContext(Dispatchers.IO) {
                    // Fetch StoryBookChapters from the elimu.ai Content Provider (see https://github.com/elimu-ai/content-provider)
                    ContentProviderUtil.getStoryBookChapterGsons(
                        storyBookId,
                        applicationContext, BuildConfig.CONTENT_PROVIDER_APPLICATION_ID
                    ).toMutableList().apply {

                        // Add an empty page at the end of this book for the purpose of
                        // analytics tracking
                        add(StoryBookChapterGson())
                    }.toList()
                }

                val chapterPagerAdapter = ChapterPagerAdapter(
                    supportFragmentManager,
                    storyBookChapters,
                    readingLevel ?: ReadingLevel.LEVEL1,
                    description
                )
                binding.viewPager.adapter = chapterPagerAdapter
                updatePageIndicator(binding.viewPager.currentItem, storyBookChapters.size)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load storybook chapters", e)
            } finally {
                binding.loadingProgressBar.visibility = View.GONE
            }
        }

        val zoomOutPageTransformer = ZoomOutPageTransformer()
        binding.viewPager.setPageTransformer(true, zoomOutPageTransformer)
        binding.viewPager.setOnPageChangeListener(object : ViewPager.OnPageChangeListener {

            override fun onPageScrolled(
                position: Int,
                positionOffset: Float,
                positionOffsetPixels: Int
            ) {
            }

            override fun onPageSelected(position: Int) {
                if (position > 1) {
                    val timeSpentOnPage = ((SystemClock.elapsedRealtime() - startReadingTime) / 1000).toInt()

                    // Check if this page has been read. If it's the first time being read, just record
                    // the time.
                    // Otherwise, if we find a record of time spent on this page, and new time spent is
                    // smaller than recorded one, the page is likely being skipped, so we should ignore it
                    if (timeSpentOnPage > timeSpent.getOrDefault(position, -1)) {
                        timeSpent[position] = timeSpentOnPage
                    }
                }

                startReadingTime = SystemClock.elapsedRealtime()
                if (storyBookChapters.isEmpty()) {
                    return
                }
                updatePageIndicator(position, storyBookChapters.size)
                if (position == storyBookChapters.size - 1) {
                    startActivity(Intent(this@StoryBookActivity, BookCompletedActivity::class.java)
                        .apply {
                            putExtra(EXTRA_KEY_STORYBOOK_ID, storyBookId)
                            putIntegerArrayListExtra(
                                EXTRA_KEY_TIME_SPENT, timeSpent.toSortedMap().values.toCollection(ArrayList())
                            )
                        }
                    )
                    finish()
                }
            }

            override fun onPageScrollStateChanged(state: Int) {
            }

        })
    }

    /**
     * Shows the current page number and the total number of pages, e.g. "2 / 5".
     *
     * The first page is the cover, and the last page is an empty page used for analytics tracking.
     * Neither of them is counted, and the indicator is hidden while they are displayed.
     *
     * @param position The position of the current page in the [ViewPager]
     * @param pageCount The number of pages in the [ViewPager], including the cover and the empty last page
     */
    private fun updatePageIndicator(position: Int, pageCount: Int) {
        val storyPageCount = pageCount - 2
        if (position in 1..storyPageCount) {
            binding.pageIndicator.text = getString(R.string.page_indicator, position, storyPageCount)
            binding.pageIndicator.visibility = View.VISIBLE
        } else {
            binding.pageIndicator.visibility = View.GONE
        }
    }

    companion object {
        const val EXTRA_KEY_STORYBOOK_ID: String = "EXTRA_KEY_STORYBOOK_ID"
        const val EXTRA_KEY_STORYBOOK_LEVEL: String = "EXTRA_KEY_STORYBOOK_LEVEL"
        const val EXTRA_KEY_STORYBOOK_DESCRIPTION: String = "EXTRA_KEY_STORYBOOK_DESCRIPTION"
        const val EXTRA_KEY_TIME_SPENT = "extra_key_time_spent"
    }
}
