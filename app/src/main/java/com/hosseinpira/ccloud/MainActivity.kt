package com.hosseinpira.ccloud

import android.content.*
import android.content.res.Configuration
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable.Orientation.*
import android.os.*
import android.view.*
import android.view.KeyEvent.*
import android.widget.*
import org.json.*

enum class Tab(val title: String, val icon: Icon) {
    HOME("خانه", Icon.Home),
    SEARCH("جست‌وجو", Icon.Search),
    MOVIES("فیلم‌ها", Icon.Films),
    SERIES("سریال‌ها", Icon.Series),
    COUNTRIES("کشورها", Icon.Globe),
    FAVORITES("فهرست من", Icon.Heart),
    HISTORY("ادامهٔ تماشا", Icon.History),
    DOWNLOADS("دانلودها", Icon.Download),
    OPEN("پخش مستقیم", Icon.Link),
    SETTINGS("تنظیمات", Icon.Settings),
    DETAIL("جزئیات", Icon.Info),
}

class Screen(val tab: Tab, val film: Film? = null) {
    var tag: Tag? = null
    var order = Order.LATEST
    var term = ""
    var movies = listOf<Film>()
    var series = listOf<Film>()
    var countries = listOf<Tag>()
    var seasons = listOf<Season>()
    var season = 0
    var slide = 0
    var page = 0
    var more = false
    var limit = 60
    var filter: Status? = null
    val busy = mutableSetOf<Kind>()
    val errors = mutableSetOf<Kind>()
    var revision = 0
    var y = 0
    var focus = ""
    var x = mutableListOf<Int>()
    val retries = mutableMapOf<Kind, Int>()
}

private const val LOAD_RETRIES = 4

class MainActivity : Stage() {
    val stack = mutableListOf(Screen(Tab.HOME))
    val screen
        get() = stack.last()

    val tab
        get() = screen.tab

    var genres = listOf<Tag>()
    lateinit var body: LinearLayout
    lateinit var viewport: ScrollView
    val bands = mutableListOf<List<View>>()
    val favoriteWatchers = mutableMapOf<String, MutableList<(Boolean) -> Unit>>()
    private val menu = linkedMapOf<Tab, View>()
    private val rails = mutableListOf<HorizontalScrollView>()
    private var lastCard: View? = null
    private var railWrap: ScrollView? = null
    private var menuLabel: TextView? = null
    var gridBox: LinearLayout? = null
    var gridFooter: View? = null
    var gridLoading: View? = null
    var gridLoadingText: TextView? = null
    var gridColumns = 0
    var gridCardWidth = 0
    var gridRendered = 0
    var gridLastRow: LinearLayout? = null
    var gridLastRowBandIndex = -1
    var gridLastRowCards: MutableList<View>? = null
    private var wasPlaying = false
    var exportText = ""
    var exportJob: Job? = null
    val progress = mutableMapOf<Job, Pair<TextView, ProgressBar>>()
    val contentWidth
        get() = sw - (if (wide) 78 else 0)

    private val updateTransfers =
        object : Runnable {
            override fun run() {
                if (tab != Tab.DOWNLOADS) return
                progress.forEach { (j, pair) ->
                    pair.first.text = j.summary()
                    pair.second.isIndeterminate = j.total <= 0 && j.state == Status.RUN
                    pair.second.progress = j.progress
                }
                cloud.main.postDelayed(this, 750)
            }
        }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (state != null) {
            runCatching {
                val dest = Tab.valueOf(state.getString("page")!!)
                val f = state.getString("film")?.let { Film.read(JSONObject(it)) }
                if (dest != Tab.HOME && (dest != Tab.DETAIL || f != null))
                    stack.add(Screen(dest, f))
                screen.term = state.getString("term").orEmpty()
                screen.focus = state.getString("focus").orEmpty()
            }
        }
        if (intent.getBooleanExtra("downloads", false) && tab != Tab.DOWNLOADS)
            stack.add(Screen(Tab.DOWNLOADS))
        load()
        if (tab == Tab.HOME) fetchGenres()
    }

    override fun onSaveInstanceState(b: Bundle) {
        rememberView()
        b.putString("page", tab.name)
        b.putString("term", screen.term)
        b.putString("focus", screen.focus)
        screen.film
            ?.json()
            ?.toString()
            ?.takeIf { it.length < 90000 }
            ?.let { b.putString("film", it) }
        super.onSaveInstanceState(b)
    }

    override fun onNewIntent(i: Intent) {
        super.onNewIntent(i)
        if (i.getBooleanExtra("downloads", false)) go(Tab.DOWNLOADS)
    }

    override fun onStart() {
        super.onStart()
        cloud.transfers.onChange = { if (tab == Tab.DOWNLOADS) draw() }
        if (tab == Tab.DOWNLOADS) draw()
    }

    override fun onResume() {
        super.onResume()
        if (wasPlaying) {
            wasPlaying = false
            draw()
        }
    }

    override fun onStop() {
        cloud.transfers.onChange = null
        cloud.main.removeCallbacks(updateTransfers)
        super.onStop()
    }

    override fun onConfigurationChanged(c: Configuration) {
        super.onConfigurationChanged(c)
        modal?.dismiss()
        draw()
    }

    override fun back() {
        if (modal?.isShowing == true) {
            modal?.dismiss()
            return
        }
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
            if (
                tab == Tab.HOME &&
                    screen.movies.isEmpty() &&
                    screen.series.isEmpty() &&
                    screen.busy.isEmpty()
            )
                load()
            else draw(false)
        } else if (wide && window.decorView.findFocus() !in menu.values)
            menu[Tab.HOME]?.requestFocus()
        else super.back()
    }

    fun go(dest: Tab, f: Film? = null, country: Tag? = null) {
        if (dest == Tab.OPEN) {
            direct()
            return
        }
        hideKeys()
        rememberView()
        if (dest == Tab.HOME) {
            while (stack.size > 1) stack.removeAt(stack.lastIndex)
            screen.y = 0
            screen.focus = ""
            if (screen.movies.isEmpty() && screen.series.isEmpty()) load() else draw(false)
            return
        }
        if (dest != Tab.DETAIL && country == null)
            while (stack.size > 1) stack.removeAt(stack.lastIndex)
        stack.add(Screen(dest, f).apply { tag = country })
        load()
    }

    fun fetchGenres(then: (() -> Unit)? = null) {
        if (genres.isNotEmpty()) {
            then?.invoke()
            return
        }
        val api = cloud.catalog
        api.request(Request(Kind.GENRES)) { result ->
            if (api !== cloud.catalog || isFinishing || isDestroyed) return@request
            genres = result.getOrNull()?.tags.orEmpty()
            if (then != null) {
                if (genres.isEmpty()) say("ژانرها دریافت نشدند") else then()
            }
        }
    }

    fun load(force: Boolean = false, more: Boolean = false) {
        val s = screen
        if (more && s.busy.isNotEmpty()) return
        val retryPage = more && s.errors.isNotEmpty()
        if (!more) {
            s.revision++
            s.page = 0
            s.more = false
            s.errors.clear()
            s.busy.clear()
            s.retries.clear()
            if (!force) {
                s.y = 0
                s.focus = ""
                s.x.clear()
                s.movies = emptyList()
            }
        }
        val revision = s.revision
        val first = s.movies.isEmpty() && s.series.isEmpty()
        fun ask(kind: Kind, id: Long = 0L, again: Boolean = false) {
            if (!again) s.retries.remove(kind)
            val q = Request(kind, id, s.order, if (more) s.page + 1 else 0, s.term)
            s.busy.add(kind)
            s.errors.remove(kind)
            val api = cloud.catalog
            api.request(q, force) { result ->
                if (s.revision != revision || isDestroyed || api !== cloud.catalog) return@request
                s.busy.remove(kind)
                val p = result.getOrNull()
                if (p == null) {
                    val attempt = s.retries.getOrDefault(kind, 0)
                    if (attempt < LOAD_RETRIES) {
                        s.retries[kind] = attempt + 1
                        s.busy.add(kind)
                        cloud.main.postDelayed(
                            {
                                if (
                                    s.revision != revision ||
                                        isDestroyed ||
                                        isFinishing ||
                                        api !== cloud.catalog
                                )
                                    return@postDelayed
                                ask(kind, id, true)
                            },
                            1000L shl attempt,
                        )
                        return@request
                    }
                    s.retries.remove(kind)
                    s.errors.add(kind)
                } else {
                    s.retries.remove(kind)
                    when (kind) {
                        Kind.SEASONS -> {
                            s.seasons = p.seasons
                            s.season =
                                s.seasons.indexOfFirst { it.episodes.isNotEmpty() }.coerceAtLeast(0)
                        }
                        Kind.COUNTRIES -> s.countries = p.tags
                        else ->
                            if (s.tab == Tab.HOME && kind == Kind.SERIES) s.series = p.films
                            else {
                                val before = if (more) s.movies else emptyList()
                                s.movies = (before + p.films).distinctBy { it.key }
                                s.page = q.page
                                s.more =
                                    kind != Kind.SEARCH &&
                                        s.tab != Tab.HOME &&
                                        s.movies.size > before.size
                                s.limit = maxOf(s.limit, s.movies.size)
                            }
                    }
                }
                if (s === screen) {
                    val appended =
                        more &&
                            p != null &&
                            kind in listOf(Kind.MOVIE, Kind.SERIES, Kind.COUNTRY) &&
                            appendGridPage()
                    if (appended) {
                        if (::viewport.isInitialized) viewport.post { maybeLoadMore() }
                    } else
                        draw(
                            preferHero =
                                tab == Tab.HOME &&
                                    s.slide == 0 &&
                                    first &&
                                    window.decorView.findFocus()?.tag in
                                        listOf(null, "initial", "nav:HOME")
                        )
                }
            }
        }
        when (tab) {
            Tab.HOME -> {
                ask(Kind.MOVIE)
                ask(Kind.SERIES)
            }
            Tab.MOVIES -> ask(Kind.MOVIE, s.tag?.id ?: 0)
            Tab.SERIES -> ask(Kind.SERIES, s.tag?.id ?: 0)
            Tab.COUNTRIES -> s.tag?.let { ask(Kind.COUNTRY, it.id) } ?: ask(Kind.COUNTRIES)
            Tab.SEARCH -> if (s.term.isNotBlank()) ask(Kind.SEARCH)
            Tab.DETAIL -> s.film?.takeIf { it.series }?.let { ask(Kind.SEASONS, it.id) }
            else -> {}
        }
        if (more) {
            if (!retryPage && showPageLoading()) {
                // keep the list and scroll position untouched while the next page loads
            } else draw(true)
        } else draw(force)
    }

    fun rememberView() {
        if (!::viewport.isInitialized) return
        screen.focus = window.decorView.findFocus()?.tag?.toString().orEmpty()
        screen.y = viewport.scrollY
        screen.x =
            rails
                .map { (it.getChildAt(0).width - it.width - it.scrollX).coerceAtLeast(0) }
                .toMutableList()
    }

    fun band(vararg views: View) {
        if (views.isEmpty()) return
        val index = bands.size
        views.forEachIndexed { i, v -> if (v.tag == null) v.tag = "row:$index:$i" }
        bands.add(views.toList())
    }

    fun strip(inner: LinearLayout): HorizontalScrollView = rail(inner).also { rails.add(it) }

    fun draw(keep: Boolean = true, preferHero: Boolean = false) {
        if (isFinishing || isDestroyed) return
        if (keep) rememberView()
        cloud.main.removeCallbacks(updateTransfers)
        bands.clear()
        favoriteWatchers.clear()
        menu.clear()
        rails.clear()
        progress.clear()
        lastCard = null
        gridBox = null
        gridFooter = null
        gridLoading = null
        gridLoadingText = null
        gridColumns = 0
        gridCardWidth = 0
        gridRendered = 0
        gridLastRow = null
        gridLastRowBandIndex = -1
        gridLastRowCards = null
        val root =
            frame().apply {
                setBackgroundColor(bg)
                fitsSystemWindows = true
            }
        val layout = if (wide) row() else col()
        val nav = navbar()
        body = col()
        viewport = scroll(body)
        viewport.viewTreeObserver.addOnScrollChangedListener {
            viewport.post { maybeLoadMore() }
        }
        val content =
            col().apply {
                // rows allow overflow for focus scaling, but the scroll viewport must stay clipped
                clipChildren = true
                clipToPadding = true
            }
        if (!wide || tab != Tab.HOME) content.add(header())
        content.add(viewport, MATCH, 0, 1f)
        when (tab) {
            Tab.HOME -> home()
            Tab.MOVIES,
            Tab.SERIES,
            Tab.COUNTRIES,
            Tab.SEARCH -> catalog()
            Tab.DETAIL -> details(checkNotNull(screen.film))
            Tab.FAVORITES -> favorites()
            Tab.HISTORY -> history()
            Tab.DOWNLOADS -> {
                downloads()
                cloud.main.post(updateTransfers)
            }
            Tab.SETTINGS -> settings()
            Tab.OPEN -> {}
        }
        if (screen.errors.isNotEmpty()) {
            val msg = if (tab == Tab.DETAIL) "فصل‌ها دریافت نشدند" else "اتصال به فهرست برقرار نشد"
            note(msg, "اتصال اینترنت را بررسی کنید یا دوباره تلاش کنید.")
            actions(
                btn("تلاش دوباره", Icon.Refresh, Skin.Red) { load(true, screen.more) },
                btn("تنظیمات", Icon.Settings) { go(Tab.SETTINGS) },
            )
        }
        body.space(if (tv) 34 else 22)
        if (wide) {
            layout.add(nav, dp(78), MATCH)
            layout.add(content, 0, MATCH, 1f)
        } else {
            layout.add(content, MATCH, 0, 1f)
            layout.add(nav, MATCH, dp(66))
            band(*menu.values.toTypedArray())
        }
        root.layer(layout)
        if (wide) {
            menuLabel =
                label("", 15, WHITE, true).apply {
                    pad(14, 7)
                    background = shape(0xef29292f.toInt(), 9)
                    visibility = View.GONE
                }
            root.layer(menuLabel!!, WRAP, WRAP, Gravity.TOP or Gravity.RIGHT, dp(80))
        }
        setContentView(root)
        val s = screen
        val saved = s.focus
        val oldY = s.y
        val oldX = s.x.toList()
        val focusables = bands.flatten()
        val primary =
            focusables.find { it.tag == "play" }
                ?: focusables.find { it.tag == "searchInput" }
                ?: focusables.firstOrNull()
        val target =
            if (preferHero) primary
            else (focusables + menu.values).find { it.tag == saved } ?: primary ?: menu[Tab.HOME]
        if (wide && tab == Tab.HOME && s.busy.isNotEmpty() && focusables.none { it.tag == "play" })
            target?.tag = "initial"
        if (tv) target?.requestFocusFromTouch() else if (!root.isInTouchMode) target?.requestFocus()
        root.post {
            if (root.parent == null || s !== screen) return@post
            rails.forEachIndexed { index, h ->
                h.scrollTo(h.getChildAt(0).width - h.width - (oldX.getOrNull(index) ?: 0), 0)
            }
            viewport.scrollTo(0, oldY)
            if (tv && target != null) {
                if (window.decorView.findFocus() != target) target.requestFocusFromTouch()
                if (window.decorView.findFocus() == target) reveal(target)
            }
            if (wide) updateLabel(window.decorView.findFocus())
            maybeLoadMore()
        }
    }

    private fun maybeLoadMore() {
        val s = screen
        if (!s.more || s.busy.isNotEmpty() || s.errors.isNotEmpty()) return
        if (tab !in listOf(Tab.MOVIES, Tab.SERIES, Tab.COUNTRIES)) return
        if (!::viewport.isInitialized || !::body.isInitialized) return
        if (body.height <= 0) return
        if (body.height - (viewport.scrollY + viewport.height) <= dp(200)) load(more = true)
    }

    private fun navbar(): View {
        val bar = if (wide) col() else row()
        bar.setBackgroundColor(if (light) WHITE else 0xff101013.toInt())
        bar.gravity = Gravity.CENTER
        if (wide) {
            bar.space(if (tv) 14 else 22)
            bar.add(
                label("", 16).apply {
                    gravity = Gravity.CENTER
                    mark(this, Icon.Bolt, RED, 35)
                },
                WRAP,
                dp(43),
            )
            bar.space(8)
        }
        val destinations =
            if (wide) Tab.values().filter { it != Tab.DETAIL }
            else listOf(Tab.HOME, Tab.SEARCH, Tab.FAVORITES, Tab.DOWNLOADS, Tab.SETTINGS)
        for (dest in destinations) {
            val active = tab == dest
            val color = if (active) accent else muted
            val iconSize = if (wide) 22 else 21
            val v =
                label(if (wide) "" else dest.title, 11, color, true).apply {
                    gravity = Gravity.CENTER
                    contentDescription = dest.title
                    tag = "nav:$dest"
                    if (wide) textSize = 0f
                    mark(this, dest.icon, color, iconSize, true)
                    focus(this, 0, if (wide) 16 else 14, if (wide) 1.04f else 1.015f) { go(dest) }
                    if (wide) background = null
                    val animation = onFocusChangeListener
                    setOnFocusChangeListener { view, on ->
                        animation?.onFocusChange(view, on)
                        if (wide) {
                            mark(this, dest.icon, if (on) ink else color, iconSize, true)
                            post { updateLabel(window.decorView.findFocus()) }
                        }
                    }
                }
            menu[dest] = v
            if (wide) {
                val item = dp(((sh - 90) / 10).coerceIn(40, 56))
                bar.add(v, item, item)
                bar.space(2)
            } else bar.add(v, 0, dp(56), 1f)
        }
        return if (wide)
            scroll(bar).also {
                railWrap = it
                it.setBackgroundColor(if (light) WHITE else 0xff101013.toInt())
            }
        else bar
    }

    private fun updateLabel(v: View?) {
        val label = menuLabel ?: return
        if (v == null || v !in menu.values) {
            label.visibility = View.GONE
            return
        }
        val xy = IntArray(2)
        v.getLocationInWindow(xy)
        label.text = v.contentDescription
        label.translationY = (xy[1] + v.height / 2 - dp(19)).toFloat()
        label.visibility = View.VISIBLE
    }

    private fun header(): View {
        val h =
            row().apply {
                pad(if (wide) 22 else 9, 5)
                setBackgroundColor(bg)
            }
        val taps = mutableListOf<View>()
        fun put(v: View) {
            taps.add(v)
            h.add(v, WRAP)
        }
        if (tab != Tab.HOME) put(btn("بازگشت", Icon.Back, Skin.Bare, true) { back() })
        val title =
            label(
                if (tab == Tab.HOME) "CCloud"
                else
                    screen.film?.name
                        ?: (if (tab == Tab.COUNTRIES) screen.tag?.title else null)
                        ?: tab.title,
                if (tab == Tab.HOME) 25 else 19,
                if (tab == Tab.HOME) RED else ink,
                true,
            )
        if (tab == Tab.HOME) mark(title, Icon.Bolt, RED, 30)
        h.add(title, 0, WRAP, 1f)
        if (tab == Tab.DETAIL)
            put(btn("کپی متن", Icon.Copy, Skin.Bare, true) { copy(screen.film!!.clipboard()) })
        else {
            if (!wide && tab == Tab.HOME)
                put(btn("ادامهٔ تماشا", Icon.History, Skin.Bare, true) { go(Tab.HISTORY) })
            if (tab in listOf(Tab.HOME, Tab.MOVIES, Tab.SERIES, Tab.SEARCH, Tab.COUNTRIES))
                put(btn("بازخوانی", Icon.Refresh, Skin.Bare, true) { load(true) })
            put(btn("پخش مستقیم", Icon.Link, Skin.Bare, true) { direct() })
        }
        band(*taps.toTypedArray())
        return h
    }

    fun reveal(v: View) {
        val p = dp(6)
        if (::viewport.isInitialized) {
            var node = v.parent
            var hero: View? = null
            while (node != null) {
                if (node is View && node.tag == "hero") {
                    hero = node
                    break
                }
                node = node.parent
            }
            if (
                hero != null &&
                    hero.height > 0 &&
                    viewport.height > 0 &&
                    hero.height <= viewport.height &&
                    ::body.isInitialized
            ) {
                val heroAt = IntArray(2)
                val viewAt = IntArray(2)
                hero.getLocationInWindow(heroAt)
                viewport.getLocationInWindow(viewAt)
                val maxY = (body.height - viewport.height).coerceAtLeast(0)
                val y = (viewport.scrollY + heroAt[1] - viewAt[1]).coerceIn(0, maxY)
                if (viewport.scrollY != y) viewport.scrollTo(0, y)
                if (v in menu.values) updateLabel(v)
                viewport.post { maybeLoadMore() }
                return
            }
        }
        v.requestRectangleOnScreen(Rect(-p, -p, v.width + p, v.height + p), true)
        if (v in menu.values) updateLabel(v)
        if (::viewport.isInitialized) viewport.post { maybeLoadMore() }
    }

    private fun move(code: Int): Boolean {
        val current = window.decorView.findFocus()
        if (
            current is EditText &&
                current.text.isNotEmpty() &&
                code in listOf(KEYCODE_DPAD_LEFT, KEYCODE_DPAD_RIGHT)
        ) {
            val atEdge = current.selectionStart == 0 || current.selectionEnd == current.length()
            if (!atEdge) return false
        }
        val list = menu.values.toList()
        val nav = list.indexOf(current)
        val index = bands.indexOfFirst { current in it }
        val target =
            if (wide && nav >= 0)
                when (code) {
                    KEYCODE_DPAD_LEFT ->
                        lastCard?.takeIf { it.isAttachedToWindow }
                            ?: bands.firstOrNull()?.firstOrNull()
                    KEYCODE_DPAD_DOWN -> list.getOrNull(nav + 1)
                    KEYCODE_DPAD_UP -> list.getOrNull(nav - 1)
                    else -> null
                }
            else if (index < 0) bands.firstOrNull()?.firstOrNull() ?: menu[Tab.HOME]
            else {
                val row = bands[index]
                val i = row.indexOf(current)
                when (code) {
                    KEYCODE_DPAD_LEFT -> row.getOrNull(i + 1)
                    KEYCODE_DPAD_RIGHT ->
                        if (i > 0) row[i - 1]
                        else if (wide) {
                            lastCard = current
                            menu[tab] ?: menu[Tab.HOME]
                        } else null
                    else -> {
                        if (current is EditText && code == KEYCODE_DPAD_DOWN && row.size > 1) row[1]
                        else {
                            val next =
                                bands.getOrNull(index + if (code == KEYCODE_DPAD_DOWN) 1 else -1)
                            next?.getOrNull(i.coerceAtMost(next.lastIndex))
                        }
                    }
                }
            }
        if (target != null) {
            target.requestFocusFromTouch()
            reveal(target)
        }
        return true
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        val k = e.keyCode
        if (k == KEYCODE_BACK && e.action == ACTION_UP) return true
        if (e.action == ACTION_DOWN) {
            when (k) {
                KEYCODE_DPAD_DOWN,
                KEYCODE_DPAD_UP,
                KEYCODE_DPAD_LEFT,
                KEYCODE_DPAD_RIGHT -> if (move(k)) return true
                KEYCODE_MENU -> {
                    if (wide) menu[tab]?.requestFocus() ?: menu[Tab.HOME]?.requestFocus()
                    else direct()
                    return true
                }
                KEYCODE_BACK,
                KEYCODE_BUTTON_B,
                KEYCODE_ESCAPE -> {
                    if (e.repeatCount == 0) back()
                    return true
                }
                KEYCODE_SEARCH -> {
                    go(Tab.SEARCH)
                    return true
                }
                KEYCODE_K ->
                    if (e.isCtrlPressed) {
                        go(Tab.SEARCH)
                        return true
                    }
                KEYCODE_BUTTON_A,
                KEYCODE_NUMPAD_ENTER -> {
                    if (e.repeatCount == 0) window.decorView.findFocus()?.performClick()
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(e)
    }

    fun play(items: List<Item>, index: Int = 0) {
        val item = items.getOrNull(index)
        if (item == null || item.address.isBlank()) {
            say("منبع پخش در دسترس نیست")
            return
        }
        wasPlaying = true
        cloud.playlist = items
        prefs.edit().putString("lastPlay", item.json().toString()).apply()
        launch(Intent(this, CinemaActivity::class.java).putExtra("at", index))
    }

    override fun onActivityResult(code: Int, result: Int, data: Intent?) {
        super.onActivityResult(code, result, data)
        if (result == RESULT_OK) data?.data?.let { picked(code, it) }
    }
}
