package com.hosseinpira.ccloud

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.*
import android.graphics.drawable.GradientDrawable.Orientation.*
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.*
import androidx.media3.common.text.CueGroup
import androidx.media3.datasource.*
import androidx.media3.exoplayer.*
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import kotlin.math.*
import org.json.JSONObject

class CinemaActivity : Stage(), Player.Listener {
    private lateinit var root: FrameLayout
    private lateinit var windowFrame: FrameLayout
    private var landscape = false
    private lateinit var video: TextureView
    private lateinit var caption: TextView
    private lateinit var graphic: ImageView
    private lateinit var hud: FrameLayout
    private lateinit var title: TextView
    private lateinit var timer: TextView
    private lateinit var toggle: TextView
    private lateinit var fullscreenButton: TextView
    private var normalInsets = Insets.NONE
    private var cutoutInsets = Insets.NONE
    private lateinit var scrub: SeekBar
    private lateinit var wait: ProgressBar
    private lateinit var session: MediaSession
    private var engine: ExoPlayer? = null
    private var items = mutableListOf<Item>()
    private var index = 0
    private val item
        get() = items[index]

    private var lastSave = 0L
    private var offset = 0L
    private var playWhenReady = true
    private var scrubbing = false
    private var failed = false
    private var ended = false
    private var full = true
    private var mode = 0
    private var ratio = 16f / 9f
    private var loop = false
    private var subtitle: Uri? = null
    private var subtitleName = ""
    @Volatile private var textDelay = 0
    @Volatile private var audioDelay = 0
    private var volume = .75f
    private var savedVolume = .75f
    private var speed = 1f
    private var currentKey = -1
    private var useLocalTrack = false
    private val shown
        get() = hud.visibility == View.VISIBLE

    private val hide = Runnable {
        if (engine?.isPlaying == true && modal == null && !scrubbing) hideHud()
    }
    private val tick =
        object : Runnable {
            override fun run() {
                val p = engine ?: return
                if (shown && !scrubbing) {
                    val d = p.duration.coerceAtLeast(0)
                    timer.text = "${clock(p.currentPosition)}   /   ${clock(d)}"
                    scrub.progress = if (d > 0) (p.currentPosition * 10000 / d).toInt() else 0
                    scrub.secondaryProgress =
                        if (d > 0) (p.bufferedPosition * 10000 / d).toInt() else 0
                }
                if (p.isPlaying && SystemClock.elapsedRealtime() - lastSave >= 5000) remember()
                cloud.main.postDelayed(this, if (shown) 300 else 1000)
            }
        }

    override fun onCreate(saved: Bundle?) {
        super.onCreate(saved)
        items = cloud.playlist.toMutableList()
        if (items.isEmpty()) {
            runCatching { items.add(Item.read(JSONObject(prefs.getString("lastPlay", "{}")!!))) }
        }
        index =
            (saved?.getInt("index") ?: intent.getIntExtra("at", 0)).coerceIn(
                0,
                maxOf(0, items.lastIndex),
            )
        if (items.isEmpty() || item.address.isEmpty()) {
            finish()
            return
        }
        if (saved != null)
            items[index] = item.copy(selected = saved.getInt("quality", item.selected))
        offset = saved?.getLong("position") ?: starting()
        playWhenReady = saved?.getBoolean("playing") ?: true
        full =
            saved?.getBoolean("playerFullscreen", prefs.getBoolean("fullscreen", true))
                ?: prefs.getBoolean("fullscreen", true)
        landscape = !tv && saved?.getBoolean("landscape") == true
        speed = prefs.getFloat("speed", 1f)
        volume = prefs.getFloat("volume", .75f)
        mode = prefs.getInt("fit", 0)
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        root =
            frame().apply {
                setBackgroundColor(Color.BLACK)
                keepScreenOn = true
            }
        video = TextureView(this)
        root.layer(video)
        graphic = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        root.layer(graphic)
        caption =
            label("", 20, WHITE, true, 5).apply {
                gravity = Gravity.CENTER
                setShadowLayer(4f, 1f, 2f, Color.BLACK)
                pad(14, 4)
            }
        root.layer(caption, MATCH, WRAP, Gravity.BOTTOM, dp(12), dp(30))
        style()
        wait = ProgressBar(this)
        root.layer(wait, dp(46), dp(46))
        hud = frame()
        root.layer(hud)
        // بعضی تبلت‌ها و پنجره‌های چندوظیفه‌ای درخواست چرخش سیستم را نادیده می‌گیرند.
        // در این حالت تصویر، زیرنویس و تمام کنترل‌های لمسی با هم می‌چرخند.
        windowFrame =
            object : FrameLayout(this) {
                    override fun onMeasure(w: Int, h: Int) {
                        super.onMeasure(w, h)
                        val availableW = measuredWidth - paddingLeft - paddingRight
                        val availableH = measuredHeight - paddingTop - paddingBottom
                        val rotated = landscape && availableH > availableW
                        root.rotation = if (rotated) 90f else 0f
                        if (rotated)
                            root.measure(
                                MeasureSpec.makeMeasureSpec(availableH, MeasureSpec.EXACTLY),
                                MeasureSpec.makeMeasureSpec(
                                    availableW.coerceAtLeast(0),
                                    MeasureSpec.EXACTLY,
                                ),
                            )
                    }
                }
                .apply {
                    rtl()
                    setBackgroundColor(Color.BLACK)
                    layer(root)
                }
        // فضای پنجره ثابت می‌ماند. فقط در حالت عادی جای نوارهای سیستم را کنار می‌گذاریم.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        ViewCompat.setOnApplyWindowInsetsListener(windowFrame) { _, insets ->
            cutoutInsets = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
            normalInsets =
                insets.getInsetsIgnoringVisibility(
                    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
                )
            applyPlayerInsets()
            insets
        }
        controls()
        setContentView(windowFrame)
        if (landscape) applyOrientation()
        root.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            resize()
            applyPlayerInsets()
        }
        val gesture =
            GestureDetector(
                this,
                object : GestureDetector.SimpleOnGestureListener() {
                    override fun onDown(e: MotionEvent) = true

                    override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                        if (shown) hideHud() else showHud(true)
                        return true
                    }

                    override fun onDoubleTap(e: MotionEvent): Boolean {
                        when {
                            e.x < root.width * .32f -> seek(-10000L)
                            e.x > root.width * .68f -> seek(10000L)
                            else -> toggleFullscreen()
                        }
                        return true
                    }
                },
            )
        root.setOnTouchListener { _, e -> gesture.onTouchEvent(e) }
        session = MediaSession(this, "CCloud")
        session.setCallback(
            object : MediaSession.Callback() {
                override fun onPlay() {
                    engine?.play()
                }

                override fun onPause() {
                    engine?.pause()
                }

                override fun onSeekTo(pos: Long) {
                    engine?.seekTo(pos)
                }

                override fun onSkipToNext() {
                    jump(1)
                }

                override fun onSkipToPrevious() {
                    jump(-1)
                }

                override fun onFastForward() {
                    seek(10000)
                }

                override fun onRewind() {
                    seek(-10000)
                }

                override fun onStop() {
                    finish()
                }
            }
        )
        windowFrame.post { if (!isFinishing && !isDestroyed) applySystemBars() }
    }

    override fun onStart() {
        super.onStart()
        if (!::session.isInitialized || isFinishing) return
        session.isActive = true
        val standard = DefaultRenderersFactory(this).setEnableDecoderFallback(true)
        if (!prefs.getBoolean("hardware", true))
            standard.setMediaCodecSelector { mime, secure, tunneled ->
                MediaCodecSelector.DEFAULT.getDecoderInfos(mime, secure, tunneled)
                    .sortedByDescending { it.softwareOnly }
            }
        // صدا ساعت مرجع است. زمان تصویر و متن را نسبت به آن تنظیم می‌کنیم.
        val renderers = RenderersFactory { h, v, a, t, m ->
            standard
                .createRenderers(h, v, a, t, m)
                .map { renderer ->
                    if (
                        renderer.trackType == C.TRACK_TYPE_TEXT ||
                            renderer.trackType == C.TRACK_TYPE_VIDEO
                    )
                        object : ForwardingRenderer(renderer) {
                            override fun render(positionUs: Long, elapsedRealtimeUs: Long) {
                                val correction =
                                    audioDelay -
                                        (if (trackType == C.TRACK_TYPE_TEXT) textDelay else 0)
                                super.render(positionUs + correction * 1000L, elapsedRealtimeUs)
                            }
                        }
                    else renderer
                }
                .toTypedArray()
        }
        val http =
            DefaultHttpDataSource.Factory()
                .setConnectTimeoutMs(8000)
                .setReadTimeoutMs(22000)
                .setUserAgent(USER_AGENT)
        val factory = DefaultMediaSourceFactory(DefaultDataSource.Factory(this, http))
        val player =
            ExoPlayer.Builder(this, renderers)
                .setUsePlatformDiagnostics(false)
                .setMediaSourceFactory(factory)
                .build()
        engine = player
        player.addListener(this)
        player.setAudioAttributes(AudioAttributes.DEFAULT, true)
        player.setHandleAudioBecomingNoisy(true)
        player.setVideoTextureView(video)
        val tracks =
            player.trackSelectionParameters
                .buildUpon()
                .setPreferredTextLanguages("fa", "fas", "per")
        val cap = prefs.getInt("height", 0)
        if (cap > 0) tracks.setMaxVideoSize(Int.MAX_VALUE, cap)
        player.trackSelectionParameters = tracks.build()
        player.volume = volume
        player.setPlaybackSpeed(speed)
        player.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        prepare()
        cloud.main.post(tick)
    }

    private fun starting() =
        if (prefs.getBoolean("resume", true)) library.position(item.key) else 0L

    private fun prepare() {
        val p = engine ?: return
        if (subtitle != null) useLocalTrack = true
        title.text = item.title
        failed = false
        ended = false
        prefs.edit().putString("lastPlay", item.json().toString()).apply()
        val media = MediaItem.Builder().setUri(Uri.parse(item.address))
        if (item.source?.hls == true) media.setMimeType(MimeTypes.APPLICATION_M3U8)
        if (item.source?.dash == true) media.setMimeType(MimeTypes.APPLICATION_MPD)
        subtitle?.let { uri ->
            val name = subtitleName.ifBlank { uri.lastPathSegment.orEmpty() }
            val mime =
                when {
                    name.endsWith(".vtt", true) -> MimeTypes.TEXT_VTT
                    name.endsWith(".ass", true) || name.endsWith(".ssa", true) -> MimeTypes.TEXT_SSA
                    else -> MimeTypes.APPLICATION_SUBRIP
                }
            media.setSubtitleConfigurations(
                listOf(
                    MediaItem.SubtitleConfiguration.Builder(uri)
                        .setMimeType(mime)
                        .setLanguage("fa")
                        .setLabel("زیرنویس محلی")
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build()
                )
            )
        }
        caption.text = ""
        graphic.setImageDrawable(null)
        p.setMediaItem(media.build(), offset)
        p.prepare()
        p.playWhenReady = playWhenReady
        showHud(true)
    }

    private fun remember() {
        val p = engine ?: return
        if (failed || p.playbackState == Player.STATE_IDLE) return
        val pos = p.currentPosition
        val duration = p.duration.coerceAtLeast(0)
        if (pos > 0 || ended)
            library.remember(Resume(item, if (ended && duration > 0) duration else pos, duration))
        lastSave = SystemClock.elapsedRealtime()
    }

    override fun onSaveInstanceState(out: Bundle) {
        if (items.isNotEmpty()) {
            out.putBoolean("landscape", landscape)
            out.putBoolean("playerFullscreen", full)
            out.putInt("quality", item.selected)
            out.putInt("index", index)
            out.putLong("position", engine?.currentPosition ?: offset)
            out.putBoolean("playing", engine?.playWhenReady ?: playWhenReady)
        }
        super.onSaveInstanceState(out)
    }

    override fun onStop() {
        engine?.let { p ->
            remember()
            offset = p.currentPosition
            playWhenReady = p.playWhenReady && !ended
            p.removeListener(this)
            p.clearVideoTextureView(video)
            p.release()
        }
        engine = null
        if (::session.isInitialized) session.isActive = false
        cloud.main.removeCallbacks(tick)
        cloud.main.removeCallbacks(hide)
        super.onStop()
    }

    override fun onDestroy() {
        if (::session.isInitialized) session.release()
        if (isFinishing) cloud.playlist = emptyList()
        super.onDestroy()
    }

    override fun onConfigurationChanged(c: Configuration) {
        super.onConfigurationChanged(c)
        if (::hud.isInitialized) {
            scrubbing = false
            controls()
            style()
            applySystemBars()
            showHud(true)
        }
    }

    override fun onWindowFocusChanged(focused: Boolean) {
        super.onWindowFocusChanged(focused)
        if (focused && ::hud.isInitialized) {
            applySystemBars()
            if (shown) schedule()
        }
    }

    private fun toggleFullscreen() {
        full = !full
        refreshFullscreenButton()
        applySystemBars()
        showHud()
    }

    private fun refreshFullscreenButton() {
        fullscreenButton.contentDescription = if (full) "خروج از تمام‌صفحه" else "ورود به تمام‌صفحه"
        fullscreenButton.isSelected = full
        mark(fullscreenButton, if (full) Icon.Collapse else Icon.Expand, WHITE, 24)
    }

    private fun applyPlayerInsets() {
        // پاک کردن صریح حاشیه‌های قبلی، حتی وقتی هنوز رویداد جدید پنجره نرسیده است.
        val space = if (full) Insets.NONE else normalInsets
        windowFrame.setPadding(space.left, space.top, space.right, space.bottom)
        val safe = if (full) cutoutInsets else Insets.NONE
        if (root.rotation == 90f) hud.setPadding(safe.top, safe.right, safe.bottom, safe.left)
        else hud.setPadding(safe.left, safe.top, safe.right, safe.bottom)
    }

    private fun applySystemBars() {
        applyPlayerInsets()
        if (!windowFrame.isAttachedToWindow) return
        val controller = WindowCompat.getInsetsController(window, windowFrame)
        val bars = WindowInsetsCompat.Type.systemBars()
        if (full) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(bars)
        } else {
            controller.show(bars)
        }
        windowFrame.requestApplyInsets()
    }

    private fun applyOrientation() {
        if (tv) return
        try {
            requestedOrientation =
                if (landscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } catch (_: IllegalStateException) {
            // در یک پنجرهٔ با جهت ثابت، خودِ نمایشگر پخش چرخانده می‌شود.
        }
        windowFrame.requestLayout()
        schedule()
    }

    private fun rotationButton(): TextView {
        fun update(b: TextView) {
            b.contentDescription = if (landscape) "بازگشت به چرخش خودکار" else "نمایش افقی"
            b.isSelected = landscape
            mark(
                b,
                if (landscape) Icon.RotateAuto else Icon.Landscape,
                if (landscape) accent else WHITE,
                24,
            )
        }
        lateinit var button: TextView
        button =
            btn("نمایش افقی", Icon.Landscape, Skin.Bare, true) {
                landscape = !landscape
                update(button)
                applyOrientation()
            }
        button.tag = "landscape"
        update(button)
        return button
    }

    private fun resize() {
        if (root.width <= 0 || root.height <= 0 || ratio <= 0) return
        val r =
            when (mode) {
                2 -> 16f / 9
                3 -> 4f / 3
                else -> ratio
            }
        val horizontal = (root.width.toFloat() / root.height > r) == (mode == 1)
        val w = if (horizontal) root.width else (root.height * r).roundToInt()
        val h = if (horizontal) (root.width / r).roundToInt() else root.height
        if (video.layoutParams.width != w || video.layoutParams.height != h)
            video.layoutParams = FrameLayout.LayoutParams(w, h, Gravity.CENTER)
    }

    override fun onVideoSizeChanged(size: VideoSize) {
        if (size.height > 0 && size.width > 0) {
            ratio = size.width * size.pixelWidthHeightRatio / size.height
            resize()
        }
    }

    private fun style() {
        caption.setTextColor(prefs.getInt("captionColor", WHITE))
        caption.textSize = (if (wide) 23 else 18) * prefs.getFloat("captionScale", 1f)
    }

    override fun onTracksChanged(tracks: Tracks) {
        if (!useLocalTrack || subtitle == null) return
        val p = engine ?: return
        for (g in tracks.groups) if (g.type == C.TRACK_TYPE_TEXT)
            for (i in 0 until g.length) {
                if (g.getTrackFormat(i).label == "زیرنویس محلی" && g.isTrackSupported(i)) {
                    useLocalTrack = false
                    p.trackSelectionParameters =
                        p.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                            .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, i))
                            .build()
                    return
                }
            }
    }

    override fun onCues(cues: CueGroup) {
        caption.text = cues.cues.mapNotNull { it.text?.toString() }.joinToString("\n")
        graphic.setImageBitmap(cues.cues.firstNotNullOfOrNull { it.bitmap })
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        mark(toggle, if (isPlaying) Icon.Pause else Icon.Play, BASE, 26)
        toggle.contentDescription = if (isPlaying) "مکث" else "پخش"
        if (isPlaying) schedule() else if (engine?.playWhenReady == false) showHud()
        root.keepScreenOn = isPlaying || engine?.playbackState == Player.STATE_BUFFERING
        val state = if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or
                        PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_SEEK_TO or
                        PlaybackState.ACTION_SKIP_TO_NEXT or
                        PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackState.ACTION_FAST_FORWARD or
                        PlaybackState.ACTION_REWIND or
                        PlaybackState.ACTION_STOP
                )
                .setState(state, engine?.currentPosition ?: 0, speed)
                .build()
        )
    }

    override fun onPlaybackStateChanged(state: Int) {
        wait.visibility = if (state == Player.STATE_BUFFERING) View.VISIBLE else View.GONE
        if (state == Player.STATE_ENDED && !ended) {
            ended = true
            remember()
            if (prefs.getBoolean("autoplay", true) && index < items.lastIndex) jump(1)
            else showHud(true)
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        if (failed || isFinishing) return
        failed = true
        wait.visibility = View.GONE
        showHud(true)
        sheet("پخش این منبع انجام نشد") { d ->
            option(d, "تلاش دوباره", Icon.Refresh, true) { prepare() }
            if (item.links.size > 1) option(d, "کیفیت دیگر", Icon.Films) { quality() }
            option(d, "باز کردن در VLC", Icon.External) { vlc(item.address, item.title) }
            option(d, "بازگشت", Icon.Back) { finish() }
        }
    }

    private fun jump(delta: Int) {
        if (index + delta !in items.indices) {
            say("قسمت دیگری در صف نیست")
            return
        }
        remember()
        index += delta
        offset = starting()
        subtitle = null
        playWhenReady = true
        prepare()
    }

    private fun toggle() {
        val p = engine ?: return
        if (ended) {
            ended = false
            p.seekTo(0)
            p.play()
        } else if (failed) {
            playWhenReady = true
            prepare()
        } else if (p.playWhenReady) p.pause() else p.play()
        showHud(true)
    }

    private fun seek(delta: Long) {
        val p = engine ?: return
        if (!p.isCurrentMediaItemSeekable) return
        val end = p.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
        p.seekTo((p.currentPosition + delta).coerceIn(0L, end))
        ended = false
        showHud()
        scrub.requestFocus()
    }

    private fun volume(v: Float) {
        if (volume > 0) savedVolume = volume
        volume = v.coerceIn(0f, 1f)
        engine?.volume = volume
        prefs.edit().putFloat("volume", volume).apply()
    }

    private fun schedule() {
        cloud.main.removeCallbacks(hide)
        cloud.main.postDelayed(hide, 3200)
    }

    private fun showHud(center: Boolean = false) {
        val hidden = !shown
        hud.visibility = View.VISIBLE
        hud.animate().alpha(1f).setDuration(130).start()
        if (tv && (hidden || center)) toggle.requestFocusFromTouch()
        caption.translationY = -dp(if (sh < 390) 62 else 98).toFloat()
        schedule()
    }

    private fun hideHud() {
        hud.animate().cancel()
        hud.alpha = 0f
        hud.visibility = View.GONE
        caption.translationY = 0f
        cloud.main.removeCallbacks(hide)
    }

    private fun controls() {
        hud.removeAllViews()
        val top = row().apply { pad(if (wide) 24 else 12, if (tv) 14 else 10) }
        top.background = fade(TOP_BOTTOM, 0xd0000000.toInt(), 0)
        top.add(btn("بازگشت", Icon.Back, Skin.Bare, true) { finish() }, WRAP)
        title = label(item.title, if (wide) 19 else 16, WHITE, true)
        top.add(title, 0, WRAP, 1f)
        if (!tv) top.add(rotationButton(), WRAP)
        fullscreenButton =
            btn("تمام‌صفحه", Icon.Expand, Skin.Bare, true, ::toggleFullscreen).apply {
                tag = "fullscreen"
            }
        refreshFullscreenButton()
        top.add(fullscreenButton, WRAP)
        hud.layer(top, MATCH, WRAP, Gravity.TOP)
        val middle = row()
        if (items.size > 1)
            middle.add(btn("قسمت بعدی", Icon.Next, Skin.Glass, true) { jump(1) }, WRAP)
        middle.space(10)
        middle.add(
            btn("۱۰+", skin = Skin.Glass) { seek(10000) }
                .apply { contentDescription = "ده ثانیه جلو" },
            WRAP,
        )
        middle.space(13)
        toggle =
            btn(if (engine?.isPlaying == true) "مکث" else "پخش", Icon.Play, Skin.White, true) {
                    toggle()
                }
                .apply { tag = "toggle" }
        mark(toggle, if (engine?.isPlaying == true) Icon.Pause else Icon.Play, BASE, 26)
        middle.add(toggle, dp(54), dp(54))
        middle.space(13)
        middle.add(
            btn("۱۰−", skin = Skin.Glass) { seek(-10000) }
                .apply { contentDescription = "ده ثانیه عقب" },
            WRAP,
        )
        middle.space(10)
        if (items.size > 1)
            middle.add(btn("قسمت قبلی", Icon.Previous, Skin.Glass, true) { jump(-1) }, WRAP)
        hud.layer(middle, WRAP, WRAP, Gravity.CENTER, bottom = dp(if (sh < 400) 50 else 0))
        val bottom = col().apply { pad(if (wide) 26 else 10, if (tv) 12 else 6) }
        bottom.background = fade(BOTTOM_TOP, 0xf9000000.toInt(), 0xb0000000.toInt(), 0)
        val timeline = row()
        timer =
            label("", 12, WHITE, true).apply {
                textDirection = View.TEXT_DIRECTION_LTR
                tag = "elapsed"
                // Reserve the worst-case full "h:mm:ss / h:mm:ss" width (measured with the
                // real paint, so font scale is honoured) so the label never narrows while
                // scrubbing and the seekbar keeps one width and touch scale mid-gesture.
                minWidth = ceil(paint.measureText("88:88:88   /   88:88:88")).toInt()
            }
        scrub =
            SeekBar(this).apply {
                // محور زمان مستقل از جهت رابط فارسی است.
                layoutDirection = View.LAYOUT_DIRECTION_LTR
                textDirection = View.TEXT_DIRECTION_LTR
                tag = "timeline"
                max = 10000
                contentDescription = "موقعیت پخش"
                progressTintList = android.content.res.ColorStateList.valueOf(RED)
                secondaryProgressTintList =
                    android.content.res.ColorStateList.valueOf(0x99ffffff.toInt())
                setOnSeekBarChangeListener(
                    object : SeekBar.OnSeekBarChangeListener {
                        override fun onStartTrackingTouch(v: SeekBar) {
                            scrubbing = true
                        }

                        override fun onProgressChanged(v: SeekBar, value: Int, user: Boolean) {
                            val p = engine ?: return
                            if (user && p.duration > 0)
                                timer.text =
                                    "${clock(value * p.duration / 10000)}   /   ${clock(p.duration)}"
                        }

                        override fun onStopTrackingTouch(v: SeekBar) {
                            val p = engine
                            if (p != null && p.duration > 0) {
                                p.seekTo(v.progress * p.duration / 10000)
                                ended = false
                            }
                            scrubbing = false
                            schedule()
                        }
                    }
                )
            }
        timeline.add(timer, WRAP)
        timeline.add(scrub, 0, dp(42), 1f)
        bottom.add(timeline)
        val tools = row().apply { gravity = Gravity.CENTER }
        fun tool(s: String, i: Icon, go: () -> Unit) {
            tools.add(btn(s, i, Skin.Bare, !wide, go), 0, WRAP, 1f)
        }
        tool("زیرنویس", Icon.CC) { tracks(C.TRACK_TYPE_TEXT) }
        tool("صدا", Icon.Volume) { tracks(C.TRACK_TYPE_AUDIO) }
        tool("کیفیت", Icon.Films) { quality() }
        tool("VLC", Icon.External) { vlc(item.address, item.title) }
        tool("بیشتر", Icon.More) { options() }
        bottom.add(tools)
        hud.layer(bottom, MATCH, WRAP, Gravity.BOTTOM)
    }

    private fun quality() {
        sheet("کیفیت و منبع پخش") { d ->
            item.links.forEachIndexed { i, source ->
                option(d, source.label, active = i == item.selected) {
                    val p = engine ?: return@option
                    val old = item
                    remember()
                    val isFilm = old.parent == 0L && old.key.startsWith("movie:")
                    val key =
                        if (isFilm)
                            old.key.removeSuffix(":trailer") +
                                (if (source.teaser) ":trailer" else "")
                        else old.key
                    items[index] = old.copy(selected = i, key = key)
                    offset = if (key == old.key) p.currentPosition else starting()
                    playWhenReady = failed || p.playWhenReady
                    prepare()
                }
            }
            if (web(item.address)) option(d, "کپی لینک", Icon.Copy) { copy(item.address) }
            option(d, "کیفیت‌های قابل انتخاب", Icon.Series) { tracks(C.TRACK_TYPE_VIDEO) }
        }
    }

    private fun tracks(type: Int) {
        val p = engine ?: return
        val text = type == C.TRACK_TYPE_TEXT
        val audio = type == C.TRACK_TYPE_AUDIO
        sheet(if (text) "زیرنویس" else if (audio) "زبان و صدا" else "تصویر") { d ->
            val groups = p.currentTracks.groups.filter { it.type == type }
            if (audio) {
                add(label("بلندی صدا", 14, muted))
                add(slider(100, (volume * 100).roundToInt(), "صدا") { volume(it / 100f) })
                option(d, if (volume > 0) "بی‌صدا" else "وصل صدا", Icon.Mute) {
                    volume(if (volume > 0) 0f else savedVolume)
                }
            }
            if (text || audio) {
                val delay = if (text) textDelay else audioDelay
                val label = label("تأخیر   $delay میلی‌ثانیه", 14, muted)
                add(label)
                val max = if (text) 100 else 20
                add(
                    slider(2 * max, delay / 50 + max, "تأخیر") {
                        val ms = (it - max) * 50
                        label.text = "تأخیر   $ms میلی‌ثانیه"
                        if (text) textDelay = ms else audioDelay = ms
                    }
                )
                option(d, "بازنشانی زمان") { if (text) textDelay = 0 else audioDelay = 0 }
            }
            if (text) {
                option(d, "رنگ و اندازه", Icon.CC) { subtitleStyle { style() } }
                option(d, "انتخاب فایل زیرنویس", Icon.Folder) {
                    try {
                        startActivityForResult(
                            Intent(Intent.ACTION_OPEN_DOCUMENT)
                                .addCategory(Intent.CATEGORY_OPENABLE)
                                .setType("*/*"),
                            9,
                        )
                    } catch (_: Exception) {
                        say("انتخاب فایل در دسترس نیست")
                    }
                }
                option(d, "خاموش", Icon.Close) {
                    p.trackSelectionParameters =
                        p.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(type, true)
                            .build()
                }
            }
            option(d, "خودکار") {
                p.trackSelectionParameters =
                    p.trackSelectionParameters
                        .buildUpon()
                        .clearOverridesOfType(type)
                        .setTrackTypeDisabled(type, false)
                        .build()
            }
            var count = 0
            groups.forEach { group ->
                for (i in 0 until group.length) if (group.isTrackSupported(i)) {
                    val format = group.getTrackFormat(i)
                    count++
                    val name =
                        listOfNotNull(
                                format.label,
                                format.language,
                                format.height.takeIf { it > 0 }?.let { "${it}p" },
                                format.channelCount.takeIf { it > 0 }?.let { "$it کانال" },
                            )
                            .joinToString("  ·  ")
                            .ifBlank { "مسیر $count" }
                    option(d, name, active = group.isTrackSelected(i)) {
                        p.trackSelectionParameters =
                            p.trackSelectionParameters
                                .buildUpon()
                                .setTrackTypeDisabled(type, false)
                                .setOverrideForType(
                                    TrackSelectionOverride(group.mediaTrackGroup, i)
                                )
                                .build()
                    }
                }
            }
            if (count == 0) add(label("مسیر قابل انتخابی وجود ندارد", 14, muted))
        }
    }

    private fun options() {
        sheet("تنظیمات پخش") { d ->
            option(d, "سرعت پخش   $speed×") {
                sheet("سرعت پخش") { dialog ->
                    listOf(.5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f).forEach { v ->
                        option(dialog, "$v×", active = speed == v) {
                            speed = v
                            engine?.setPlaybackSpeed(v)
                            prefs.edit().putFloat("speed", v).apply()
                        }
                    }
                }
            }
            option(d, "اندازهٔ تصویر", Icon.Expand) {
                sheet("قاب تصویر") { dialog ->
                    listOf("نمای کامل", "پر کردن صفحه", "نسبت ۱۶ به ۹", "نسبت ۴ به ۳")
                        .forEachIndexed { i, name ->
                            option(dialog, name, active = mode == i) {
                                mode = i
                                resize()
                                prefs.edit().putInt("fit", mode).apply()
                            }
                        }
                }
            }
            option(d, if (loop) "لغو تکرار" else "تکرار ویدیو", Icon.Refresh, loop) {
                loop = !loop
                engine?.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            }
            option(d, "ذخیرهٔ تصویر این لحظه", Icon.Download) {
                captured = video.bitmap
                if (captured == null) say("هنوز تصویری برای ذخیره نیست")
                else
                    try {
                        startActivityForResult(
                            Intent(Intent.ACTION_CREATE_DOCUMENT)
                                .setType("image/png")
                                .putExtra(
                                    Intent.EXTRA_TITLE,
                                    "CCloud-${System.currentTimeMillis()}.png",
                                ),
                            10,
                        )
                    } catch (_: Exception) {
                        captured = null
                        say("ذخیرهٔ فایل در دسترس نیست")
                    }
            }
        }
    }

    private var captured: Bitmap? = null

    override fun onActivityResult(code: Int, result: Int, data: Intent?) {
        super.onActivityResult(code, result, data)
        val snap = captured
        captured = null
        val uri = data?.data ?: return
        if (result != RESULT_OK || uri.scheme != "content") return
        if (code == 9) {
            subtitle = uri
            useLocalTrack = true
            subtitleName =
                runCatching {
                        contentResolver
                            .query(uri, arrayOf("_display_name"), null, null, null)
                            ?.use { if (it.moveToFirst()) it.getString(0) else null }
                    }
                    .getOrNull()
                    .orEmpty()
            engine?.let {
                offset = it.currentPosition
                playWhenReady = it.playWhenReady
                it.trackSelectionParameters =
                    it.trackSelectionParameters
                        .buildUpon()
                        .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .build()
                prepare()
            }
        } else if (snap != null)
            cloud.io.execute {
                val ok =
                    runCatching {
                            contentResolver.openOutputStream(uri)?.use {
                                snap.compress(Bitmap.CompressFormat.PNG, 100, it)
                            }
                        }
                        .getOrNull() == true
                cloud.main.post {
                    if (!isDestroyed) say(if (ok) "تصویر ذخیره شد" else "ذخیرهٔ تصویر انجام نشد")
                }
            }
    }

    override fun back() {
        if (::hud.isInitialized && shown) hideHud() else finish()
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        if (!::hud.isInitialized) return super.dispatchKeyEvent(e)
        if (e.action == KeyEvent.ACTION_UP && currentKey == e.keyCode) {
            currentKey = -1
            return true
        }
        if (e.action != KeyEvent.ACTION_DOWN) return super.dispatchKeyEvent(e)
        schedule()
        val focus = window.decorView.findFocus()
        val cmd = command(e.keyCode, shown, focus === scrub, focus === toggle)
        if (cmd == Command.NONE) {
            if (e.keyCode in listOf(KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_NUMPAD_ENTER)) {
                if (e.repeatCount == 0) focus?.performClick()
                return true
            }
            return super.dispatchKeyEvent(e)
        }
        currentKey = e.keyCode
        if (e.repeatCount > 0 && cmd != Command.FORWARD && cmd != Command.REWIND) return true
        when (cmd) {
            Command.TOGGLE -> toggle()
            Command.PLAY -> engine?.play()
            Command.PAUSE -> engine?.pause()
            Command.STOP -> finish()
            Command.FORWARD -> seek(10000)
            Command.REWIND -> seek(-10000)
            Command.PREVIOUS -> jump(-1)
            Command.NEXT -> jump(1)
            Command.REVEAL -> showHud(true)
            Command.MUTE -> volume(if (volume > 0) 0f else savedVolume)
            Command.BACK -> back()
            Command.CAPTIONS -> tracks(C.TRACK_TYPE_TEXT)
            Command.FILL -> {
                mode = if (mode == 1) 0 else 1
                resize()
            }
            Command.FULL -> toggleFullscreen()
            else -> {}
        }
        return true
    }
}
