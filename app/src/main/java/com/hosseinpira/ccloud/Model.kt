package com.hosseinpira.ccloud

import java.net.URI
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

fun JSONObject.txt(key: String) =
    when (val v = opt(key)) {
        is String,
        is Number -> v.toString().trim()
        else -> ""
    }

fun JSONArray?.objects() =
    if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

fun Iterable<JSONObject>.array() = JSONArray().also { a -> forEach { a.put(it) } }

// Some CDN file names contain characters that java.net.URI rejects in a path
// (for example "[01]episode.mkv"); percent-encode them so the link stays usable.
fun webUrl(s: String) =
    s.replace("[", "%5B")
        .replace("]", "%5D")
        .replace("{", "%7B")
        .replace("}", "%7D")
        .replace("|", "%7C")
        .replace("^", "%5E")
        .replace("`", "%60")
        .replace(" ", "%20")

fun web(s: String) =
    runCatching {
            val u = URI(webUrl(s))
            (u.scheme.equals("https", true) || u.scheme.equals("http", true)) &&
                !u.host.isNullOrBlank() &&
                u.rawUserInfo == null &&
                u.port in -1..65535
        }
        .getOrDefault(false)

private val arabic =
    listOf(0x600..0x6ff, 0x750..0x77f, 0x870..0x89f, 0x8a0..0x8ff, 0xfb50..0xfdff, 0xfe70..0xfeff)
private val latin =
    listOf(
        65..90,
        97..122,
        0xc0..0xd6,
        0xd8..0xf6,
        0xf8..0x24f,
        0x1e00..0x1eff,
        0x2c60..0x2c7f,
        0xa720..0xa7ff,
        0xab30..0xab6f,
        0xfb00..0xfb06,
        0xff21..0xff3a,
        0xff41..0xff5a,
    )

private fun Char.hasInk() =
    !isWhitespace() && Character.getType(this) != Character.FORMAT.toInt() && !isISOControl()

// فیلتر روی نام اصلی و پیش از استخراج نام فارسی و بارگیری پوستر اجرا می‌شود.
fun visibleTitle(title: String): Boolean {
    if (title.none { it.hasInk() }) return false
    var hasArabic = false
    for (c in title) if (c.isLetter()) {
        if (latin.any { c.code in it }) return true
        if (arabic.any { c.code in it }) hasArabic = true
    }
    return !hasArabic
}

fun visibleCountry(s: String) =
    s.lowercase(Locale.ROOT)
        .filterNot { it.isWhitespace() || it in "\u200c\u200f\u200e\u0640\u0650\u064e\u064f" }
        .replace('ي', 'ی') !in
        setOf(
            "",
            "iran",
            "ایران",
            "ایراناسلامی",
            "جمهوریاسلامیایران",
            "islamicrepublicofiran",
            "iran,islamicrepublicof",
            "iran(islamicrepublicof)",
        )

fun field(text: String, vararg keys: String): String {
    for (line in text.lineSequence()) {
        val n = line.indexOfAny(charArrayOf(':', '：'))
        if (n < 0 || keys.none { line.substring(0, n).trim().startsWith(it) }) continue
        val value = line.substring(n + 1).trim()
        if (value.any { it.hasInk() }) return value
    }
    return ""
}

fun story(text: String): String {
    val lines = mutableListOf<String>()
    var found = false
    var fallback = ""
    for (s in text.lineSequence().map { it.trim() }.filter { it.isNotBlank() }) {
        val i = s.indexOfAny(charArrayOf(':', '：'))
        if (
            listOf("خلاصه", "داستان فیلم", "داستان سریال", "Synopsis", "درباره فیلم")
                .any(s::startsWith)
        ) {
            found = true
            if (i >= 0) lines.add(s.substring(i + 1).trim()) else if (s.length > 24) lines.add(s)
        } else if (listOf("زیرنویس", "دوبله", "برای تماش", "وضعیت", "دانلود").any(s::startsWith)) {
            if (found) break
        } else if (found) {
            if (i in 0..18) break
            lines.add(s)
        } else if (fallback.isEmpty() && i < 0) fallback = s
    }
    return lines.joinToString(" ").trim().ifEmpty { fallback }
}

data class Tag(val id: Long, val title: String, val image: String = "")

fun tags(a: JSONArray?) =
    a.objects()
        .map { Tag(it.optLong("id"), it.txt("title"), it.txt("image")) }
        .filter { it.title.isNotBlank() }

data class Source(
    val url: String,
    val quality: String = "",
    val type: String = "",
    val id: Long = 0,
) {
    val teaser
        get() = quality.contains("تیزر") || quality.contains("trailer", true)

    val label
        get() = (quality.ifBlank { "خودکار" } + "   " + type.uppercase(Locale.ROOT)).trim()

    private val path
        get() = url.substringBefore('?').substringBefore('#')

    val hls
        get() = type.lowercase(Locale.ROOT) in listOf("hls", "m3u8") || path.endsWith(".m3u8", true)

    val dash
        get() = type.lowercase(Locale.ROOT) in listOf("dash", "mpd") || path.endsWith(".mpd", true)

    val direct
        get() = !hls && !dash && web(url)

    fun json() =
        JSONObject().put("id", id).put("url", url).put("quality", quality).put("type", type)
}

fun sources(o: JSONObject) =
    o.optJSONArray("sources")
        .objects()
        .map { Source(webUrl(it.txt("url")), it.txt("quality"), it.txt("type"), it.optLong("id")) }
        .filter { web(it.url) }

class Film
private constructor(
    private val obj: JSONObject,
    val id: Long,
    val kind: String,
    val title: String,
) {
    val desc = obj.txt("description")
    val year = obj.optInt("year")
    val duration = obj.txt("duration")
    val image = obj.txt("image")
    val backdrop = obj.txt("cover").ifBlank { image }
    val genres = tags(obj.optJSONArray("genres"))
    val countries = tags(obj.optJSONArray("country") ?: obj.optJSONArray("countries"))
    val links = sources(obj)
    val key = "$kind:$id"
    val series = kind != "movie"
    val name by lazy {
        field(desc, "نام پارسی", "نام فارسی", "عنوان فارسی", "عنوان پارسی").ifBlank { title }
    }
    val synopsis by lazy { story(desc) }
    val score =
        obj.optDouble("imdb", 0.0)
            .takeIf { it > 0 && it.isFinite() }
            ?.let { String.format(Locale.US, "%.1f", it) }
            .orEmpty()
    val facts by lazy {
        buildList {
            if (year > 0) add(year.toString())
            if (duration.isNotBlank() && duration != "N/A") add(duration.replace("min", "دقیقه"))
            addAll(genres.take(3).map { it.title })
            if (isEmpty()) add(if (series) "سریال" else "فیلم")
        }
    }

    fun clipboard() =
        buildList {
                add(name)
                if (name != title) add(title)
                val info = facts.toMutableList()
                if (score.isNotEmpty()) info.add("IMDb $score/10")
                if (countries.isNotEmpty()) info.add(countries.joinToString("، ") { it.title })
                add(info.joinToString("   •   "))
                if (desc.isNotBlank()) add("\n$desc")
            }
            .joinToString("\n")

    fun item(i: Int = links.indexOfFirst { !it.teaser }.coerceAtLeast(0)): Item {
        val trailer = links.getOrNull(i)?.teaser == true
        return Item(
            if (trailer) "$key:trailer" else key,
            if (trailer) "تیزر · $name" else name,
            links,
            i,
            backdrop,
        )
    }

    fun json(): JSONObject {
        fun List<Tag>.encode() =
            map { JSONObject().put("id", it.id).put("title", it.title).put("image", it.image) }
                .array()
        return JSONObject()
            .put("id", id)
            .put("type", kind)
            .put("title", title)
            .put("description", desc)
            .put("year", year)
            .put("imdb", score.toDoubleOrNull() ?: 0.0)
            .put("duration", duration)
            .put("rating", obj.optDouble("rating", 0.0).takeIf { it.isFinite() } ?: 0.0)
            .put("image", image)
            .put("cover", obj.txt("cover"))
            .put("genres", genres.encode())
            .put("country", countries.encode())
            .put("sources", links.map(Source::json).array())
    }

    companion object {
        fun read(o: JSONObject, hint: String = ""): Film? {
            val kind = o.txt("type").ifEmpty { hint }
            val id = o.optLong("id")
            val title = o.txt("title")
            if (kind !in listOf("movie", "serie", "series") || id <= 0 || !visibleTitle(title))
                return null
            return Film(o, id, kind, title)
        }
    }
}

fun films(a: JSONArray, hint: String = "") =
    a.objects().mapNotNull { Film.read(it, hint) }.distinctBy { it.key }

data class Episode(
    val id: Long,
    val title: String,
    val desc: String,
    val duration: String,
    val image: String,
    val links: List<Source>,
)

data class Season(val title: String, val episodes: List<Episode>)

fun seasons(a: JSONArray) =
    a.objects().mapIndexed { si, s ->
        Season(
            s.txt("title").ifEmpty { "فصل ${si+1}" },
            s.optJSONArray("episodes").objects().mapIndexed { ei, e ->
                Episode(
                    e.optLong("id"),
                    e.txt("title").ifEmpty { "قسمت ${ei+1}" },
                    e.txt("description"),
                    e.txt("duration"),
                    e.txt("image"),
                    sources(e),
                )
            },
        )
    }

data class Item(
    val key: String,
    val title: String,
    val links: List<Source>,
    val selected: Int = 0,
    val art: String = "",
    val local: String = "",
    val parent: Long = 0,
) {
    val source
        get() = links.getOrNull(selected)

    val address
        get() = local.ifEmpty { source?.url.orEmpty() }

    fun json() =
        JSONObject()
            .put("key", key)
            .put("title", title)
            .put("index", selected)
            .put("sources", links.map(Source::json).array())
            .put("art", art)
            .put("local", local)
            .put("parent", parent)

    companion object {
        fun read(o: JSONObject) =
            Item(
                o.txt("key"),
                o.txt("title"),
                sources(o),
                o.optInt("index"),
                o.txt("art"),
                o.txt("local"),
                o.optLong("parent"),
            )
    }
}

fun queue(f: Film, seasons: List<Season>) = buildList {
    seasons.forEachIndexed { si, s ->
        s.episodes.forEachIndexed { ei, e ->
            if (e.links.isNotEmpty()) {
                val key = if (e.id > 0) e.id.toString() else "$si-$ei"
                add(
                    Item(
                        "${f.key}:episode:$key",
                        "${f.name} · ${s.title} · ${e.title}",
                        e.links,
                        art = e.image.ifBlank { f.backdrop },
                        parent = f.id,
                    )
                )
            }
        }
    }
}

data class Resume(val item: Item, val position: Long, val duration: Long) {
    val start
        get() = if (duration > 0 && position >= duration - 15000) 0L else position.coerceAtLeast(0)

    val percent
        get() = if (duration > 0) (position * 100.0 / duration).toInt().coerceIn(0, 100) else 0

    fun json() =
        JSONObject().put("item", item.json()).put("position", position).put("duration", duration)
}

fun clock(ms: Long): String {
    val t = ms.coerceAtLeast(0) / 1000
    return (if (t >= 3600) "${t/3600}:" else "") +
        String.format(Locale.US, "%02d:%02d", (t / 60) % 60, t % 60)
}
