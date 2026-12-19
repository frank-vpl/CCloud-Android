package com.hosseinpira.ccloud

import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import kotlin.math.abs
import kotlin.math.min

/** حرکت در ردیف راست‌به‌چپ. رویدادهای عمودی در اختیار صفحهٔ اصلی می‌مانند. */
internal class HeroCarousel(context: Context) : FrameLayout(context) {
    var shift: (Int) -> Unit = {}
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val threshold = context.dp(46)
    private var startX = 0f
    private var startY = 0f
    private var dragging = false
    private var blocked = false

    init {
        rtl()
        tag = "hero"
        isFocusable = false
    }

    override fun dispatchTouchEvent(e: MotionEvent): Boolean {
        val action = e.actionMasked
        if (action == MotionEvent.ACTION_DOWN) {
            startX = e.x
            startY = e.y
            blocked = false
            dragging = false
            return super.dispatchTouchEvent(e)
        }
        val dx = e.x - startX
        val dy = e.y - startY
        val card = getChildAt(0)
        if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_POINTER_DOWN) {
            blocked = true
            if (dragging) {
                dragging = false
                parent?.requestDisallowInterceptTouchEvent(false)
                card?.animate()?.translationX(0f)?.alpha(1f)?.setDuration(145)?.start()
            }
        }

        if (
            !blocked &&
                !dragging &&
                (action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_UP)
        ) {
            if (abs(dx) > slop && abs(dx) > abs(dy) * 1.25f) {
                dragging = true
                parent?.requestDisallowInterceptTouchEvent(true)
                // لغو فشار روی دکمه‌ای که حرکت از روی آن آغاز شده است.
                cancelChildren(e)
                card?.animate()?.cancel()
            } else if (abs(dy) > slop) {
                blocked = true
                cancelChildren(e)
            }
        }
        if (blocked) {
            if (action == MotionEvent.ACTION_POINTER_DOWN) cancelChildren(e)
            if (action == MotionEvent.ACTION_CANCEL) super.dispatchTouchEvent(e)
            return true
        }
        if (!dragging) return super.dispatchTouchEvent(e)
        if (action == MotionEvent.ACTION_MOVE) {
            card?.translationX = dx.coerceIn(-width.toFloat(), width.toFloat()) * .32f
            card?.alpha = (1f - abs(dx) / width.coerceAtLeast(1) * .45f).coerceIn(.7f, 1f)
        } else if (action == MotionEvent.ACTION_UP) {
            dragging = false
            parent?.requestDisallowInterceptTouchEvent(false)
            val distance = min(threshold.toFloat(), width * .14f).coerceAtLeast(2f * slop)
            if (abs(dx) >= distance && abs(dx) > abs(dy)) {
                shift(if (dx > 0f) 1 else -1)
            } else {
                card?.animate()?.translationX(0f)?.alpha(1f)?.setDuration(140)?.start()
            }
        }
        return true
    }

    private fun cancelChildren(e: MotionEvent) {
        val cancel = MotionEvent.obtain(e)
        cancel.action = MotionEvent.ACTION_CANCEL
        try {
            super.dispatchTouchEvent(cancel)
        } finally {
            cancel.recycle()
        }
    }

    // ابتدا فرزندان فرصت دریافت لمس را دارند. فقط فضای خالی دو طرف تصویر اینجا می‌رسد.
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (
            e.actionMasked == MotionEvent.ACTION_UP &&
                !blocked &&
                !dragging &&
                abs(e.x - startX) <= slop &&
                abs(e.y - startY) <= slop
        )
            performClick()
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        when {
            startX < width * .33f -> shift(1)
            startX > width * .67f -> shift(-1)
            else -> return false
        }
        return true
    }
}
