package com.hosseinpira.ccloud

import java.io.*
import java.net.*
import java.util.concurrent.Executors
import org.json.*

const val UPSTREAM = "https://server-hi-speed-iran.info/api"
private const val PUBLIC_CLIENT = "4F5A9C3D9A86FA54EACEDDD635185"
private val fallbacks = listOf("https://hostinnegar.com/api", "https://windowsdiba.info/api")

data class Connection(val root: String = "", val key: String = "", val mirrors: Boolean = true) {
    val roots
        get() =
            if (root.isNotBlank()) listOf(root.trim().trimEnd('/'))
            else listOf(UPSTREAM) + if (mirrors && key.isBlank()) fallbacks else emptyList()

    val client
        get() = key.trim().ifEmpty { PUBLIC_CLIENT }

    fun valid() =
        root.isBlank() ||
            web(root.trim()) && URI(root.trim()).run { rawQuery == null && rawFragment == null }
}

enum class Kind {
    MOVIE,
    SERIES,
    COUNTRY,
    SEARCH,
    COUNTRIES,
    GENRES,
    SEASONS,
    RELEASE,
}

enum class Order(val api: String, val label: String) {
    LATEST("created", "تازه‌ترین"),
    YEAR("year", "سال ساخت"),
    IMDB("imdb", "امتیاز"),
}

private fun encoded(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

data class Request(
    val kind: Kind,
    val id: Long = 0,
    val order: Order = Order.LATEST,
    val page: Int = 0,
    val term: String = "",
) {
    fun path(key: String): String {
        val k = encoded(key)
        return when (kind) {
            Kind.MOVIE -> "movie/by/filtres/$id/${order.api}/$page/$k/"
            Kind.SERIES -> "serie/by/filtres/$id/${order.api}/$page/$k/"
            Kind.COUNTRY -> "poster/by/filtres/0/$id/${order.api}/$page/$k/"
            Kind.SEARCH -> "search/${encoded(term.trim())}/$k/"
            Kind.COUNTRIES -> "country/all/$k/"
            Kind.GENRES -> "genre/all/$k/"
            Kind.SEASONS -> "season/by/serie/$id/$k/"
            Kind.RELEASE -> RELEASE_API
        }
    }

    fun parse(body: String): Page {
        if (kind == Kind.RELEASE) {
            return Page(release = AndroidRelease.read(JSONObject(body)))
        }
        val a =
            if (kind == Kind.SEARCH) JSONObject(body).getJSONArray("posters") else JSONArray(body)
        require(a.length() == 0 || a.objects().isNotEmpty())
        return when (kind) {
            Kind.SEASONS -> Page(seasons = seasons(a))
            Kind.COUNTRIES,
            Kind.GENRES ->
                Page(
                    tags =
                        tags(a)
                            .filter {
                                it.id > 0 && (kind != Kind.COUNTRIES || visibleCountry(it.title))
                            }
                            .distinctBy { it.id }
                            .sortedBy { it.title }
                )
            else ->
                Page(
                    films =
                        films(
                            a,
                            when (kind) {
                                Kind.MOVIE -> "movie"
                                Kind.SERIES -> "serie"
                                else -> ""
                            },
                        )
                )
        }
    }
}

data class Page(
    val films: List<Film> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val seasons: List<Season> = emptyList(),
    val release: AndroidRelease? = null,
)

fun InputStream.bounded(max: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(16384)
    while (true) {
        val count = read(buffer)
        if (count < 0) break
        if (out.size() + count > max) throw IOException()
        out.write(buffer, 0, count)
    }
    return out.toByteArray()
}

fun connection(url: String): HttpURLConnection {
    require(web(url))
    return (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 8000
        readTimeout = 22000
        setRequestProperty("User-Agent", USER_AGENT)
        if (url == RELEASE_API) {
            setRequestProperty("Accept", "application/vnd.github+json")
            useCaches = false
        }
    }
}

fun getBytes(url: String, max: Int): ByteArray {
    val c = connection(url)
    return try {
        if (url == RELEASE_API && c.responseCode == 404) throw NoPublicRelease()
        if (c.responseCode !in 200..299 || c.contentLength > max) throw IOException()
        c.inputStream.use { it.bounded(max) }
    } finally {
        c.disconnect()
    }
}

class Catalog(
    private val config: Connection,
    private val deliver: (() -> Unit) -> Unit,
    private val fetch: (String) -> String = { getBytes(it, 16_000_000).toString(Charsets.UTF_8) },
    private val now: () -> Long = { System.nanoTime() / 1_000_000 },
) {
    private val pool =
        Executors.newFixedThreadPool(4) { r -> Thread(r, "Catalog").apply { isDaemon = true } }
    private val cache = LinkedHashMap<Request, Pair<Long, Page>>()
    private val waiting = mutableMapOf<Request, MutableList<(Result<Page>) -> Unit>>()

    private fun load(q: Request): Page {
        // نشانی، شناسه و سرورهای فهرست هرگز وارد درخواست به‌روزرسانی نمی‌شوند.
        if (q.kind == Kind.RELEASE) return q.parse(fetch(RELEASE_API))
        val urls = config.roots.map { "$it/${q.path(config.client)}" }
        for (u in urls) {
            try {
                return q.parse(fetch(u))
            } catch (_: Exception) {
                /* بررسی سرور بعدی */
            }
        }
        throw IOException("اتصال به فهرست برقرار نشد")
    }

    @Synchronized
    fun request(q: Request, force: Boolean = false, callback: (Result<Page>) -> Unit) {
        if (force) cache.remove(q)
        val hit = cache[q]
        if (hit != null && now() - hit.first < 120000) {
            deliver { callback(Result.success(hit.second)) }
            return
        }
        waiting[q]?.let {
            it.add(callback)
            return
        }
        waiting[q] = mutableListOf(callback)
        pool.execute {
            val result = runCatching { load(q) }
            val listeners =
                synchronized(this) {
                    result.getOrNull()?.let { data ->
                        if (
                            (q.kind in listOf(Kind.MOVIE, Kind.SERIES) &&
                                q.page == 0 &&
                                data.films.isNotEmpty()) ||
                                data.seasons.any { it.episodes.isNotEmpty() }
                        ) {
                            cache.remove(q)
                            cache[q] = now() to data
                            while (cache.size > 10) cache.remove(cache.keys.first())
                        }
                    }
                    waiting.remove(q).orEmpty().toList()
                }
            deliver { listeners.forEach { it(result) } }
        }
    }

    @Synchronized
    fun close() {
        waiting.clear()
        cache.clear()
        pool.shutdownNow()
    }
}
