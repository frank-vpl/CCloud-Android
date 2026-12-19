package com.hosseinpira.ccloud

import android.graphics.drawable.GradientDrawable.Orientation.*
import android.view.*
import android.view.inputmethod.EditorInfo
import android.widget.*
import kotlin.math.*

fun MainActivity.actions(vararg views: View) {
    val line = row().apply { pad(gap, 6) }
    views.forEachIndexed { index, v ->
        if (index > 0) line.space(9)
        line.add(v, WRAP)
    }
    band(*views)
    body.add(strip(line))
}

fun MainActivity.section(title: String, all: Tab? = null) {
    val line = row().apply { pad(gap, 3) }
    line.add(label(title, if (wide) 20 else 18, ink, true), 0, WRAP, 1f)
    if (all != null) {
        val v =
            btn("همه", Icon.Left, Skin.Bare) { go(all) }
                .apply {
                    setTextColor(muted)
                    textSize = 13f
                }
        line.add(v, WRAP)
        band(v)
    } else {
        line.setPadding(dp(gap), dp(16), dp(gap), dp(9))
    }
    body.add(line)
}

fun MainActivity.note(title: String, detail: String = "") {
    val box = col().apply { pad(gap, 16) }
    box.add(label(title, 18, ink, true, 4))
    if (detail.isNotBlank()) {
        box.space(4)
        box.add(label(detail, 14, muted, lines = 8))
    }
    body.add(box)
}

fun MainActivity.loading() {
    val line =
        row().apply {
            pad(gap, 22)
            gravity = Gravity.CENTER
        }
    line.add(ProgressBar(this), dp(26), dp(26))
    line.space(12)
    line.add(label("در حال دریافت…", 14, muted), WRAP)
    body.add(line)
}

fun MainActivity.home() {
    if (!wide) {
        val list = listOf(Tab.MOVIES, Tab.SERIES, Tab.COUNTRIES)
        val chips =
            list.map { tab ->
                btn(tab.title, skin = Skin.Bare) { go(tab) }
                    .apply {
                        background =
                            android.graphics.drawable.StateListDrawable().apply {
                                addState(
                                    intArrayOf(android.R.attr.state_focused),
                                    shape(panel, 24, accent, 2),
                                )
                                addState(intArrayOf(), shape(0, 24, 0x556c6c77, 1))
                            }
                        minHeight = dp(36)
                        pad(14, 6)
                        textSize = 13f
                    }
            }
        actions(*chips.toTypedArray())
    }
    val items = screen.movies.ifEmpty { screen.series }.take(8)
    if (items.isNotEmpty()) {
        screen.slide = screen.slide.coerceAtMost(items.lastIndex)
        hero(items[screen.slide], items)
    } else if (screen.busy.isNotEmpty()) {
        val shroud = frame().apply { background = fade(TOP_BOTTOM, 0xff241722.toInt(), bg) }
        shroud.layer(
            label("CCloud", 33, RED, true).apply {
                gravity = Gravity.CENTER
                mark(this, Icon.Bolt, RED, 40)
            },
            WRAP,
            WRAP,
        )
        shroud.layer(
            ProgressBar(this),
            dp(28),
            dp(28),
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
            bottom = dp(24),
        )
        body.add(shroud, MATCH, dp(190))
    }
    val resume = library.history.filter { it.start > 0 }.take(10)
    if (resume.isNotEmpty()) {
        section("ادامهٔ تماشا", Tab.HISTORY)
        val row = row().apply { pad(gap - 4, 5) }
        val cards =
            resume.map { r ->
                val box = frame()
                val pic =
                    frame().apply {
                        background = shape(panel, 9)
                        clipToOutline = true
                    }
                pic.layer(art(r.item.art))
                pic.layer(
                    View(this).apply {
                        background = fade(BOTTOM_TOP, 0xea000000.toInt(), 0x11000000)
                    }
                )
                pic.layer(
                    label(r.item.title, 13, WHITE, true, 2).apply {
                        pad(10, 9)
                        mark(this, Icon.Play, WHITE, 18)
                    },
                    MATCH,
                    WRAP,
                    Gravity.BOTTOM,
                )
                pic.layer(progressBar(r.percent), MATCH, dp(5), Gravity.BOTTOM)
                box.layer(pic, side = dp(4), top = dp(4), bottom = dp(4))
                box.contentDescription = r.item.title
                box.tag = "resume:${r.item.key}"
                focus(box, 0, 13) { resume(r) }
                row.add(box, dp(if (wide) 211 else 181), dp(if (wide) 120 else 108))
                row.space(6)
                box
            }
        band(*cards.toTypedArray())
        body.add(strip(row))
    }
    shelf("تازه‌ترین فیلم‌ها", Tab.MOVIES, screen.movies)
    shelf("تازه‌ترین سریال‌ها", Tab.SERIES, screen.series)
    shelf("فهرست من", Tab.FAVORITES, library.favorites.take(14))
    if (screen.busy.isEmpty() && items.isEmpty() && screen.errors.isEmpty())
        note("اثری برای نمایش پیدا نشد")
    if (wide || items.isEmpty())
        actions(
            btn("بازخوانی", Icon.Refresh) { load(true) },
            btn("پخش فایل یا لینک", Icon.Link) { direct() },
        )
}

fun Stage.progressBar(p: Int) =
    ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
        rtl()
        max = 100
        progress = p
        progressTintList = android.content.res.ColorStateList.valueOf(RED)
        progressBackgroundTintList = android.content.res.ColorStateList.valueOf(0x66808086)
    }

fun MainActivity.toggle(f: Film) {
    val yes = library.toggle(f)
    favoriteWatchers[f.key]?.forEach { it(yes) }
    say(if (yes) "«${f.name}» به فهرست من اضافه شد" else "«${f.name}» از فهرست من حذف شد")
}

fun MainActivity.hero(f: Film, items: List<Film> = listOf(f)) {
    val height =
        if (wide)
            (sh * (if (tv) .62 else .55))
                .roundToInt()
                .coerceIn(if (tv) 300 else 260, 415)
        else (sw * 1.15).roundToInt().coerceIn(345, 520)
    val factor = resources.configuration.fontScale
    val hero =
        if (items.size > 1) HeroCarousel(this) else frame().apply { tag = "hero" }
    val owner = screen
    val rowIndex = bands.size

    // تعویض پیشنهاد فقط همان کارت را بازسازی می‌کند. ردیف‌ها و جای حرکت صفحه ثابت می‌مانند.
    fun show(delta: Int) {
        if (screen !== owner || (delta != 0 && hero.parent !== body)) return
        val focused = hero.findFocus()?.tag
        if (delta != 0) owner.slide = (owner.slide + delta + items.size) % items.size
        val selected = if (delta == 0) f else items[owner.slide]
        val (card, buttons) = heroCard(selected, items.size, height, ::show)
        hero.removeAllViews()
        hero.layer(card, side = dp(if (wide) 0 else 12), top = dp(if (wide) 0 else 7))
        if (delta == 0) band(*buttons.toTypedArray())
        else {
            bands[rowIndex] = buttons
            if (focused != null && (tv || !hero.isInTouchMode)) {
                val target = buttons.find { it.tag == focused } ?: buttons.first()
                target.requestFocusFromTouch()
            }
            card.alpha = .66f
            card.translationX = -delta * dp(35).toFloat()
            card.animate().translationX(0f).alpha(1f).setDuration(185).start()
        }
    }
    if (hero is HeroCarousel) hero.shift = ::show
    show(0)
    body.add(hero, MATCH, dp(height + ((factor - 1).coerceAtLeast(0f) * 160).toInt()))
}

private fun MainActivity.heroCard(
    f: Film,
    total: Int,
    height: Int,
    shift: (Int) -> Unit,
): Pair<FrameLayout, List<View>> {
    val detail = tab == Tab.DETAIL
    val heroBox =
        frame().apply {
            background = shape(SHADE, if (wide) 0 else 18)
            clipToOutline = true
        }
    heroBox.background = shape(BASE, if (wide) 0 else 18)
    val heroImage = if (wide) f.backdrop.ifBlank { f.image } else f.image.ifBlank { f.backdrop }
    val cover = art(heroImage, true)
    if (detail)
        cover.apply {
            setOnClickListener { imageViewer(heroImage, f.name) }
            contentDescription = "مشاهدهٔ تصویر ${f.name}"
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        }
    heroBox.layer(
        cover,
        if (wide) dp((contentWidth * .68).toInt()) else MATCH,
        MATCH,
        Gravity.LEFT or Gravity.CENTER_VERTICAL,
    )
    if (wide)
        heroBox.layer(
            View(this).apply {
                background =
                    fade(
                        RIGHT_LEFT,
                        0xff09090b.toInt(),
                        0xff09090b.toInt(),
                        0xff09090b.toInt(),
                        0xae09090b.toInt(),
                        0x1609090b,
                        0x070709,
                        0x070709,
                    )
            }
        )
    heroBox.layer(
        View(this).apply {
            background =
                if (wide) fade(BOTTOM_TOP, if (light) 0x70000000 else bg, 0x09000000, 0x00000000)
                else
                    fade(BOTTOM_TOP, 0xff09090b.toInt(), 0xe508080b.toInt(), 0x3009090b, 0x0009090b)
        }
    )
    val info = col()
    val factor = resources.configuration.fontScale
    info.gravity = if (wide) Gravity.RIGHT else Gravity.CENTER_HORIZONTAL
    fun line(s: String, size: Int, color: Int, bold: Boolean = false, max: Int = 1) {
        if (s.isEmpty()) return
        info.add(label(s, size, color, bold, max).apply { if (!wide) gravity = Gravity.CENTER })
    }
    val top = label(if (f.series) "سریال" else "فیلم", 13, WHITE, true)
    mark(top, Icon.Bolt, RED, 21)
    if (wide) info.add(top, WRAP)
    else {
        top.background = shape(0xb3101014.toInt(), 16)
        top.pad(10, 4)
        heroBox.layer(top, WRAP, WRAP, Gravity.RIGHT or Gravity.TOP, dp(12), top = dp(12))
    }
    line(f.name, if (wide) 34 else 28, WHITE, true, if (factor > 1.15f) 1 else 2)
    if (f.title != f.name && (wide || detail)) line(f.title, 13, DIM)
    info.space(5)
    val tags = row().apply { if (!wide) gravity = Gravity.CENTER }
    if (f.score.isNotEmpty()) {
        val rating = label(f.score, 13, GOLD, true).apply { mark(this, Icon.Star, GOLD, 14) }
        tags.add(rating, WRAP)
        tags.space(12)
    }
    tags.add(
        label(f.facts.take(if (wide) 5 else 3).joinToString("  •  "), 13, 0xffefeff2.toInt()),
        WRAP,
    )
    info.add(tags)
    if (wide && f.synopsis.isNotBlank() && factor < 1.16f) {
        info.space(7)
        line(f.synopsis, 14, 0xffdfdfe6.toInt(), false, if (height < 295) 1 else 2)
    }
    info.space(14)
    val controls = row().apply { if (!wide) gravity = Gravity.CENTER }
    val canPlay =
        if (f.series) detail && screen.seasons.any { s -> s.episodes.any { it.links.isNotEmpty() } }
        else f.links.isNotEmpty()
    val play =
        btn(
                if (!canPlay) (if (f.series) "قسمت‌ها" else "جزئیات")
                else if (library.position(f.key) > 0) "ادامهٔ تماشا" else "پخش",
                if (canPlay) Icon.Play else Icon.Info,
                Skin.White,
            ) {
                when {
                    !canPlay && !detail -> go(Tab.DETAIL, f)
                    !canPlay -> {
                        bands
                            .flatten()
                            .find { it.tag == "sources" }
                            ?.let {
                                it.requestFocus()
                                reveal(it)
                            } ?: say("منبعی برای پخش پیدا نشد")
                    }
                    f.series -> {
                        val list = queue(f, screen.seasons)
                        val last = library.history.firstOrNull { it.item.parent == f.id }
                        val at = list.indexOfFirst { it.key == last?.item?.key }
                        play(
                            list,
                            if (at >= 0 && last?.start == 0L && at < list.lastIndex) at + 1
                            else at.coerceAtLeast(0),
                        )
                    }
                    else -> play(listOf(f.item()))
                }
            }
            .apply {
                tag = "play"
                minWidth = dp(if (wide) 115 else 90)
            }
    val favorite = library.favorite(f)
    val compact = !wide && sw < 355
    val save =
        btn(
                if (favorite) "حذف از فهرست" else "فهرست من",
                if (favorite) Icon.Check else Icon.Plus,
                Skin.Glass,
                compact,
            ) {
                toggle(f)
            }
            .apply { tag = "save" }
    fun paintSave(yes: Boolean) {
        save.text = if (compact) "" else if (yes) "حذف از فهرست" else "فهرست من"
        save.contentDescription = if (yes) "حذف از فهرست" else "فهرست من"
        mark(save, if (yes) Icon.Check else Icon.Plus, WHITE, if (compact) 22 else 19)
    }
    favoriteWatchers.getOrPut(f.key) { mutableListOf() }.add { yes -> paintSave(yes) }
    val controlGap = if (wide) 16 else 9
    controls.add(play, WRAP)
    controls.space(controlGap)
    controls.add(save, WRAP)
    val buttons = mutableListOf<View>(play, save)
    if (detail) {
        val viewImage =
            btn("مشاهدهٔ تصویر", Icon.Expand, Skin.Glass, true) {
                    imageViewer(heroImage, f.name)
                }
                .apply { tag = "image" }
        controls.space(controlGap)
        controls.add(viewImage, WRAP)
        buttons.add(viewImage)
    }
    if (!detail && canPlay) {
        val details =
            btn("جزئیات", Icon.Info, Skin.Glass, true) { go(Tab.DETAIL, f) }
                .apply { tag = "heroDetails" }
        controls.space(controlGap)
        controls.add(details, WRAP)
        buttons.add(details)
    }
    info.add(controls)
    val bottom = if (total > 1 && !wide) 52 else if (wide) 20 else 17
    heroBox.layer(
        info,
        if (wide) dp((contentWidth * .53).toInt()) else MATCH,
        WRAP,
        Gravity.BOTTOM or Gravity.RIGHT,
        dp(if (wide) gap else 10),
        dp(bottom),
    )
    if (total > 1) {
        val arrows = row()
        val previous =
            btn("پیشنهاد قبلی", Icon.Right, Skin.Glass, true) { shift(-1) }
                .apply { tag = "prevSlide" }
        val next =
            btn("پیشنهاد بعدی", Icon.Left, Skin.Glass, true) { shift(1) }
                .apply { tag = "nextSlide" }
        arrows.add(previous, dp(38), dp(36))
        arrows.space(8)
        for (i in 0 until total) {
            val chosen = i == screen.slide
            arrows.add(
                View(this).apply { background = shape(if (chosen) RED else 0x7fffffff, 4) },
                dp(if (chosen) 17 else 5),
                dp(5),
            )
            arrows.space(4)
        }
        arrows.space(4)
        arrows.add(next, dp(38), dp(36))
        heroBox.layer(
            arrows,
            WRAP,
            WRAP,
            Gravity.BOTTOM or if (wide) Gravity.LEFT else Gravity.CENTER_HORIZONTAL,
            dp(if (wide) gap else 4),
            dp(if (wide) 20 else 7),
        )
        buttons.add(previous)
        buttons.add(next)
    }
    return heroBox to buttons
}

private fun MainActivity.poster(f: Film, w: Int): View {
    val box = frame()
    val inner = col()
    val pic =
        frame().apply {
            background = shape(panel, 10)
            clipToOutline = true
        }
    pic.layer(
        label(f.name, 15, muted, true, 3).apply {
            pad(10)
            gravity = Gravity.CENTER
        }
    )
    pic.layer(art(f.image.ifBlank { f.backdrop }))
    if (f.score.isNotBlank()) {
        val score =
            label(f.score, 11, GOLD, true).apply {
                mark(this, Icon.Star, GOLD, 12)
                pad(7, 3)
                background = shape(0xdc09090b.toInt(), 10)
            }
        pic.layer(score, WRAP, WRAP, Gravity.TOP or Gravity.LEFT, dp(6), top = dp(6))
    }
    val heart =
        label("", 13).apply {
            pad(7)
            background = shape(0xaa09090b.toInt(), 17)
            setOnClickListener { toggle(f) }
            isFocusable = false
        }
    fun paintHeart(yes: Boolean) {
        mark(heart, if (yes) Icon.Loved else Icon.Heart, if (yes) RED else WHITE, 17)
        heart.contentDescription = if (yes) "حذف از فهرست" else "افزودن به فهرست"
    }
    paintHeart(library.favorite(f))
    favoriteWatchers.getOrPut(f.key) { mutableListOf() }.add { yes -> paintHeart(yes) }
    pic.layer(heart, WRAP, WRAP, Gravity.TOP or Gravity.RIGHT, dp(5), top = dp(5))
    inner.add(pic, MATCH, dp(((w - 8) * 1.46).toInt()))
    inner.space(5)
    inner.add(label(f.name, 13, ink, true))
    val meta = listOfNotNull(f.year.takeIf { it > 0 }?.toString(), f.genres.firstOrNull()?.title)
    if (meta.isNotEmpty()) inner.add(label(meta.joinToString("   ·   "), 11, muted))
    box.layer(inner, MATCH, WRAP, side = dp(4), top = dp(4), bottom = dp(5))
    box.tag = "poster:${f.key}"
    box.contentDescription = f.name
    focus(box, 0, 13, 1.045f) { go(Tab.DETAIL, f) }
    box.setOnLongClickListener {
        toggle(f)
        true
    }
    return box
}

private fun MainActivity.shelf(title: String, dest: Tab, list: List<Film>) {
    if (list.isEmpty()) return
    section(title, dest)
    val row = row().apply { pad(gap - 4, 6) }
    val w =
        if (wide) (contentWidth / 6.45).toInt().coerceIn(115, 174)
        else (sw / 3.05).toInt().coerceIn(110, 156)
    val cards =
        list.take(24).map { f ->
            poster(f, w).also {
                row.add(it, dp(w))
                row.space(5)
            }
        }
    band(*cards.toTypedArray())
    body.add(strip(row))
}

private fun MainActivity.gridRow(
    chunk: List<Film>,
    width: Int,
    animateFrom: Int = -1,
): Pair<LinearLayout, MutableList<View>> {
    val line =
        row().apply {
            pad(gap - 4, 5)
            gravity = Gravity.TOP or Gravity.RIGHT
        }
    val cards =
        chunk.mapIndexed { i, f ->
                if (i > 0) line.space(5)
                val card = poster(f, width)
                if (animateFrom >= 0) {
                    card.alpha = 0f
                    card.translationY = dp(14).toFloat()
                }
                line.add(card, dp(width))
                card
            }
            .toMutableList()
    band(*cards.toTypedArray())
    if (animateFrom >= 0) {
        cards.forEachIndexed { i, card ->
            card.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(((animateFrom + i) * 24L).coerceAtMost(260L))
                .setDuration(220)
                .start()
        }
    }
    return line to cards
}

fun MainActivity.grid(list: List<Film>) {
    val s = screen
    val available = contentWidth - 2 * gap + 8
    val count = (available / (if (wide) 135 else 108)).coerceIn(2, 9)
    val width = (available - (count - 1) * 5) / count
    gridColumns = count
    gridCardWidth = width
    gridRendered = 0
    gridLastRow = null
    gridLastRowBandIndex = -1
    gridLastRowCards = null
    val box = col()
    gridBox = box
    list.take(s.limit).chunked(count).forEach { chunk ->
        val (line, cards) = gridRow(chunk, width)
        box.add(line)
        gridRendered += chunk.size
        gridLastRow = line
        gridLastRowCards = cards
        gridLastRowBandIndex = bands.size - 1
    }
    body.add(box)
    if (list.size > s.limit)
        actions(
            btn("نمایش بیشتر", Icon.Plus) {
                s.limit += 60
                draw()
            }
        )
    val paged =
        tab in listOf(Tab.MOVIES, Tab.SERIES, Tab.COUNTRIES) &&
            (s.more || s.busy.isNotEmpty())
    if (paged) {
        val slot = frame()
        val loader = row().apply { gravity = Gravity.CENTER }
        loader.add(ProgressBar(this), dp(22), dp(22))
        loader.space(10)
        val text =
            label(
                if (s.busy.isNotEmpty() && list.isEmpty()) "در حال دریافت…"
                else "در حال بارگذاری صفحهٔ بعد…",
                13,
                muted,
            )
        loader.add(text, WRAP)
        slot.layer(loader, WRAP, WRAP, Gravity.CENTER)
        loader.visibility = if (s.busy.isNotEmpty()) View.VISIBLE else View.INVISIBLE
        gridFooter = slot
        gridLoading = loader
        gridLoadingText = text
        body.add(slot, MATCH, dp(if (tv) 60 else 54))
    } else if (s.busy.isNotEmpty()) loading()
    else if (list.isEmpty() && s.errors.isEmpty())
        note("موردی پیدا نشد", "عبارت جست‌وجو یا فیلترها را تغییر دهید.")
}

fun MainActivity.showPageLoading(): Boolean {
    val loader = gridLoading ?: return false
    if (gridFooter == null) return false
    gridLoadingText?.text = "در حال بارگذاری صفحهٔ بعد…"
    loader.animate().cancel()
    if (loader.visibility == View.VISIBLE && loader.alpha >= .99f && loader.translationY == 0f)
        return true
    loader.visibility = View.VISIBLE
    loader.alpha = 0f
    loader.translationY = dp(8).toFloat()
    loader.animate().alpha(1f).translationY(0f).setDuration(180).start()
    return true
}

fun MainActivity.hidePageLoading() {
    val loader = gridLoading ?: return
    if (loader.visibility != View.VISIBLE) return
    loader.animate().cancel()
    loader
        .animate()
        .alpha(0f)
        .setDuration(140)
        .withEndAction {
            if (loader === gridLoading && loader.visibility == View.VISIBLE && loader.alpha == 0f) {
                loader.visibility = View.INVISIBLE
                loader.alpha = 1f
                loader.translationY = 0f
            }
        }
        .start()
}

fun MainActivity.appendGridPage(): Boolean {
    val box = gridBox ?: return false
    val s = screen
    val list = s.movies
    val start = gridRendered.coerceAtMost(list.size)
    hidePageLoading()
    if (list.size <= start) return true
    val pending = list.subList(start, list.size)
    gridRendered = list.size
    s.limit = maxOf(s.limit, list.size)
    val cols = gridColumns.coerceAtLeast(2)
    val width = gridCardWidth
    var rest = pending
    val last = gridLastRow
    val lastCards = gridLastRowCards
    val bandIndex = gridLastRowBandIndex
    if (
        last != null &&
            lastCards != null &&
            bandIndex in bands.indices &&
            lastCards.size < cols
    ) {
        val fill = rest.take(cols - lastCards.size)
        fill.forEachIndexed { i, f ->
            if (last.childCount > 0) last.space(5)
            val card = poster(f, width)
            card.alpha = 0f
            card.translationY = dp(14).toFloat()
            last.add(card, dp(width))
            lastCards.add(card)
            card.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(i * 24L)
                .setDuration(220)
                .start()
        }
        bands[bandIndex] = lastCards.toList()
        gridLastRowBandIndex = bandIndex
        gridLastRowCards = lastCards
        gridLastRow = last
        rest = rest.drop(fill.size)
    }
    rest.chunked(cols).forEachIndexed { rowIndex, chunk ->
        val (line, cards) = gridRow(chunk, width, animateFrom = rowIndex * cols)
        box.add(line)
        gridLastRow = line
        gridLastRowCards = cards
        gridLastRowBandIndex = bands.size - 1
    }
    return true
}

fun MainActivity.searchBar(hint: String, submit: (String) -> Unit) {
    val line = row().apply { pad(gap, 10) }
    val field =
        input(screen.term, hint).apply {
            tag = "searchInput"
            imeOptions = EditorInfo.IME_ACTION_SEARCH
        }
    fun applySearch() {
        hideKeys()
        submit(field.text.toString().trim())
    }
    val go = btn("جست‌وجو", Icon.Search, Skin.Red, true) { applySearch() }
    field.setOnEditorActionListener { _, action, event ->
        if (
            action == EditorInfo.IME_ACTION_SEARCH ||
                event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN
        ) {
            applySearch()
            true
        } else false
    }
    line.add(field, 0, WRAP, 1f)
    line.space(9)
    line.add(go, WRAP)
    body.add(line)
    band(field, go)
}

fun MainActivity.catalog() {
    val s = screen
    if (tab == Tab.SEARCH) {
        searchBar("نام فارسی یا اصلی فیلم و سریال") {
            s.term = it
            load()
        }
        if (s.term.isBlank()) {
            note("دنبال چه می‌گردید؟", "نام فیلم یا سریال را وارد کنید.")
            return
        }
    } else if (tab == Tab.COUNTRIES && s.tag == null) {
        searchBar("جست‌وجوی کشور") {
            s.term = it
            draw()
        }
        if (s.busy.isNotEmpty()) loading()
        val matches = s.countries.filter { it.title.contains(s.term, true) }
        if (matches.isEmpty() && s.busy.isEmpty() && s.errors.isEmpty())
            note("کشوری با این نام پیدا نشد")
        matches.chunked(if (wide) 4 else 2).forEach { chunk ->
            val row = row().apply { pad(gap, 5) }
            val countries =
                chunk.mapIndexed { index, c ->
                    if (index > 0) row.space(8)
                    val tile =
                        row().apply {
                            pad(12, 12)
                            contentDescription = c.title
                        }
                    if (web(c.image)) {
                        tile.add(art(c.image), dp(32), dp(22))
                        tile.space(8)
                    }
                    tile.add(label(c.title, 14, ink, true, 2))
                    focus(tile, panel) { go(Tab.COUNTRIES, country = c) }
                    row.add(tile, 0, WRAP, 1f)
                    tile
                }
            body.add(row)
            band(*countries.toTypedArray())
        }
        return
    } else {
        val order =
            btn(s.order.label, Icon.Settings) {
                sheet("مرتب‌سازی") { d ->
                    Order.values().forEach { o ->
                        option(d, o.label, active = s.order == o) {
                            s.order = o
                            load()
                        }
                    }
                }
            }
        if (tab == Tab.COUNTRIES) actions(order)
        else
            actions(
                btn(s.tag?.title ?: "همهٔ ژانرها", Icon.Films, Skin.Active) {
                    fetchGenres {
                        if (screen === s)
                            sheet("ژانر") { d ->
                                option(d, "همهٔ ژانرها", active = s.tag == null) {
                                    s.tag = null
                                    load()
                                }
                                genres.forEach { g ->
                                    option(d, g.title, active = s.tag == g) {
                                        s.tag = g
                                        load()
                                    }
                                }
                            }
                    }
                },
                order,
            )
    }
    grid(s.movies)
}
