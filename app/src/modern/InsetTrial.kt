package com.hosseinpira.ccloud

import android.graphics.Insets
import android.os.Looper
import android.view.*
import java.time.Duration
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], qualifiers = "fa-rIR-w820dp-h380dp-land-mdpi-finger")
class InsetTrial {
    // آخرین رویداد حالت قبلی ممکن است پس از ورود دوباره به تمام‌صفحه برسد.
    @Test
    fun delayedInsets() {
        val app = RuntimeEnvironment.getApplication() as CCloud
        val clip =
            listOf(
                    "src/androidTest/assets/sample.mp4",
                    "app/src/androidTest/assets/sample.mp4",
                    "CCloud/app/src/androidTest/assets/sample.mp4",
                )
                .map { java.io.File(it) }
                .first { it.isFile }
        app.playlist =
            listOf(
                Item(
                    "player",
                    "آزمون",
                    emptyList(),
                    local = android.net.Uri.fromFile(clip.absoluteFile).toString(),
                )
            )
        val ctrl = Robolectric.buildActivity(CinemaActivity::class.java).setup()
        val a = ctrl.get()
        try {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(120))
            val frame = a.findViewById<ViewGroup>(android.R.id.content).getChildAt(0) as ViewGroup
            val btn = frame.findViewWithTag<View>("fullscreen")
            val bars =
                WindowInsets.Builder()
                    .setInsets(WindowInsets.Type.statusBars(), Insets.of(0, 27, 0, 0))
                    .setInsetsIgnoringVisibility(
                        WindowInsets.Type.statusBars(),
                        Insets.of(0, 27, 0, 0),
                    )
                    .setInsets(WindowInsets.Type.navigationBars(), Insets.of(0, 0, 44, 0))
                    .setInsetsIgnoringVisibility(
                        WindowInsets.Type.navigationBars(),
                        Insets.of(0, 0, 44, 0),
                    )
                    .setVisible(WindowInsets.Type.systemBars(), true)
                    .build()
            repeat(10) {
                btn.performClick()
                frame.dispatchApplyWindowInsets(bars)
                Assert.assertEquals(27, frame.paddingTop)
                Assert.assertEquals(44, frame.paddingRight)
                btn.performClick()
                Assert.assertEquals(0, frame.paddingTop + frame.paddingRight)
                frame.dispatchApplyWindowInsets(bars)
                Assert.assertEquals(0, frame.paddingTop + frame.paddingRight)
            }
        } finally {
            ctrl.pause().stop().destroy()
        }
    }
}
