package eu.kanade.tachiyomi.ui.main

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.SystemClock
import android.util.AttributeSet
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.graphics.drawable.DrawableCompat
import yokai.presentation.theme.GlassMaterial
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

    private var preview: TextView? = null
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
        parent?.requestDisallowInterceptTouchEvent(true)
        follow(downX, false)
    }

    private fun previewTab(id: Int) {
        val host = rootView as? ViewGroup ?: return
        val unit = resources.displayMetrics.density
        val bubble = preview ?: TextView(context).apply {
            gravity = Gravity.CENTER
            textSize = 14f
            setTextColor(android.graphics.Color.WHITE)
            setSingleLine()
            ellipsize = android.text.TextUtils.TruncateAt.END
            background = GlassMaterial.drawable(context, 28f, 0xFF363639.toInt())
            compoundDrawablePadding = (6 * unit).toInt()
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            host.overlay.add(this)
            preview = this
            scaleX = 0.78f
            scaleY = 0.78f
            alpha = 0f
            animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(140).start()
        }
        if (previewId != id) {
            val entry = menu.findItem(id) ?: return
            previewId = id
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            bubble.text = entry.title
            val icon = entry.icon?.constantState?.newDrawable(resources)?.mutate()
            icon?.let { DrawableCompat.setTint(it, 0xFF64B5FF.toInt()) }
            bubble.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, null, null, null)
            val w = (width / 3 + 20 * unit).toInt().coerceAtMost(width)
            val h = maxOf((54 * unit).toInt(), bubble.lineHeight + (18 * unit).toInt())
            bubble.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
            bubble.layout(0, 0, w, h)
        }
        getDrawingRect(bounds)
        host.offsetDescendantRectToMyCoords(this, bounds)
        bubble.x = (bounds.left + center - bubble.width / 2f).coerceIn(0f, (host.width - bubble.width).coerceAtLeast(0).toFloat())
        bubble.y = bounds.top - bubble.height - 14 * unit
    }

    private fun dismissPreview(immediate: Boolean = false) {
        removeCallbacks(lift)
        val bubble = preview ?: return
        preview = null
        previewId = View.NO_ID
        val host = rootView as? ViewGroup ?: return
        bubble.animate().cancel()
        if (immediate) {
            host.overlay.remove(bubble)
        } else {
            bubble.animate().alpha(0f).scaleX(0.86f).scaleY(0.86f).setDuration(100)
                .withEndAction { host.overlay.remove(bubble) }.start()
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
        if (!commit) previewTab(closest)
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
        } else {
            dismissPreview(true)
        }
        if (released || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            dismissPreview()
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
                        duration = 240L
                        interpolator = android.view.animation.PathInterpolator(0.2f, 0.85f, 0.25f, 1f)
                        addUpdateListener {
                            center = it.animatedValue as Float
                            invalidate()
                        }
                        start()
                    }
                }
            }
            val half = selected.width / 2f - if (dragging) inset / 2f else inset
            lens.color = if (dragging) 0x3D82BDFF else 0x24FFFFFF
            val bottom = height - paddingBottom - inset
            val radius = (bottom - inset) / 2f
            canvas.drawRoundRect(center - half, inset, center + half, bottom, radius, radius, lens)
        }
        super.dispatchDraw(canvas)
    }

    override fun onDetachedFromWindow() {
        dismissPreview(true)
        slide?.cancel()
        dragging = false
        tracking = false
        center = Float.NaN
        destination = Float.NaN
        super.onDetachedFromWindow()
    }
}
