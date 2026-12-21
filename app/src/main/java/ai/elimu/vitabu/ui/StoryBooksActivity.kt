package ai.elimu.vitabu.ui

import ai.elimu.analytics.utils.LearningEventUtil
import ai.elimu.common.utils.ui.setLightStatusBar
import ai.elimu.common.utils.ui.setStatusBarColorCompat
import ai.elimu.content_provider.utils.ContentProviderUtil
import ai.elimu.model.v2.enums.ReadingLevel
import ai.elimu.model.v2.enums.analytics.LearningEventType
import ai.elimu.model.v2.enums.content.LiteracySkill
import ai.elimu.model.v2.gson.content.StoryBookGson
import ai.elimu.vitabu.BuildConfig
import ai.elimu.vitabu.R
import ai.elimu.vitabu.databinding.ActivityStorybooksBinding
import ai.elimu.vitabu.databinding.ActivityStorybooksCoverViewBinding
import ai.elimu.vitabu.ui.storybook.StoryBookActivity
import ai.elimu.vitabu.util.KnownWordsHelper
import ai.elimu.vitabu.util.SingleClickListener
import ai.elimu.vitabu.util.readImageBytes
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.GridLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

class StoryBooksActivity : AppCompatActivity() {

    private var storyBooks: List<StoryBookGson> = mutableListOf()

    private val TAG: String = StoryBooksActivity::class.java.name
    private lateinit var binding: ActivityStorybooksBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        Log.i(TAG, "onCreate")
        super.onCreate(savedInstanceState)

        binding = ActivityStorybooksBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Fetch StoryBooks from the elimu.ai Content Provider (see https://github.com/elimu-ai/content-provider)
        storyBooks = ContentProviderUtil.getAllStoryBookGsons(
            applicationContext,
            BuildConfig.CONTENT_PROVIDER_APPLICATION_ID
        )
        Log.i(TAG, "storyBooks.size(): " + storyBooks.size)
        window.apply {
            setLightStatusBar()
            setStatusBarColorCompat(R.color.colorPrimaryDark)
        }
    }

    override fun onStart() {
        Log.i(TAG, "onStart")
        super.onStart()

        // Reset the state of the GridLayout
        binding.storybooksProgressBar.visibility = View.VISIBLE
        binding.storyBooksGridLayout.visibility = View.GONE
        binding.storyBooksGridLayout.removeAllViews()

        // New instance each time, so that the student's latest progress is reflected
        val knownWordsHelper = KnownWordsHelper(applicationContext)

        CoroutineScope(Dispatchers.IO).launch {
            var storyBook: StoryBookGson
            var readingLevel: ReadingLevel?

            // The known words percentages are calculated after all the covers have been presented
            val knownWordsProgressBars = mutableListOf<Pair<Long, ProgressBar>>()

            // Create a View for each StoryBook in the list
            for (index in storyBooks.indices) {
                storyBook = storyBooks[index]
                readingLevel = storyBook.readingLevel

                Log.i(TAG, "storyBook.getId(): " + storyBook.id)
                Log.i(TAG, "storyBook.getTitle(): \"" + storyBook.title + "\"")
                Log.i(TAG, "storyBook.getDescription(): \"" + storyBook.description + "\"")

                if (index == 0 || readingLevel != storyBooks[index - 1].readingLevel) {
                    val levelLayout = LayoutInflater.from(this@StoryBooksActivity).inflate(
                        R.layout.activity_storybooks_level,
                        binding.storyBooksGridLayout,
                        false
                    )

                    val layoutParams = GridLayout.LayoutParams()
                    layoutParams.columnSpec = GridLayout.spec(
                        0,
                        resources.getInteger(R.integer.gridlayout_column_count)
                    )
                    levelLayout.layoutParams = layoutParams

                    val levelTextView = levelLayout.findViewById<TextView>(R.id.levelName)
                    if (readingLevel == null) {
                        levelTextView.visibility = View.GONE
                    } else {
                        levelTextView.text =
                            String.format(
                                resources.getString(R.string.level),
                                readingLevel.ordinal + 1
                            )
                    }

                    withContext(Dispatchers.Main) {
                        binding.storyBooksGridLayout.addView(levelLayout)
                        if (binding.storyBooksGridLayout.childCount == storyBooks.size) {
                            binding.storybooksProgressBar.visibility = View.GONE
                            binding.storyBooksGridLayout.visibility = View.VISIBLE
                        }
                    }
                }

                val storyBookViewBinding = ActivityStorybooksCoverViewBinding.inflate(layoutInflater, binding.storyBooksGridLayout, false)

                // Fetch Image from the elimu.ai Content Provider (see https://github.com/elimu-ai/content-provider)
                Log.i(TAG,
                    "storyBook.getCoverImage(): " + storyBook.coverImage
                            + ". Id: " + storyBook.coverImage.id)
                val coverImage = ContentProviderUtil.getImageGson(
                    storyBook.coverImage.id,
                    applicationContext, BuildConfig.CONTENT_PROVIDER_APPLICATION_ID
                )

                if (coverImage != null) {
                    val coverImageView = storyBookViewBinding.coverImageView
                    CoroutineScope(Dispatchers.IO).launch {
                        readImageBytes(coverImage.id)?.let { bytes ->
                            withContext(Dispatchers.Main) {
                                Glide.with(this@StoryBooksActivity).load(bytes)
                                    .into(coverImageView)
                            }
                        }
                    }
                } else {
                    Log.w(TAG, "coverImage is null. Id: " + storyBook.coverImage.id)
                }

                val coverTitleTextView = storyBookViewBinding.coverTitleTextView
                coverTitleTextView.text = storyBook.title

                knownWordsProgressBars.add(storyBook.id to storyBookViewBinding.knownWordsProgressBar)

                val finalStoryBook = storyBook
                storyBookViewBinding.root.setOnClickListener(object : SingleClickListener() {
                    override fun onSingleClick(v: View?) {
                        Log.i(TAG, "onClick")

                        Log.i(TAG, "storyBook.getId(): " + finalStoryBook.id)
                        Log.i(TAG, "storyBook.getTitle(): " + finalStoryBook.title)
                        Log.i(TAG,
                            "storyBook.getDescription(): " + finalStoryBook.description)

                        LearningEventUtil.reportLiteracyLearningEvent(
                            literacySkill = LiteracySkill.ORAL_READING_FLUENCY,
                            additionalData = JSONObject().apply {
                                put("storybook_id", finalStoryBook.id)
                                put("event_type", LearningEventType.STORYBOOK_OPENED)
                            },
                            context = applicationContext,
                            analyticsApplicationId = BuildConfig.ANALYTICS_APPLICATION_ID
                        )

                        val intent = Intent(applicationContext, StoryBookActivity::class.java)
                        intent.putExtra(
                            StoryBookActivity.EXTRA_KEY_STORYBOOK_ID,
                            finalStoryBook.id
                        )
                        intent.putExtra(
                            StoryBookActivity.EXTRA_KEY_STORYBOOK_LEVEL,
                            finalStoryBook.readingLevel
                        )
                        intent.putExtra(
                            StoryBookActivity.EXTRA_KEY_STORYBOOK_DESCRIPTION,
                            finalStoryBook.description
                        )
                        startActivity(intent)
                    }
                })

                withContext(Dispatchers.Main) {
                    binding.storyBooksGridLayout.addView(storyBookViewBinding.root)
                    if (binding.storyBooksGridLayout.childCount == storyBooks.size) {
                        binding.storybooksProgressBar.visibility = View.GONE
                        binding.storyBooksGridLayout.visibility = View.VISIBLE
                    }
                }
            }

            // Now that the books have been presented, load the words (one book at a time, so that
            // the Content Provider is not flooded, and so that cached results can be reused)
            for ((storyBookId, knownWordsProgressBar) in knownWordsProgressBars) {
                val knownWordsPercentage = knownWordsHelper.getKnownWordsPercentage(storyBookId)
                withContext(Dispatchers.Main) {
                    // Animate from 0% to the calculated percentage
                    ObjectAnimator.ofInt(knownWordsProgressBar, "progress", 0, knownWordsPercentage).apply {
                        duration = 800
                        interpolator = DecelerateInterpolator()
                        start()
                    }
                }
            }
        }
    }
}
