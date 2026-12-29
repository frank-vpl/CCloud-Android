package com.hosseinpira.ccloud

import android.os.Build
import android.os.Looper
import android.view.KeyEvent
import android.view.KeyEvent.*
import android.view.View
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config

abstract class RemoteSuite {
    private val movies =
        (1..12).joinToString(",", prefix = "[", postfix = "]") {
            """{"id":$it,"title":"Film $it","type":"movie","description":"نام فارسی: فیلم $it","sources":[{"url":"https://example.org/$it.mp4","type":"mp4"}]}"""
        }

    private fun app(): CCloud {
        val cloud = RuntimeEnvironment.getApplication() as CCloud
        cloud.catalog.close()
        cloud.catalog =
            Catalog(
                Connection(),
                { cloud.main.post(it) },
                {
                    when {
                        it.contains("genre/") -> """[{"id":2,"title":"درام"}]"""
                        it.contains("country/all") ->
                            """[{"id":1,"title":"ایران"},{"id":2,"title":"ژاپن"}]"""
                        it.contains("season/") ->
                            """[{"title":"اول","episodes":[{"id":5,"title":"آغاز","description":null,"sources":[{"url":"https://example.org/e.mp4"}]}]}]"""
                        it.contains("serie/") -> """[{"id":8,"title":"Series","type":"serie"}]"""
                        else -> movies
                    }
                },
            )
        return cloud
    }

    private fun idle() =
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(160, TimeUnit.MILLISECONDS)

    private fun settle(a: MainActivity) {
        repeat(40) {
            Thread.sleep(5)
            idle()
            if (a.screen.busy.isEmpty()) {
                idle()
                return
            }
        }
        fail("timeout")
    }

    private fun key(a: MainActivity, k: Int) {
        a.dispatchKeyEvent(KeyEvent(ACTION_DOWN, k))
        a.dispatchKeyEvent(KeyEvent(ACTION_UP, k))
        idle()
    }

    private fun focused(a: MainActivity) = a.window.decorView.findFocus()?.tag?.toString()

    @Test
    @Config(qualifiers = "en-rUS-w960dp-h540dp-land-television-mdpi-notouch")
    fun tvDirectionsAndBack() {
        app()
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        try {
            settle(a)
            assertTrue(a.tv)
            assertEquals(View.LAYOUT_DIRECTION_RTL, a.body.layoutDirection)
            assertEquals(12, a.screen.movies.size)
            println("SDK ${Build.VERSION.SDK_INT} TV start ${focused(a)}")
            assertEquals("play", focused(a))
            key(a, KEYCODE_DPAD_LEFT)
            assertEquals("save", focused(a))
            key(a, KEYCODE_DPAD_CENTER)
            assertTrue(a.library.favorite(a.screen.movies[0]))
            key(a, KEYCODE_DPAD_RIGHT)
            assertEquals("play", focused(a))
            key(a, KEYCODE_DPAD_RIGHT)
            assertEquals("nav:HOME", focused(a))
            key(a, KEYCODE_DPAD_DOWN)
            assertEquals("nav:SEARCH", focused(a))
            key(a, KEYCODE_DPAD_LEFT)
            assertEquals("play", focused(a))
            key(a, KEYCODE_DPAD_DOWN)
            key(a, KEYCODE_DPAD_DOWN)
            assertEquals("poster:movie:1", focused(a))
            repeat(9) { key(a, KEYCODE_DPAD_LEFT) }
            assertEquals("poster:movie:10", focused(a))
            val visible = android.graphics.Rect()
            assertTrue(a.window.decorView.findFocus()!!.getGlobalVisibleRect(visible))
            key(a, KEYCODE_DPAD_CENTER)
            assertEquals(Tab.DETAIL, a.tab)
            key(a, KEYCODE_BACK)
            assertEquals(Tab.HOME, a.tab)
            assertEquals("poster:movie:10", focused(a))
            key(a, KEYCODE_DPAD_RIGHT)
            assertEquals("poster:movie:9", focused(a))
            key(a, KEYCODE_MENU)
            key(a, KEYCODE_DPAD_DOWN)
            key(a, KEYCODE_ENTER)
            assertEquals(Tab.SEARCH, a.tab)
            assertEquals("searchInput", focused(a))
        } finally {
            c.pause().stop().destroy()
        }
    }

    @Test
    @Config(qualifiers = "en-rUS-w360dp-h720dp-port-mdpi")
    fun phoneRtlAndScreens() {
        app()
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        try {
            settle(a)
            assertFalse(a.tv)
            assertEquals(View.LAYOUT_DIRECTION_RTL, a.window.decorView.layoutDirection)
            assertEquals("فیلم 1", a.screen.movies[0].name)
            val series = a.screen.series.first()
            a.go(Tab.DETAIL, series)
            settle(a)
            assertEquals(1, a.screen.seasons[0].episodes.size)
            assertEquals("", a.screen.seasons[0].episodes[0].desc)
            a.go(Tab.COUNTRIES)
            settle(a)
            assertEquals(listOf("ژاپن"), a.screen.countries.map { it.title })
            for (tab in
                listOf(
                    Tab.MOVIES,
                    Tab.SERIES,
                    Tab.DOWNLOADS,
                    Tab.HISTORY,
                    Tab.SETTINGS,
                    Tab.FAVORITES,
                    Tab.SEARCH,
                )) {
                a.go(tab)
                settle(a)
                assertEquals(tab, a.tab)
                assertEquals(View.LAYOUT_DIRECTION_RTL, a.body.layoutDirection)
            }
            a.direct()
            idle()
            assertEquals(View.LAYOUT_DIRECTION_RTL, a.modal!!.window!!.decorView.layoutDirection)
            a.modal!!.dismiss()
            a.vlc("https://example.org/test.mkv", "فیلم")
            val intent = Shadows.shadowOf(a).nextStartedActivity
            assertEquals("org.videolan.vlc", intent?.getPackage())
            assertEquals("https://example.org/test.mkv", intent?.dataString)
        } finally {
            c.pause().stop().destroy()
        }
    }

    @Test
    @Config(qualifiers = "en-rUS-w960dp-h540dp-land-television-mdpi")
    fun remotePlayerMappingAndLibrary() {
        val cloud = app()
        assertEquals(Command.FORWARD, command(KEYCODE_DPAD_RIGHT, false, false, false))
        assertEquals(Command.REWIND, command(KEYCODE_DPAD_LEFT, true, true, false))
        assertEquals(Command.NONE, command(KEYCODE_DPAD_LEFT, true, false, true))
        assertEquals(Command.TOGGLE, command(KEYCODE_DPAD_CENTER, false, false, false))
        assertEquals(Command.PAUSE, command(KEYCODE_MEDIA_PAUSE, false, false, false))
        assertEquals(Command.NEXT, command(KEYCODE_MEDIA_NEXT, true, false, false))
        val lib = cloud.library
        val data = Request(Kind.MOVIE).parse(movies).films
        assertEquals(12, lib.merge(data))
        assertEquals(0, lib.merge(data))
        assertEquals(data.map { it.key }, films(org.json.JSONArray(lib.export())).map { it.key })
        val film = data[0]
        lib.remember(Resume(film.item(), 40000, 100000))
        assertEquals(40000L, lib.position(film.key))
        lib.remember(Resume(film.item(), 85000, 100000))
        assertEquals(0L, lib.position(film.key))
    }

    @Test
    @Config(qualifiers = "en-rUS-w960dp-h540dp-land-television-mdpi")
    fun cinemaRemoteAndOverlay() {
        val cloud = app()
        val sample =
            java.io.File("src/androidTest/assets/sample.mp4").takeIf { it.exists() }
                ?: java.io.File("app/src/androidTest/assets/sample.mp4").takeIf { it.exists() }
                ?: java.io.File("CCloud/app/src/androidTest/assets/sample.mp4")
        assertTrue(sample.isFile)
        val address = android.net.Uri.fromFile(sample.absoluteFile).toString()
        cloud.playlist =
            listOf(
                Item("a", "اول", emptyList(), local = address),
                Item("b", "دوم", emptyList(), local = address),
            )
        val ctrl = Robolectric.buildActivity(CinemaActivity::class.java).setup()
        val a = ctrl.get()
        try {
            fun press(k: Int) {
                a.dispatchKeyEvent(KeyEvent(ACTION_DOWN, k))
                a.dispatchKeyEvent(KeyEvent(ACTION_UP, k))
                idle()
            }
            assertEquals(View.LAYOUT_DIRECTION_RTL, a.window.decorView.layoutDirection)
            assertNull(a.window.decorView.findViewWithTag<View>("landscape"))
            assertEquals(
                View.LAYOUT_DIRECTION_LTR,
                a.window.decorView.findViewWithTag<View>("timeline").layoutDirection,
            )
            press(KEYCODE_MEDIA_PAUSE)
            press(KEYCODE_MEDIA_NEXT)
            assertTrue(cloud.prefs.getString("lastPlay", "")!!.contains("دوم"))
            press(KEYCODE_MEDIA_PREVIOUS)
            assertTrue(cloud.prefs.getString("lastPlay", "")!!.contains("اول"))
            press(KEYCODE_MEDIA_PLAY)
            press(KEYCODE_MEDIA_PAUSE)
            press(KEYCODE_BACK)
            assertFalse(a.isFinishing)
            press(KEYCODE_DPAD_DOWN)
            assertEquals("toggle", a.window.decorView.findFocus()?.tag)
            press(KEYCODE_CAPTIONS)
            assertTrue(a.modal?.isShowing == true)
            a.modal?.dismiss()
            press(KEYCODE_BACK)
            press(KEYCODE_BACK)
            assertTrue(a.isFinishing)
        } finally {
            ctrl.pause().stop().destroy()
        }
    }

    @Test
    fun downloadRecoveryAndDeletion() {
        val cloud = app()
        val queue = cloud.transfers
        val a = Source("https://example.org/movie.mp4")
        assertNull(queue.enqueue("آزمون", a, "a.mp4"))
        assertNotNull(queue.enqueue("تکرار", a, "b.mp4"))
        assertNotNull(queue.enqueue("تکرار", Source("https://example.org/2.mp4"), "a.mp4"))
        assertNotNull(queue.enqueue("پخش", Source("https://example.org/h.m3u8"), "h.mp4"))
        val pending = queue.jobs.single()
        pending.part.writeBytes(byteArrayOf(1, 2, 3))
        queue.pause(null)
        assertEquals(Status.PAUSE, pending.state)
        queue.resume(null)
        val restored = Transfers(cloud)
        val task = restored.jobs.single()
        assertEquals(3L, task.bytes)
        assertEquals(Status.PAUSE, task.state)
        assertTrue(restored.remove(task, true))
        assertFalse(task.part.exists())
        val file = java.io.File(queue.dir, "keep.mp4")
        file.writeBytes(byteArrayOf(1, 2))
        val done = Job("a", "فیلم", "", "", file, Status.DONE)
        restored.jobs.add(done)
        assertTrue(restored.remove(done, false))
        assertTrue(file.exists())
        restored.jobs.add(done)
        assertTrue(restored.remove(done, true))
        assertFalse(file.exists())
    }

    private fun drag(
        view: View,
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        cancel: Boolean = false,
    ) {
        val now = android.os.SystemClock.uptimeMillis()
        fun send(t: Long, action: Int, x: Float, y: Float) {
            val event = android.view.MotionEvent.obtain(now, now + t, action, x, y, 0)
            try {
                view.dispatchTouchEvent(event)
            } finally {
                event.recycle()
            }
        }
        send(0, android.view.MotionEvent.ACTION_DOWN, x0, y0)
        send(30, android.view.MotionEvent.ACTION_MOVE, (x0 + x1) / 2f, (y0 + y1) / 2f)
        send(60, android.view.MotionEvent.ACTION_MOVE, x1, y1)
        send(
            80,
            if (cancel) android.view.MotionEvent.ACTION_CANCEL
            else android.view.MotionEvent.ACTION_UP,
            x1,
            y1,
        )
    }

    @Test
    @Config(qualifiers = "fa-rIR-w360dp-h720dp-port-mdpi-finger")
    fun heroSwipeTapWrapAndScroll() {
        app()
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        try {
            settle(a)
            val hero = a.body.findViewWithTag<View>("hero")
            val poster = a.body.findViewWithTag<View>("poster:movie:1")
            val w = hero.width.toFloat()
            val y = hero.height * .33f
            assertTrue(w > 200 && y > 0)
            assertEquals(0, a.screen.slide)
            drag(hero, w * .2f, y, w * .8f, y)
            idle()
            assertEquals(1, a.screen.slide)
            assertSame(poster, a.body.findViewWithTag<View>("poster:movie:1"))
            drag(hero, w * .8f, y, w * .2f, y)
            idle()
            assertEquals(0, a.screen.slide)
            drag(hero, w * .9f, y, w * .9f, y)
            idle()
            assertEquals(7, a.screen.slide)
            drag(hero, w * .1f, y, w * .1f, y)
            idle()
            assertEquals(0, a.screen.slide)
            drag(hero, w * .2f, y, w * .8f, y, true)
            drag(hero, w * .2f, y, w * .22f, y + 100)
            drag(hero, w * .4f, y, w * .4f + 18, y)
            assertEquals(0, a.screen.slide)
            val save = hero.findViewWithTag<View>("save")
            val origin = IntArray(2)
            val location = IntArray(2)
            hero.getLocationOnScreen(origin)
            save.getLocationOnScreen(location)
            val sx = location[0] - origin[0] + save.width / 2f
            val sy = location[1] - origin[1] + save.height / 2f
            drag(hero, sx, sy, sx + 100, sy)
            idle()
            assertEquals(1, a.screen.slide)
            assertTrue(a.library.favorites.isEmpty())
            assertEquals(Tab.HOME, a.tab)
            drag(hero, sx, sy, sx, sy)
            idle()
            assertTrue(a.library.favorite(a.screen.movies[1]))
            assertEquals(1, a.screen.slide)
        } finally {
            c.pause().stop().destroy()
        }
    }

    @Test
    @Config(qualifiers = "en-rUS-w960dp-h540dp-land-television-mdpi-notouch")
    fun heroRemoteKeepsFocus() {
        app()
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        try {
            settle(a)
            repeat(4) { key(a, KEYCODE_DPAD_LEFT) }
            assertEquals("nextSlide", focused(a))
            key(a, KEYCODE_DPAD_CENTER)
            assertEquals(1, a.screen.slide)
            assertEquals("nextSlide", focused(a))
            key(a, KEYCODE_DPAD_RIGHT)
            key(a, KEYCODE_DPAD_CENTER)
            assertEquals(0, a.screen.slide)
            assertEquals("prevSlide", focused(a))
            key(a, KEYCODE_DPAD_RIGHT)
            key(a, KEYCODE_DPAD_CENTER)
            assertEquals(1L, a.screen.film?.id)
        } finally {
            c.pause().stop().destroy()
        }
    }

    @Test
    @Config(qualifiers = "fa-rIR-w390dp-h820dp-port-mdpi-finger")
    fun leftToRightTouchAndLandscape() {
        val cloud = app()
        val sample =
            listOf(
                    "src/androidTest/assets/sample.mp4",
                    "app/src/androidTest/assets/sample.mp4",
                    "CCloud/app/src/androidTest/assets/sample.mp4",
                )
                .map { java.io.File(it) }
                .first { it.isFile }
        val address = android.net.Uri.fromFile(sample.absoluteFile).toString()
        cloud.playlist = listOf(Item("phone", "نمایش", emptyList(), local = address))
        val ctrl = Robolectric.buildActivity(CinemaActivity::class.java).setup()
        val a = ctrl.get()
        try {
            idle()
            val decor = a.window.decorView
            assertEquals(View.LAYOUT_DIRECTION_RTL, decor.layoutDirection)
            val bar = decor.findViewWithTag<android.widget.SeekBar>("timeline")
            assertEquals(View.LAYOUT_DIRECTION_LTR, bar.layoutDirection)
            assertEquals(
                View.TEXT_DIRECTION_LTR,
                decor.findViewWithTag<View>("elapsed").textDirection,
            )
            val w = bar.width.toFloat()
            val y = bar.height / 2f
            assertTrue(w > 100)
            // The time label reserves the worst-case "h:mm:ss / h:mm:ss" width, so
            // scrubbing must not shrink it or stretch/rescale the seekbar mid-touch.
            val elapsed = decor.findViewWithTag<android.widget.TextView>("elapsed")
            assertTrue(
                elapsed.minWidth >=
                    kotlin.math.ceil(
                        elapsed.paint.measureText("88:88:88   /   88:88:88")
                    ).toInt()
            )
            val barLeft = bar.left
            val barRight = bar.right
            val timerWidth = elapsed.width
            assertTrue(timerWidth > 0)
            fun touch(action: Int, x: Float) {
                val now = android.os.SystemClock.uptimeMillis()
                val event = android.view.MotionEvent.obtain(now, now, action, x, y, 0)
                try {
                    bar.dispatchTouchEvent(event)
                } finally {
                    event.recycle()
                }
            }
            touch(android.view.MotionEvent.ACTION_DOWN, w * .5f)
            touch(android.view.MotionEvent.ACTION_MOVE, w * .6f)
            idle()
            assertEquals(barLeft, bar.left)
            assertEquals(barRight, bar.right)
            assertEquals(timerWidth, elapsed.width)
            assertTrue("total stays visible: ${elapsed.text}", elapsed.text.contains(" / "))
            touch(android.view.MotionEvent.ACTION_UP, w * .6f)
            idle()
            assertEquals(barLeft, bar.left)
            assertEquals(barRight, bar.right)
            assertEquals(timerWidth, elapsed.width)
            drag(bar, w * .2f, y, w * .2f, y)
            val earlier = bar.progress
            drag(bar, w * .8f, y, w * .8f, y)
            assertTrue(
                "seek from $earlier to ${bar.progress}",
                earlier < 4000 && bar.progress > 6000,
            )
            val rotation = decor.findViewWithTag<View>("landscape")
            assertEquals("نمایش افقی", rotation.contentDescription)
            rotation.performClick()
            idle()
            assertEquals(
                android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE,
                a.requestedOrientation,
            )
            assertEquals("بازگشت به چرخش خودکار", rotation.contentDescription)
            val surface =
                a.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0)
                    as android.view.ViewGroup
            val player = surface.getChildAt(0)
            assertTrue(player.width > player.height)
            assertEquals(View.LAYOUT_DIRECTION_LTR, bar.layoutDirection)
            rotation.performClick()
            idle()
            assertEquals(
                android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
                a.requestedOrientation,
            )
            assertEquals(0f, player.rotation, 0f)
            assertEquals(View.LAYOUT_DIRECTION_RTL, decor.layoutDirection)
            assertSame(bar, decor.findViewWithTag<View>("timeline"))
        } finally {
            ctrl.pause().stop().destroy()
        }
    }

    @Test
    @Config(qualifiers = "en-rUS-w390dp-h820dp-port-mdpi-finger")
    fun releaseUnavailableRetryAndDownload() {
        val cloud = app()
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        try {
            settle(a)
            a.go(Tab.SETTINGS)
            settle(a)
            cloud.catalog.close()
            var n = 0
            val url = "$RELEASES/download/v99.0.0/CCloud-99.0.0-universal.apk"
            cloud.catalog =
                Catalog(
                    Connection("https://example.org"),
                    { cloud.main.post(it) },
                    {
                        check(it == RELEASE_API)
                        if (n++ == 0) throw NoPublicRelease()
                        """{"tag_name":"v99.0.0","html_url":"$RELEASES/tag/v99.0.0","assets":[{"name":"CCloud-99.0.0-universal.apk","browser_download_url":"$url"}]}"""
                    },
                )
            fun choose(text: String) {
                repeat(40) {
                    Thread.sleep(5)
                    idle()
                    val btn =
                        a.modal?.window?.decorView?.getFocusables(View.FOCUS_FORWARD)?.find {
                            it.contentDescription == text
                        }
                    if (btn != null) {
                        btn.performClick()
                        return
                    }
                }
                fail(text)
            }
            a.bands.flatten().first { it.contentDescription == "بررسی به‌روزرسانی" }.performClick()
            choose("تلاش دوباره")
            choose("دریافت نسخهٔ جدید")
            assertEquals(url, Shadows.shadowOf(a).nextStartedActivity.dataString)
            assertEquals(2, n)
        } finally {
            c.pause().stop().destroy()
        }
    }

    private fun playerSession(startFullscreen: Boolean, run: (CinemaActivity) -> Unit) {
        val cloud = app()
        cloud.prefs.edit().putBoolean("fullscreen", startFullscreen).commit()
        val sample =
            listOf(
                    "src/androidTest/assets/sample.mp4",
                    "app/src/androidTest/assets/sample.mp4",
                    "CCloud/app/src/androidTest/assets/sample.mp4",
                )
                .map { java.io.File(it) }
                .first { it.isFile }
        val uri = android.net.Uri.fromFile(sample.absoluteFile).toString()
        cloud.playlist = listOf(Item("fulltest", "آزمون تمام‌صفحه", emptyList(), local = uri))
        val ctrl = Robolectric.buildActivity(CinemaActivity::class.java).setup()
        try {
            idle()
            run(ctrl.get())
        } finally {
            ctrl.pause().stop().destroy()
        }
    }

    private fun verifyFull(a: CinemaActivity, active: Boolean) {
        val button = a.window.decorView.findViewWithTag<View>("fullscreen")
        assertTrue(button.isShown)
        assertEquals(active, button.isSelected)
        assertEquals(
            if (active) "خروج از تمام‌صفحه" else "ورود به تمام‌صفحه",
            button.contentDescription,
        )
        val frame =
            a.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0)
                as android.view.ViewGroup
        if (active) {
            assertEquals(
                0,
                frame.paddingLeft + frame.paddingRight + frame.paddingTop + frame.paddingBottom,
            )
            val player = frame.getChildAt(0)
            if (player.rotation == 0f) {
                assertEquals(frame.measuredWidth, player.measuredWidth)
                assertEquals(frame.measuredHeight, player.measuredHeight)
            }
        }
        if (Build.VERSION.SDK_INT < 30) {
            val mask = View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_FULLSCREEN
            assertEquals(if (active) mask else 0, a.window.decorView.systemUiVisibility and mask)
        }
    }

    @Test
    @Config(qualifiers = "fa-rIR-w820dp-h380dp-land-mdpi-finger")
    fun repeatedFullscreenTouchesAndInsets() =
        playerSession(true) { a ->
            val decor = a.window.decorView
            val frame =
                a.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0)
                    as android.view.ViewGroup
            val btn = decor.findViewWithTag<android.widget.TextView>("fullscreen")
            val bar = decor.findViewWithTag<View>("timeline")
            fun tapFull() {
                val at = IntArray(2)
                btn.getLocationInWindow(at)
                val x = at[0] + btn.width / 2f
                val y = at[1] + btn.height / 2f
                val oldIcon = btn.compoundDrawablesRelative[0]
                drag(decor, x, y, x, y)
                idle()
                assertNotSame(oldIcon, btn.compoundDrawablesRelative[0])
            }
            verifyFull(a, true)
            repeat(5) {
                tapFull()
                verifyFull(a, false)
                // فاصله‌های باقی‌مانده از نوار وضعیت، بریدگی نمایشگر و کلیدهای ناوبری.
                frame.setPadding(26, 24, 44, 0)
                idle()
                tapFull()
                verifyFull(a, true)
                assertSame(bar, decor.findViewWithTag<View>("timeline"))
                assertEquals(View.LAYOUT_DIRECTION_LTR, bar.layoutDirection)
                assertFalse(a.isFinishing)
            }
        }

    @Test
    @Config(qualifiers = "en-rUS-w390dp-h820dp-port-mdpi-finger")
    fun fullscreenFromWindowedAfterFocusRotationAndDoubleTap() =
        playerSession(false) { a ->
            fun button() = a.window.decorView.findViewWithTag<View>("fullscreen")
            verifyFull(a, false)
            button().performClick()
            idle()
            verifyFull(a, true)
            a.window.decorView.findViewWithTag<View>("landscape").performClick()
            a.onWindowFocusChanged(false)
            a.onWindowFocusChanged(true)
            idle()
            verifyFull(a, true)
            button().performClick()
            idle()
            verifyFull(a, false)
            a.onConfigurationChanged(android.content.res.Configuration(a.resources.configuration))
            idle()
            verifyFull(a, false)
            a.back()
            val frame =
                a.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0)
                    as android.view.ViewGroup
            val player = frame.getChildAt(0)
            val x = player.width / 2f
            val y = player.height / 2f
            drag(player, x, y, x, y)
            idle()
            drag(player, x, y, x, y)
            idle()
            verifyFull(a, true)
            button().performClick()
            idle()
            verifyFull(a, false)
            assertFalse(a.prefs.getBoolean("fullscreen", true))
        }

    @Test
    @Config(qualifiers = "en-rUS-w960dp-h540dp-land-television-mdpi-notouch")
    fun fullscreenTvAndKeyboard() =
        playerSession(true) { a ->
            val button = a.window.decorView.findViewWithTag<View>("fullscreen")
            fun press(key: Int) {
                a.dispatchKeyEvent(KeyEvent(ACTION_DOWN, key))
                a.dispatchKeyEvent(KeyEvent(ACTION_UP, key))
                idle()
            }
            assertTrue(button.requestFocusFromTouch())
            repeat(3) {
                press(KEYCODE_DPAD_CENTER)
                verifyFull(a, false)
                assertTrue(button.hasFocus())
                press(KEYCODE_DPAD_CENTER)
                verifyFull(a, true)
            }
            press(KEYCODE_F11)
            verifyFull(a, false)
            press(KEYCODE_F)
            verifyFull(a, true)
        }
}
