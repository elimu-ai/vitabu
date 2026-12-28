package ai.elimu.vitabu.ui

import ai.elimu.vitabu.R
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import androidx.appcompat.content.res.AppCompatResources
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val STAR_COUNT = 8

/**
 * Animates a small burst of stars from the center of the [anchor]. The stars are drawn on top of
 * the [container], so that they are not clipped by the views in between.
 */
fun burstStars(container: ViewGroup, anchor: View) {
    val anchorBounds = Rect()
    anchor.getDrawingRect(anchorBounds)
    container.offsetDescendantRectToMyCoords(anchor, anchorBounds)

    val stars = List(STAR_COUNT) {
        AppCompatResources.getDrawable(container.context, R.drawable.ic_star)!!.mutate()
    }
    stars.forEach { container.overlay.add(it) }

    val radius = 28 * container.resources.displayMetrics.density
    ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 700
        interpolator = DecelerateInterpolator()
        addUpdateListener { animator ->
            val fraction = animator.animatedValue as Float
            stars.forEachIndexed { index, star ->
                val angle = 2 * Math.PI * index / STAR_COUNT
                val x = anchorBounds.centerX() + (cos(angle) * radius * fraction).roundToInt()
                val y = anchorBounds.centerY() + (sin(angle) * radius * fraction).roundToInt()
                val halfSize = star.intrinsicWidth / 2
                star.setBounds(x - halfSize, y - halfSize, x + halfSize, y + halfSize)
                star.alpha = (255 * (1 - fraction)).roundToInt()
            }
        }
        addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                stars.forEach { container.overlay.remove(it) }
            }
        })
        start()
    }
}
