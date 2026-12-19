package com.hosseinpira.ccloud

import android.app.Application
import android.content.SharedPreferences
import android.graphics.*
import android.os.*
import android.util.LruCache
import android.widget.ImageView
import java.io.File
import java.lang.ref.WeakReference
import java.security.MessageDigest
import java.util.concurrent.Executors
import org.json.JSONArray

class CCloud : Application() {
    val main by lazy { Handler(Looper.getMainLooper()) }
    val prefs by lazy { getSharedPreferences("preferences", MODE_PRIVATE) }
    val library by lazy { Library(getSharedPreferences("library", MODE_PRIVATE)) }
    val transfers by lazy { Transfers(this) }
    val io = Executors.newFixedThreadPool(2)
    val art by lazy { Artwork(this) }
    val book by lazy { Typeface.createFromAsset(assets, "Vazirmatn-Regular.ttf") }
    val bold by lazy { Typeface.createFromAsset(assets, "Vazirmatn-Bold.ttf") }

    fun config() =
        Connection(
            prefs.getString("root", "").orEmpty(),
            prefs.getString("key", "").orEmpty(),
            prefs.getBoolean("mirrors", true),
        )

    lateinit var catalog: Catalog

    override fun onCreate() {
        super.onCreate()
        reconnect()
    }

    fun reconnect() {
        if (::catalog.isInitialized) catalog.close()
        catalog = Catalog(config(), { main.post(it) })
    }

    var playlist: List<Item> = emptyList()

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_LOW) art.evict()
    }
}

class Library(private val prefs: SharedPreferences) {
    val favorites =
        runCatching { films(JSONArray(prefs.getString("favorites", "[]"))) }
            .getOrDefault(emptyList())
            .toMutableList()
    val history =
        runCatching {
                JSONArray(prefs.getString("history", "[]"))
                    .objects()
                    .mapNotNull { o ->
                        o.optJSONObject("item")?.let {
                            Resume(Item.read(it), o.optLong("position"), o.optLong("duration"))
                        }
                    }
                    .filter { it.item.address.isNotBlank() }
                    .take(150)
            }
            .getOrDefault(emptyList())
            .toMutableList()

    fun favorite(f: Film) = favorites.any { it.key == f.key }

    fun toggle(f: Film): Boolean {
        val add = !favorite(f)
        if (add) favorites.add(0, f) else favorites.removeAll { it.key == f.key }
        saveFavorites()
        return add
    }

    fun merge(incoming: List<Film>): Int {
        val before = favorites.size
        val known = favorites.mapTo(mutableSetOf()) { it.key }
        favorites.addAll(incoming.filter { known.add(it.key) })
        saveFavorites()
        return favorites.size - before
    }

    fun export() = favorites.map(Film::json).array().toString()

    fun saveFavorites() = prefs.edit().putString("favorites", export()).apply()

    fun remember(r: Resume) {
        if (r.position < 0) return
        history.removeAll { it.item.key == r.item.key }
        history.add(0, r)
        while (history.size > 150) history.removeAt(history.lastIndex)
        saveHistory()
    }

    fun saveHistory() =
        prefs.edit().putString("history", history.map(Resume::json).array().toString()).apply()

    fun position(key: String) = history.firstOrNull { it.item.key == key }?.start ?: 0L
}

class Artwork(private val app: CCloud) {
    val cache =
        object :
            LruCache<String, Bitmap>(
                (Runtime.getRuntime().maxMemory() / 7168).toInt().coerceIn(4096, 65536)
            ) {
            override fun sizeOf(key: String, value: Bitmap) =
                (value.byteCount / 1024).coerceAtLeast(1)
        }
    private val disk = File(app.cacheDir, "covers").apply { mkdirs() }
    private val requests = mutableMapOf<String, MutableList<WeakReference<ImageView>>>()
    private val failed = LinkedHashMap<String, Long>()
    private val pool = Executors.newFixedThreadPool(4)
    private var writes = 0

    fun evict() = cache.evictAll()

    fun bind(v: ImageView, url: String, wide: Boolean = false) {
        val key = (if (wide) "w" else "p") + url
        v.tag = key
        v.setImageDrawable(null)
        cache.get(key)?.let {
            v.setImageBitmap(it)
            return
        }
        if (!web(url) || System.currentTimeMillis() - (failed[key] ?: 0L) < 60_000) return
        requests[key]?.let {
            it.add(WeakReference(v))
            return
        }
        if (requests.size >= 150) return
        requests[key] = mutableListOf(WeakReference(v))
        pool.execute {
            val result =
                runCatching {
                        val name =
                            MessageDigest.getInstance("SHA-256")
                                .digest(url.toByteArray())
                                .joinToString("") { "%02x".format(it) }
                        val file = File(disk, name)
                        val hit =
                            file.isFile &&
                                System.currentTimeMillis() - file.lastModified() < 3 * 86400000L
                        val bytes = if (hit) file.readBytes() else getBytes(url, 12_000_000)
                        val options =
                            BitmapFactory.Options().apply {
                                inJustDecodeBounds = true
                                inSampleSize = 1
                            }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                        val cap = if (wide) 1550 else 540
                        check(options.outWidth > 0 && options.outHeight > 0)
                        while (
                            maxOf(options.outWidth, options.outHeight) / options.inSampleSize >
                                cap * 1.35
                        ) options.inSampleSize *= 2
                        options.inJustDecodeBounds = false
                        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                        if (bitmap == null) file.delete()
                        else {
                            cache.put(key, bitmap)
                            if (!hit)
                                runCatching {
                                    val tmp = File.createTempFile("poster", ".tmp", disk)
                                    tmp.writeBytes(bytes)
                                    if (!tmp.renameTo(file)) tmp.delete()
                                    trim()
                                }
                        }
                        bitmap
                    }
                    .getOrNull()
            app.main.post {
                if (result == null) {
                    failed[key] = System.currentTimeMillis()
                    if (failed.size > 100) failed.remove(failed.keys.first())
                }
                requests.remove(key)?.forEach { ref ->
                    ref.get()
                        ?.takeIf { it.tag == key && result != null }
                        ?.apply {
                            alpha = 0f
                            setImageBitmap(result)
                            animate().alpha(1f).setDuration(240).start()
                        }
                }
            }
        }
    }

    @Synchronized
    private fun trim() {
        if (writes++ % 10 != 0) return
        var size = 0L
        disk
            .listFiles()
            ?.filter { it.extension != "tmp" }
            ?.sortedByDescending { it.lastModified() }
            ?.forEach {
                size += it.length()
                if (size > 96_000_000) it.delete()
            }
    }
}

// فقط تصویرهای قابل مشاهده را نگه می‌داریم تا مرور فهرست طولانی حافظه را پر نکند.
class Cover(private val stage: Stage, private val url: String, private val wide: Boolean) :
    ImageView(stage) {
    private var requested = false
    private val visible = Rect()
    private val reclaim =
        object : Runnable {
            override fun run() {
                if (!isAttachedToWindow) return
                if (!getGlobalVisibleRect(visible)) {
                    tag = null
                    setImageDrawable(null)
                    requested = false
                } else if (drawable == null) {
                    requested = false
                    postInvalidateDelayed(60_000L)
                } else postDelayed(this, 3000L)
            }
        }

    init {
        scaleType = ScaleType.CENTER_CROP
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setWillNotDraw(false)
    }

    override fun onDraw(canvas: Canvas) {
        if (!requested && url.isNotBlank()) {
            requested = true
            stage.cloud.art.bind(this, url, wide)
            removeCallbacks(reclaim)
            postDelayed(reclaim, 4000L)
        }
        super.onDraw(canvas)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(reclaim)
        tag = null
        requested = false
        setImageDrawable(null)
        super.onDetachedFromWindow()
    }
}
