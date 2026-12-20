package eu.kanade.tachiyomi.ui.main

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlin.math.abs

/** Let Material handle taps, long presses and accessibility. Take over only a horizontal drag. */
class OboroTabBar(context: Context, attrs: AttributeSet?) : BottomNavigationView(context, attrs) {
    init {
        setItemActiveIndicatorEnabled(false)
    }

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val inset = 4f * resources.displayMetrics.density
    private val bounds = Rect()
    private val lens = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x24FFFFFF }
    private var downX = 0f
    private var downY = 0f
    private var tracking = false
    private var dragging = false
    private var center = Float.NaN
    private var destination = Float.NaN
    private var slide: ValueAnimator? = null

    private fun itemCenter(item: View): Float {
        item.getDrawingRect(bounds)
        offsetDescendantRectToMyCoords(item, bounds)
        return bounds.exactCenterX()
    }

    private fun follow(x: Float, commit: Boolean) {
        var left = width.toFloat()
        var right = 0f
        var closest = selectedItemId
        var distance = Float.MAX_VALUE
        for (index in 0 until menu.size()) {
            val entry = menu.getItem(index)
            if (!entry.isVisible || !entry.isEnabled) continue
            val item = findViewById<View>(entry.itemId) ?: continue
            val mid = itemCenter(item)
            left = minOf(left, mid)
            right = maxOf(right, mid)
            if (abs(x - mid) < distance) {
                distance = abs(x - mid)
                closest = entry.itemId
            }
        }
        if (left > right) return
        center = x.coerceIn(left, right)
        if (commit && closest != selectedItemId) selectedItemId = closest
        invalidate()
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                tracking = event.y < height - paddingBottom
                downX = event.x
                downY = event.y
            }
            MotionEvent.ACTION_POINTER_DOWN -> tracking = false
            MotionEvent.ACTION_MOVE -> if (tracking && !dragging) {
                val dx = abs(event.x - downX)
                val dy = abs(event.y - downY)
                if ((dy > slop && dy >= dx) || event.eventTime - event.downTime >= ViewConfiguration.getLongPressTimeout()) {
                    tracking = false
                } else if (dx > slop) {
                    val cancel = MotionEvent.obtain(event)
                    cancel.action = MotionEvent.ACTION_CANCEL
                    super.dispatchTouchEvent(cancel)
                    cancel.recycle()
                    slide?.cancel()
                    dragging = true
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
            }
        }
        if (!dragging) return super.dispatchTouchEvent(event)
        val inside = tracking && event.y >= -slop && event.y <= height - paddingBottom + slop &&
            event.x >= -slop && event.x <= width + slop
        val released = event.actionMasked == MotionEvent.ACTION_UP
        if (inside && event.actionMasked != MotionEvent.ACTION_CANCEL) follow(event.x, released)
        if (released || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            dragging = false
            tracking = false
            destination = Float.NaN
            invalidate()
        }
        return true
    }

    override fun dispatchDraw(canvas: Canvas) {
        val selected = findViewById<View>(selectedItemId)
        if (selected != null && selected.width > 0) {
            val target = itemCenter(selected)
            if (!dragging && destination != target) {
                destination = target
                slide?.cancel()
                if (center.isNaN() || !ValueAnimator.areAnimatorsEnabled()) {
                    center = target
                } else {
                    slide = ValueAnimator.ofFloat(center, target).apply {
                        duration = 180L
                        addUpdateListener {
                            center = it.animatedValue as Float
                            invalidate()
                        }
                        start()
                    }
                }
            }
            val half = selected.width / 2f - inset
            val bottom = height - paddingBottom - inset
            val radius = (bottom - inset) / 2f
            canvas.drawRoundRect(center - half, inset, center + half, bottom, radius, radius, lens)
        }
        super.dispatchDraw(canvas)
    }

    override fun onDetachedFromWindow() {
        slide?.cancel()
        dragging = false
        tracking = false
        center = Float.NaN
        destination = Float.NaN
        super.onDetachedFromWindow()
    }
}
