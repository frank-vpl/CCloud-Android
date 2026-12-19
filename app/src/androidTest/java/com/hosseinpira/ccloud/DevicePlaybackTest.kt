package com.hosseinpira.ccloud

import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** پخش فایل آزمایشی همراه تست روی دستگاه یا شبیه‌ساز اندروید. */
@RunWith(AndroidJUnit4::class)
class DevicePlaybackTest {
    @Test
    fun remotePlaysPausesAndSeeks() {
        val ins = InstrumentationRegistry.getInstrumentation()
        val app = ins.targetContext.applicationContext as CCloud
        val source = File(app.cacheDir, "test-video.mp4")
        ins.context.assets.open("sample.mp4").use { input ->
            source.outputStream().use { input.copyTo(it) }
        }
        val testKey = "device-test-${SystemClock.elapsedRealtime()}"
        val item = Item(testKey, "آزمون پخش", emptyList(), local = Uri.fromFile(source).toString())
        ins.runOnMainSync { app.playlist = listOf(item) }
        val a =
            ins.startActivitySync(
                Intent(app, CinemaActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ) as CinemaActivity
        try {
            fun button(): String {
                var result = ""
                ins.runOnMainSync {
                    result =
                        a.window.decorView
                            .findViewWithTag<View>("toggle")
                            ?.contentDescription
                            ?.toString()
                            .orEmpty()
                }
                return result
            }
            fun await(s: String) {
                val start = SystemClock.elapsedRealtime()
                while (button() != s && SystemClock.elapsedRealtime() - start < 9000) SystemClock
                    .sleep(100)
                assertEquals(s, button())
            }
            await("مکث")
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_MEDIA_PAUSE)
            await("پخش")
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD)
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_MEDIA_PLAY)
            await("مکث")
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_MEDIA_PAUSE)
            await("پخش")
            // روی گوشی، وضعیت نوارهای واقعی سیستم را بعد از هر رفت و برگشت بررسی کن.
            if (!a.tv && (android.os.Build.VERSION.SDK_INT < 24 || !a.isInMultiWindowMode)) {
                repeat(6) {
                    var expected = false
                    ins.runOnMainSync {
                        val v = a.window.decorView.findViewWithTag<View>("fullscreen")
                        expected = !v.isSelected
                        assertTrue(v.performClick())
                        assertEquals(expected, v.isSelected)
                    }
                    var applied = false
                    val deadline = SystemClock.elapsedRealtime() + 4000
                    while (!applied && SystemClock.elapsedRealtime() < deadline) {
                        SystemClock.sleep(80)
                        ins.runOnMainSync {
                            val bars =
                                ViewCompat.getRootWindowInsets(a.window.decorView)
                                    ?: return@runOnMainSync
                            val status = bars.isVisible(WindowInsetsCompat.Type.statusBars())
                            val navigation =
                                bars.isVisible(WindowInsetsCompat.Type.navigationBars())
                            val frame =
                                a.findViewById<android.view.ViewGroup>(android.R.id.content)
                                    .getChildAt(0)
                            applied =
                                if (expected)
                                    !status &&
                                        !navigation &&
                                        frame.paddingTop +
                                            frame.paddingRight +
                                            frame.paddingLeft +
                                            frame.paddingBottom == 0
                                else status || navigation
                        }
                    }
                    assertTrue("تغییر وضعیت نوارهای سیستم در مرحلهٔ ${it + 1}", applied)
                }
            }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_CAPTIONS)
            ins.waitForIdleSync()
            ins.runOnMainSync { assertTrue(a.modal?.isShowing == true) }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            ins.waitForIdleSync()
            ins.runOnMainSync { assertFalse(a.isFinishing) }
        } finally {
            ins.runOnMainSync { a.finish() }
            ins.waitForIdleSync()
            ins.runOnMainSync {
                app.library.history.removeAll { it.item.key == testKey }
                app.library.saveHistory()
            }
            source.delete()
        }
    }
}
