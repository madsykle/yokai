package eu.kanade.tachiyomi.ui.main

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.SystemClock
import android.util.AttributeSet
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.Shader
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlin.math.abs

/** Native taps and accessibility, with a lifted preview for hold-and-slide selection. */
class OboroTabBar(context: Context, attrs: AttributeSet?) : BottomNavigationView(context, attrs) {
    init {
        setItemActiveIndicatorEnabled(false)
    }

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val inset = 5f * resources.displayMetrics.density
    private val bounds = Rect()
    private val lens = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x24FFFFFF }
    private var downX = 0f
    private var downY = 0f
    private var tracking = false
    private var dragging = false
    private var center = Float.NaN
    private var destination = Float.NaN
    private var slide: ValueAnimator? = null

    private val contour = Path()
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = resources.displayMetrics.density
    }
    private var lensHeight = 0
    private var pressure = 0f
    private var liftAnimation: ValueAnimator? = null
    private var previewId = View.NO_ID
    private var startedAt = 0L
    private val lift = Runnable {
        if (tracking && !dragging && isShown) beginDrag()
    }

    private fun beginDrag() {
        removeCallbacks(lift)
        val cancel = MotionEvent.obtain(startedAt, SystemClock.uptimeMillis(), MotionEvent.ACTION_CANCEL, downX, downY, 0)
        super.dispatchTouchEvent(cancel)
        cancel.recycle()
        slide?.cancel()
        dragging = true
        setLifted(true)
        parent?.requestDisallowInterceptTouchEvent(true)
        follow(downX, false)
    }

    private fun setLifted(up: Boolean) {
        val target = if (up) 1f else 0f
        liftAnimation?.cancel()
        if (!ValueAnimator.areAnimatorsEnabled()) {
            pressure = target
            invalidate()
            return
        }
        liftAnimation = ValueAnimator.ofFloat(pressure, target).apply {
            duration = if (up) 160L else 225L
            interpolator = android.view.animation.DecelerateInterpolator(1.7f)
            addUpdateListener {
                pressure = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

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
        val clamped = x.coerceIn(left, right)
        center = clamped + (x - clamped) * 0.12f
        if (!commit && previewId != closest) {
            previewId = closest
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        if (commit && closest != selectedItemId) selectedItemId = closest
        invalidate()
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startedAt = event.downTime
                tracking = event.y < height - paddingBottom
                downX = event.x
                downY = event.y
                if (tracking) postDelayed(lift, 175L)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                tracking = false
                removeCallbacks(lift)
            }
            MotionEvent.ACTION_MOVE -> if (tracking && !dragging) {
                val dx = abs(event.x - downX)
                val dy = abs(event.y - downY)
                if (dy > slop && dy >= dx) {
                    tracking = false
                    removeCallbacks(lift)
                } else if (dx > slop) {
                    beginDrag()
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> removeCallbacks(lift)
        }
        if (!dragging) return super.dispatchTouchEvent(event)
        val inside = tracking && event.y >= -height && event.y <= height - paddingBottom + slop &&
            event.x >= -slop && event.x <= width + slop
        val released = event.actionMasked == MotionEvent.ACTION_UP
        if (inside && event.actionMasked != MotionEvent.ACTION_CANCEL) {
            follow(event.x, released)
        } else if (!released) {
            findViewById<View>(selectedItemId)?.let { center = itemCenter(it) }
            previewId = View.NO_ID
            invalidate()
        }
        if (released || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            previewId = View.NO_ID
            setLifted(false)
            dragging = false
            tracking = false
            destination = Float.NaN
            parent?.requestDisallowInterceptTouchEvent(false)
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
                        duration = 195L
                        interpolator = android.view.animation.PathInterpolator(0.2f, 0.85f, 0.25f, 1f)
                        addUpdateListener {
                            center = it.animatedValue as Float
                            invalidate()
                        }
                        start()
                    }
                }
            }
            val visibleHeight = height - paddingBottom
            val mid = visibleHeight / 2f
            val half = selected.width / 2f - inset + pressure * inset * 1.8f
            val radius = mid - inset + pressure * inset * 1.65f
            if (radius > 0f) {
                lens.color = 0xFF8DBFFF.toInt()
                lens.alpha = (39 + pressure * 22).toInt()
                canvas.drawRoundRect(center - half, mid - radius, center + half, mid + radius, radius, radius, lens)
                if (pressure > 0f) {
                    // Draw the actual menu under a convex lens, preserving its icons, text and badges.
                    contour.rewind()
                    contour.addRoundRect(center - half, mid - radius, center + half, mid + radius, radius, radius, Path.Direction.CW)
                    canvas.save()
                    canvas.clipOutPath(contour)
                    super.dispatchDraw(canvas)
                    canvas.restore()
                    canvas.save()
                    canvas.clipPath(contour)
                    val zoom = 1f + pressure * 0.18f
                    canvas.scale(zoom, zoom, center, mid)
                    super.dispatchDraw(canvas)
                    canvas.restore()
                    if (lensHeight != visibleHeight) {
                        lensHeight = visibleHeight
                        edge.shader = LinearGradient(
                            0f, 0f, 0f, visibleHeight.toFloat(),
                            intArrayOf(0xBCFFFFFF.toInt(), 0x20B7DCFF, 0x77FFFFFF),
                            null, Shader.TileMode.CLAMP,
                        )
                    }
                    edge.alpha = (pressure * 255).toInt()
                    canvas.drawPath(contour, edge)
                    return
                }
            }
        }
        super.dispatchDraw(canvas)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(lift)
        liftAnimation?.cancel()
        pressure = 0f
        previewId = View.NO_ID
        slide?.cancel()
        dragging = false
        tracking = false
        center = Float.NaN
        destination = Float.NaN
        super.onDetachedFromWindow()
    }
}
