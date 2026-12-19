package com.hosseinpira.ccloud

import android.app.*
import android.content.*
import android.content.res.Configuration
import android.graphics.*
import android.graphics.drawable.*
import android.net.Uri
import android.os.*
import android.text.TextUtils
import android.view.*
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.core.graphics.PathParser
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.math.roundToInt

const val MATCH = -1
const val WRAP = -2
const val WHITE = -1
val RED = 0xffed1230.toInt()
val GOLD = 0xffffce59.toInt()
val GLASS = 0xb0333339.toInt()
val BASE = 0xff09090b.toInt()
val DIM = 0xffb7b7c1.toInt()
val SHADE = 0xff1a1a20.toInt()

enum class Icon(val path: String, val fill: Boolean = false) {
    Bolt("M11 2 Q14 -1 14 4 L14 10 H18 Q21 10 19 13 L13 22 Q10 25 10 20 V14 H6 Q3 14 5 11Z", true),
    Home("M3 10 L12 3 21 10 V20 Q21 21 20 21 H15 V14 H9 V21 H4 Q3 21 3 20Z"),
    Search("M17 10 A7 7 0 1 1 3 10 A7 7 0 1 1 17 10 M15 15 L21 21"),
    Heart("M12 21 L4 13 C-3 5 7 -1 12 6 C17 -1 27 5 20 13Z"),
    Loved(Heart.path, true),
    Films("M3 9 L2 5 20 2 21 6 3 9 V20 Q3 21 5 21 H19 Q21 21 21 19 V9 H3 M7 4 L10 8 M13 3 L16 7"),
    Series(
        "M4 5 H20 Q22 5 22 7 V17 Q22 19 20 19 H4 Q2 19 2 17 V7 Q2 5 4 5 M9 22 H15 M10 9 L15 12 10 15Z"
    ),
    Globe(
        "M22 12 A10 10 0 1 1 2 12 A10 10 0 1 1 22 12 M2 12 H22 M12 2 C6 8 6 16 12 22 C18 16 18 8 12 2"
    ),
    History("M3 5 V10 H8 M4 9 A9 9 0 1 1 4 16 M12 7 V12 L16 14"),
    Download("M12 3 V15 M7 10 L12 15 17 10 M3 16 V20 Q3 21 5 21 H19 Q21 21 21 20 V16"),
    Link(
        "M9 15 L15 9 M8 10 L5 13 A4.3 4.3 0 1 0 11 19 L14 16 M10 8 L13 5 A4.3 4.3 0 1 1 19 11 L16 14"
    ),
    Settings(
        "M3 6 H8 M12 6 H21 M3 12 H14 M18 12 H21 M3 18 H6 M10 18 H21 M12 6 A2 2 0 1 0 8 6 A2 2 0 1 0 12 6 M18 12 A2 2 0 1 0 14 12 A2 2 0 1 0 18 12 M10 18 A2 2 0 1 0 6 18 A2 2 0 1 0 10 18"
    ),
    Play("M6 4 Q6 2 8 3 L21 11 Q23 12 21 13 L8 21 Q6 22 6 20Z", true),
    Pause("M5 3 H10 V21 H5Z M14 3 H19 V21 H14Z", true),
    Next("M4 4 L16 12 4 20Z M17 4 H20 V20 H17Z", true),
    Previous("M20 4 L8 12 20 20Z M4 4 H7 V20 H4Z", true),
    Back("M4 12 H20 M13 5 L20 12 13 19"),
    Left("M15 5 L8 12 15 19"),
    Right("M9 5 L16 12 9 19"),
    Close("M5 5 L19 19 M19 5 L5 19"),
    Plus("M4 12 H20 M12 4 V20"),
    Check("M3 12 L9 18 21 6"),
    Copy("M9 8 H20 V21 H9Z M15 5 V3 H4 V16 H6"),
    Refresh("M20 4 V10 H14 M20 9 A9 9 0 1 0 20 16"),
    Info("M22 12 A10 10 0 1 1 2 12 A10 10 0 1 1 22 12 M12 11 V17 M12 7 V7.5"),
    Volume("M3 9 H7 L12 4 V20 L7 15 H3Z M16 9 Q19 12 16 15 M19 5 Q26 12 19 19"),
    Mute("M3 9 H7 L12 4 V20 L7 15 H3Z M16 9 L22 15 M22 9 L16 15"),
    Expand("M3 9 V4 H9 M15 4 H21 V9 M21 15 V20 H15 M9 20 H3 V15"),
    Collapse("M3 9 H9 V3 M15 3 V9 H21 M21 15 H15 V21 M9 21 V15 H3"),
    Landscape("M4 6 H20 Q22 6 22 8 V16 Q22 18 20 18 H4 Q2 18 2 16 V8 Q2 6 4 6 M18 10 V14"),
    RotateAuto(
        "M3 8 Q7 -1 17 4 L20 7 M20 3 V7 H16 M21 16 Q17 25 7 20 L4 17 M4 21 V17 H8 M9 8 H15 V16 H9Z"
    ),
    CC(
        "M4 4 H20 Q22 4 22 6 V18 Q22 20 20 20 H4 Q2 20 2 18 V6 Q2 4 4 4 M10 9 C4 6 4 18 10 15 M18 9 C12 6 12 18 18 15"
    ),
    More(
        "M5 12 A1 1 0 1 1 3 12 A1 1 0 1 1 5 12 M13 12 A1 1 0 1 1 11 12 A1 1 0 1 1 13 12 M21 12 A1 1 0 1 1 19 12 A1 1 0 1 1 21 12"
    ),
    Trash("M3 6 H21 M9 6 V3 H15 V6 M6 6 L7 21 H17 L18 6 M10 10 V17 M14 10 V17"),
    Folder("M3 20 V4 H10 L12 7 H21 V20Z"),
    External("M13 4 H20 V11 M20 4 L10 14 M10 5 H4 V20 H19 V14"),
    Star("M12 1 L15 8 23 9 17 15 19 23 12 19 5 23 7 15 1 9 9 8Z", true),
}

class Mark(icon: Icon, tint: Int, private val size: Int) : Drawable() {
    private val path = PathParser.createPathFromPathData(icon.path)!!
    private val brush =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tint
            style = if (icon.fill) Paint.Style.FILL else Paint.Style.STROKE
            strokeWidth = 1.85f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }

    init {
        setBounds(0, 0, size, size)
    }

    override fun draw(c: Canvas) {
        c.save()
        c.translate(bounds.left.toFloat(), bounds.top.toFloat())
        c.scale(bounds.width() / 24f, bounds.height() / 24f)
        c.drawPath(path, brush)
        c.restore()
    }

    override fun getIntrinsicWidth() = size

    override fun getIntrinsicHeight() = size

    override fun setAlpha(a: Int) {
        brush.alpha = a
    }

    override fun setColorFilter(f: ColorFilter?) {
        brush.colorFilter = f
    }

    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

enum class Skin {
    Surface,
    White,
    Red,
    Glass,
    Bare,
    Active,
}

fun Context.dp(n: Int) = (resources.displayMetrics.density * n).roundToInt()

fun ViewGroup.add(child: View, w: Int = MATCH, h: Int = WRAP, weight: Float = 0f) {
    if (this is LinearLayout) addView(child, LinearLayout.LayoutParams(w, h, weight))
    else addView(child, w, h)
}

fun FrameLayout.layer(
    child: View,
    w: Int = MATCH,
    h: Int = MATCH,
    align: Int = Gravity.CENTER,
    side: Int = 0,
    bottom: Int = 0,
    top: Int = 0,
) {
    addView(
        child,
        FrameLayout.LayoutParams(w, h, align).apply { setMargins(side, top, side, bottom) },
    )
}

fun LinearLayout.space(n: Int) {
    if (orientation == LinearLayout.VERTICAL) add(Space(context), 1, context.dp(n))
    else add(Space(context), context.dp(n), 1)
}

fun View.pad(x: Int, y: Int = x) =
    setPadding(context.dp(x), context.dp(y), context.dp(x), context.dp(y))

fun View.rtl() {
    layoutDirection = View.LAYOUT_DIRECTION_RTL
    textDirection = View.TEXT_DIRECTION_FIRST_STRONG_RTL
}

fun Context.shape(c: Int, r: Int = 10, border: Int = 0, line: Int = 0) =
    GradientDrawable().apply {
        setColor(c)
        cornerRadius = dp(r).toFloat()
        if (line > 0) setStroke(dp(line), border)
    }

fun fade(dir: GradientDrawable.Orientation, vararg colors: Int) = GradientDrawable(dir, colors)

abstract class Stage : Activity() {
    val cloud
        get() = application as CCloud

    val prefs
        get() = cloud.prefs

    val library
        get() = cloud.library

    val sw
        get() = resources.configuration.screenWidthDp

    val sh
        get() = resources.configuration.screenHeightDp

    val tv
        get() =
            resources.configuration.uiMode and 15 == Configuration.UI_MODE_TYPE_TELEVISION ||
                packageManager.hasSystemFeature("android.software.leanback") ||
                (resources.configuration.touchscreen == Configuration.TOUCHSCREEN_NOTOUCH &&
                    sw > sh)

    val wide
        get() = tv || sw >= 700

    val gap
        get() = if (wide) 28 else 16

    val light
        get() =
            this !is CinemaActivity &&
                when (prefs.getString("theme", "dark")) {
                    "light" -> true
                    "system" ->
                        resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                            Configuration.UI_MODE_NIGHT_NO
                    else -> false
                }

    val bg
        get() = if (light) 0xfff6f6f8.toInt() else BASE

    val ink
        get() = if (light) 0xff111115.toInt() else WHITE

    val muted
        get() = if (light) 0xff5d5d69.toInt() else DIM

    val panel
        get() = if (light) 0xffe6e6ec.toInt() else SHADE

    val accent
        get() = if (light) 0xffcc0623.toInt() else 0xffff4055.toInt()

    var modal: Dialog? = null
    private var notice: View? = null

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.decorView.rtl()
        if (Build.VERSION.SDK_INT >= 33)
            onBackInvokedDispatcher.registerOnBackInvokedCallback(0) { back() }
    }

    override fun onConfigurationChanged(c: Configuration) {
        super.onConfigurationChanged(c)
        window.decorView.rtl()
    }

    @Deprecated("نسخه‌های قدیمی")
    override fun onBackPressed() {
        back()
    }

    open fun back() = finish()

    fun row() =
        LinearLayout(this).apply {
            rtl()
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            clipChildren = false
            clipToPadding = false
        }

    fun col() =
        row().apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
        }

    fun frame() = FrameLayout(this).apply { rtl() }

    fun label(s: String, sp: Int = 15, c: Int = ink, bold: Boolean = false, lines: Int = 1) =
        TextView(this).apply {
            rtl()
            text = s
            textSize = sp.toFloat()
            setTextColor(c)
            typeface = if (bold) cloud.bold else cloud.book
            includeFontPadding = false
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            textAlignment = View.TEXT_ALIGNMENT_GRAVITY
            maxLines = lines
            ellipsize = TextUtils.TruncateAt.END
            if (lines > 1) setLineSpacing(dp(2).toFloat(), 1.03f)
        }

    fun mark(v: TextView, icon: Icon?, c: Int, size: Int = 20, top: Boolean = false) {
        val graphic = icon?.let { Mark(it, c, dp(size)) }
        v.compoundDrawablePadding = dp(if (top) 2 else if (v.text.isNotEmpty()) 6 else 0)
        if (top) v.setCompoundDrawablesRelative(null, graphic, null, null)
        else v.setCompoundDrawablesRelative(graphic, null, null, null)
    }

    fun focus(v: View, fill: Int, r: Int = 9, scale: Float = 1.035f, click: () -> Unit) {
        v.isFocusable = true
        v.setOnClickListener { click() }
        v.background =
            StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_pressed), shape(0xff9f1024.toInt(), r))
                addState(
                    intArrayOf(android.R.attr.state_focused),
                    shape(
                        if (fill == 0) 0x33777777 else fill,
                        r,
                        if (fill == WHITE || light) RED else WHITE,
                        3,
                    ),
                )
                addState(intArrayOf(), shape(fill, r))
            }
        v.setOnFocusChangeListener { child, on ->
            val to = if (on) scale else 1f
            child.animate().scaleX(to).scaleY(to).setDuration(125).start()
            child.translationZ = if (on) dp(5).toFloat() else 0f
        }
    }

    fun btn(
        s: String,
        icon: Icon? = null,
        skin: Skin = Skin.Surface,
        only: Boolean = false,
        click: () -> Unit,
    ): TextView {
        val fg =
            when (skin) {
                Skin.White -> BASE
                Skin.Red,
                Skin.Glass -> WHITE
                Skin.Active -> accent
                else -> ink
            }
        val fill =
            when (skin) {
                Skin.White -> WHITE
                Skin.Red -> RED
                Skin.Glass -> GLASS
                Skin.Bare -> 0
                Skin.Active -> 0x22f21432
                else -> panel
            }
        return label(if (only) "" else s, if (wide) 15 else 14, fg, true).apply {
            contentDescription = s
            gravity = Gravity.CENTER
            minHeight = dp(if (tv) 42 else 48)
            minWidth = minHeight
            pad(if (only) 11 else 14, 8)
            mark(this, icon, fg, if (only) 22 else 19)
            focus(this, fill, if (only) 24 else 9, click = click)
        }
    }

    fun input(value: String, hintText: String) =
        EditText(this).apply {
            rtl()
            hint = hintText
            setText(value)
            typeface = cloud.book
            setTextColor(ink)
            setHintTextColor(muted)
            setSingleLine()
            textSize = 16f
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            pad(15, 9)
            minHeight = dp(50)
            background =
                StateListDrawable().apply {
                    addState(intArrayOf(android.R.attr.state_focused), shape(panel, 10, accent, 2))
                    addState(intArrayOf(), shape(panel, 10, 0x44666670, 1))
                }
        }

    fun scroll(inner: View) =
        ScrollView(this).apply {
            rtl()
            isFocusable = false
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            clipChildren = true
            clipToPadding = true
            addView(inner, FrameLayout.LayoutParams(MATCH, WRAP))
        }

    fun rail(inner: LinearLayout) =
        HorizontalScrollView(this).apply {
            rtl()
            isFocusable = false
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(inner, FrameLayout.LayoutParams(WRAP, WRAP))
        }

    fun art(url: String, wide: Boolean = false) = Cover(this, url, wide)

    fun say(message: String) {
        val container = findViewById<ViewGroup>(android.R.id.content) as? FrameLayout ?: return
        val bar =
            row().apply {
                background = shape(0xf22c2c32.toInt(), 14, 0x33ffffff, 1)
                pad(8, 3)
                add(label(message, 14, WHITE, true, 3).apply { pad(9, 4) }, 0, WRAP, 1f)
            }
        bar.add(
            btn("بستن", Icon.Close, Skin.Glass, true) { container.removeView(bar) }
                .apply { isFocusable = false },
            WRAP,
        )
        notice?.let { container.removeView(it) }
        notice = bar
        container.layer(
            bar,
            dp(minOf(sw - 32, 430)),
            WRAP,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
            bottom = dp(if (wide) 26 else 80),
        )
        bar.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        bar.translationY = dp(16).toFloat()
        bar.alpha = 0f
        bar.animate().translationY(0f).alpha(1f).setDuration(160).start()
        bar.postDelayed({ container.removeView(bar) }, 3300)
    }

    fun copy(s: String) {
        (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(
            ClipData.newPlainText("CCloud", s)
        )
        say("کپی شد")
    }

    fun hideKeys() {
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(
            window.decorView.windowToken,
            0,
        )
    }

    fun sheet(title: String, bind: LinearLayout.(Dialog) -> Unit) {
        modal?.dismiss()
        val d = Dialog(this, android.R.style.Theme_Material_Dialog_NoActionBar)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val root =
            col().apply {
                background = shape(if (light) WHITE else 0xff111115.toInt(), 20)
                pad(17, 12)
            }
        val head = row()
        head.add(label(title, 19, ink, true, 2), 0, WRAP, 1f)
        head.add(btn("بستن", Icon.Close, Skin.Bare, true) { d.dismiss() }, WRAP)
        root.add(head)
        root.space(6)
        val body =
            col().apply {
                pad(5)
                bind(d)
            }
        root.add(scroll(body), MATCH, WRAP, 1f)
        d.setContentView(root)
        d.window?.apply {
            decorView.rtl()
            setBackgroundDrawable(ColorDrawable(0))
            setDimAmount(.75f)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        modal = d
        d.setOnDismissListener { if (modal === d) modal = null }
        d.show()
        val w = dp(minOf(sw - 20, 510))
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(
                dp((sh - 48).coerceAtLeast(150)),
                View.MeasureSpec.AT_MOST,
            ),
        )
        d.window?.setLayout(w, root.measuredHeight)
        if (tv || !window.decorView.isInTouchMode)
            body.getFocusables(View.FOCUS_FORWARD).firstOrNull()?.requestFocus()
    }

    fun imageViewer(url: String, title: String) {
        if (url.isBlank()) return
        modal?.dismiss()
        val d = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val root =
            frame().apply {
                background = ColorDrawable(if (tv) 0xc8000000.toInt() else Color.BLACK)
                rtl()
                if (tv) {
                    isClickable = true
                    setOnClickListener { d.dismiss() }
                }
            }
        val picture =
            art(url, true).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setOnClickListener { d.dismiss() }
            }
        val close =
            btn("بستن", Icon.Close, Skin.Glass, true) { d.dismiss() }.apply {
                contentDescription = "بستن تصویر"
                tag = "imageViewerClose"
            }
        var panel: View? = null
        if (tv) {
            val caption = label(title, 16, WHITE, true, 2)
            val card =
                col().apply {
                    background = shape(0xff111115.toInt(), 18)
                    clipToOutline = true
                    isClickable = true
                }
            val head = row().apply { pad(14, 8) }
            head.add(caption, 0, WRAP, 1f)
            head.space(10)
            head.add(close, WRAP)
            card.add(head, MATCH, WRAP)
            card.add(picture, MATCH, 0, 1f)
            val width = minOf((sw * .72f).roundToInt(), 760, sw - 48).coerceAtLeast(280)
            val imageHeight = (width * 9f / 16f).roundToInt().coerceAtMost(sh - 150)
            val height = (imageHeight + 58).coerceAtMost(sh - 24)
            root.addView(card, FrameLayout.LayoutParams(dp(width), dp(height), Gravity.CENTER))
            panel = card
        } else {
            root.addView(picture, FrameLayout.LayoutParams(MATCH, MATCH))
            val bar = row().apply { pad(12, 8) }
            val caption =
                label(title, 16, WHITE, true, 2).apply {
                    background = shape(0x99000000.toInt(), 12)
                    pad(12, 6)
                }
            bar.add(caption, 0, WRAP, 1f)
            bar.space(10)
            bar.add(close, WRAP)
            root.layer(
                bar,
                MATCH,
                WRAP,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL,
                side = dp(12),
                top = dp(10),
            )
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val safe =
                insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
                )
            v.setPadding(safe.left, safe.top, safe.right, safe.bottom)
            insets
        }
        d.setContentView(root)
        d.window?.apply {
            setBackgroundDrawable(ColorDrawable(if (tv) Color.TRANSPARENT else Color.BLACK))
            setDimAmount(if (tv) .65f else 1f)
            decorView.rtl()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val lp = attributes
                lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                attributes = lp
            }
        }
        modal = d
        d.setOnDismissListener { if (modal === d) modal = null }
        d.setOnShowListener {
            val w = d.window ?: return@setOnShowListener
            w.setLayout(MATCH, MATCH)
            WindowCompat.setDecorFitsSystemWindows(w, false)
            WindowInsetsControllerCompat(w, w.decorView).apply {
                systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
            panel?.let { card ->
                card.alpha = 0f
                card.scaleX = .96f
                card.scaleY = .96f
                card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(190).start()
            }
            if (tv || !w.decorView.isInTouchMode) close.requestFocus()
        }
        d.show()
    }

    fun LinearLayout.option(
        d: Dialog,
        s: String,
        icon: Icon? = null,
        active: Boolean = false,
        now: () -> Unit,
    ) {
        val a =
            btn(
                s,
                if (active && icon == null) Icon.Check else icon,
                if (active) Skin.Active else Skin.Surface,
            ) {
                d.dismiss()
                now()
            }
        a.gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
        a.maxLines = 2
        add(a)
        space(8)
    }

    fun confirm(message: String, go: () -> Unit) {
        sheet(message) { d ->
            option(d, "انصراف", Icon.Close) {}
            option(d, "تأیید", Icon.Check, true, go)
        }
    }

    fun launch(i: Intent): Boolean =
        try {
            startActivity(i)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }

    fun browse(url: String) {
        if (!web(url) || !launch(Intent(Intent.ACTION_VIEW, Uri.parse(url)))) say("مرورگر پیدا نشد")
    }

    fun vlc(address: String, name: String) {
        if (!web(address) && !address.startsWith("content://")) return
        val view =
            Intent(Intent.ACTION_VIEW)
                .setPackage("org.videolan.vlc")
                .setDataAndType(Uri.parse(address), "video/*")
                .putExtra("title", name)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (launch(view)) return
        sheet("برنامهٔ VLC در دسترس نیست") { d ->
            option(d, "نصب VLC", Icon.External) {
                if (
                    !launch(
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("market://details?id=org.videolan.vlc"),
                        )
                    )
                )
                    browse("https://play.google.com/store/apps/details?id=org.videolan.vlc")
            }
            if (web(address)) option(d, "کپی لینک", Icon.Copy) { copy(address) }
        }
    }

    override fun onDestroy() {
        modal?.dismiss()
        super.onDestroy()
    }
}
