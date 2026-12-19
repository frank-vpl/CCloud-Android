package com.hosseinpira.ccloud

import android.app.*
import android.content.Intent
import android.os.*
import androidx.core.content.FileProvider
import java.io.*
import java.net.HttpURLConnection
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executors
import org.json.*

enum class Status(val title: String) {
    WAIT("در صف"),
    RUN("در حال دریافت"),
    STOP("در حال توقف"),
    PAUSE("متوقف"),
    ERROR("ناموفق"),
    DONE("کامل"),
    REMOVE("در حال حذف"),
}

fun sizeText(n: Long): String {
    val mb = n / 1048576.0
    return if (mb > 1024) String.format(Locale.US, "%.2f گیگابایت", mb / 1024)
    else if (mb >= 1) String.format(Locale.US, "%.1f مگابایت", mb) else "${n/1024} کیلوبایت"
}

fun safeName(s: String) =
    s.replace(Regex("""[\\/:*?"<>|\p{Cntrl}]"""), "_").trim(' ', '.').take(120)

class Job(
    val id: String,
    val title: String,
    val url: String,
    val quality: String,
    val file: File,
    @Volatile var state: Status = Status.WAIT,
) {
    val part = File(file.parentFile, ".ccloud-$id.part")
    @Volatile var bytes = if (state == Status.DONE) file.length() else part.length()
    @Volatile var total = 0L
    @Volatile var speed = 0L
    @Volatile var validator = ""
    @Volatile var problem = ""
    @Volatile var socket: HttpURLConnection? = null
    val busy
        get() = state in listOf(Status.RUN, Status.STOP, Status.REMOVE)

    val active
        get() = busy || state == Status.WAIT

    val progress
        get() = if (total > 0) (bytes * 100.0 / total).toInt().coerceIn(0, 100) else 0

    fun summary(): String =
        buildList {
                add(quality)
                add(state.title)
                add(
                    if (total > 0 && state != Status.DONE) "${progress}٪ از ${sizeText(total)}"
                    else sizeText(bytes)
                )
                if (state == Status.RUN && speed > 0) {
                    add("${sizeText(speed)} در ثانیه")
                    if (total > bytes) add("${clock((total-bytes)*1000/speed)} مانده")
                }
                if (state == Status.ERROR) add(problem)
            }
            .joinToString("   ·   ")

    fun json() =
        JSONObject()
            .put("id", id)
            .put("title", title)
            .put("quality", quality)
            .put("name", file.name)
            .put("done", state == Status.DONE)
            .put("total", total)
            .put("validator", validator)
            .put("url", if (state == Status.DONE) "" else url)

    fun item(app: CCloud) =
        Item(
            "download:$id",
            title,
            emptyList(),
            local = FileProvider.getUriForFile(app, app.packageName + ".media", file).toString(),
        )
}

class TransferError(val reason: String) : IOException(reason)

// در پاسخ ناقص تنها بازه‌ای مجاز است که دقیقاً از انتهای دادهٔ موجود شروع شود.
fun transfer(j: Job, headers: () -> Unit = {}) {
    if (!Source(j.url).direct) throw TransferError("لینک مستقیم معتبر نیست")
    val actual = j.part.length()
    for (attempt in 0..1) {
        if (j.state != Status.RUN) return
        var offset = if (attempt == 0) actual else 0L
        val c = connection(j.url)
        j.socket = c
        try {
            c.setRequestProperty("Accept-Encoding", "identity")
            if (offset > 0) {
                c.setRequestProperty("Range", "bytes=$offset-")
                if (j.validator.isNotEmpty()) c.setRequestProperty("If-Range", j.validator)
            }
            val code = c.responseCode
            if (offset > 0 && code in listOf(412, 416)) continue
            if (code !in listOf(200, 206)) throw TransferError("خطای سرور $code")
            val type = c.contentType.orEmpty().lowercase(Locale.ROOT)
            if (
                listOf("mpegurl", "dash+xml", "text/html", "application/json").any {
                    type.contains(it)
                } || !Source(c.url.toString()).direct
            )
                throw TransferError("این منبع فایل ویدیویی مستقیم نیست")
            val length = c.getHeaderField("Content-Length")?.toLongOrNull() ?: -1L
            val etag =
                c.getHeaderField("ETag")?.takeUnless { it.startsWith("W/") }
                    ?: c.getHeaderField("Last-Modified").orEmpty()
            var total = length
            if (code == 206) {
                val parts =
                    Regex("""bytes (\d+)-(\d+)/(\d+)""", RegexOption.IGNORE_CASE)
                        .matchEntire(c.getHeaderField("Content-Range").orEmpty().trim())
                        ?.groupValues
                val first = parts?.get(1)?.toLongOrNull()
                val last = parts?.get(2)?.toLongOrNull()
                total = parts?.get(3)?.toLongOrNull() ?: -1L
                if (
                    first != offset ||
                        last == null ||
                        last < offset ||
                        last + 1 != total ||
                        (length >= 0 && length != total - offset) ||
                        (offset > 0 && j.total > 0 && total != j.total) ||
                        (offset > 0 &&
                            j.validator.isNotEmpty() &&
                            etag.isNotEmpty() &&
                            etag != j.validator)
                ) {
                    if (offset > 0) continue
                    throw TransferError("بازهٔ نادرست")
                }
            } else offset = 0
            if (length == 0L) throw TransferError("فایل خالی است")
            c.inputStream.buffered(65536).use { input ->
                val buffer = ByteArray(65536)
                var n = input.read(buffer)
                if (n <= 0) throw TransferError("دریافت ناقص")
                val part =
                    String(buffer, 0, minOf(300, n), Charsets.UTF_8)
                        .trimStart('\uFEFF', ' ', '\n', '\r')
                if (
                    offset == 0L &&
                        (part.startsWith("#EXTM3U") ||
                            part.contains("<MPD") ||
                            part.startsWith("<html", true))
                )
                    throw TransferError("این منبع فقط برای پخش است")
                if (j.state != Status.RUN) return
                FileOutputStream(j.part, offset > 0).use { output ->
                    j.bytes = offset
                    j.total = total
                    j.validator = etag
                    headers()
                    var time = System.nanoTime()
                    var start = offset
                    while (n >= 0) {
                        if (j.state != Status.RUN) return
                        output.write(buffer, 0, n)
                        j.bytes += n
                        val elapsed = System.nanoTime() - time
                        if (elapsed > 500_000_000) {
                            j.speed = ((j.bytes - start) * 1e9 / elapsed).toLong()
                            start = j.bytes
                            time = System.nanoTime()
                        }
                        n = input.read(buffer)
                    }
                    output.fd.sync()
                }
            }
            if (j.bytes <= 0 || j.part.length() != j.bytes || (total > 0 && total != j.bytes))
                throw TransferError("دریافت ناقص")
            return
        } finally {
            j.socket = null
            c.disconnect()
        }
    }
    throw TransferError("محدودهٔ فایل معتبر نیست")
}

class Transfers(private val app: CCloud) {
    private val prefs = app.getSharedPreferences("transfers", 0)
    val dir =
        File(
                app.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
                    ?: File(app.filesDir, "Movies"),
                "CCloud",
            )
            .apply { mkdirs() }
    private val pool = Executors.newFixedThreadPool(2)
    val jobs = mutableListOf<Job>()
    var onChange: (() -> Unit)? = null
    var service: TransferService? = null

    init {
        runCatching { JSONArray(prefs.getString("queue", "[]")).objects() }
            .getOrDefault(emptyList())
            .forEach { o ->
                val file = File(dir, o.txt("name"))
                val id = o.txt("id")
                if (
                    file.parentFile == dir &&
                        id.matches(Regex("[a-f0-9-]+")) &&
                        file.name !in listOf(".", "..")
                ) {
                    val j =
                        Job(
                            id,
                            o.txt("title"),
                            o.txt("url"),
                            o.txt("quality"),
                            file,
                            if (o.optBoolean("done")) Status.DONE else Status.PAUSE,
                        )
                    j.total = o.optLong("total")
                    j.validator = o.txt("validator")
                    if (
                        j.state == Status.PAUSE &&
                            !j.part.exists() &&
                            file.exists() &&
                            file.length() > 0
                    ) {
                        j.state = Status.DONE
                        j.bytes = file.length()
                    }
                    jobs.add(j)
                }
            }
    }

    private fun save() {
        prefs.edit().putString("queue", jobs.map(Job::json).array().toString()).apply()
    }

    fun enqueue(title: String, source: Source, name: String): String? {
        val clean = safeName(name)
        if (!source.direct) return "این منبع فقط برای پخش است"
        if (clean.isBlank()) return "نام فایل معتبر نیست"
        val file = File(dir, clean)
        if (
            file.exists() ||
                jobs.any {
                    it.file.name.equals(clean, true) ||
                        it.url == source.url && it.state != Status.DONE
                }
        )
            return "نام یا لینک تکراری است"
        jobs.add(0, Job(UUID.randomUUID().toString(), title, source.url, source.label, file))
        start()
        return null
    }

    private fun start() {
        save()
        if (service != null) {
            pump()
            return
        }
        val intent = Intent(app, TransferService::class.java)
        try {
            if (Build.VERSION.SDK_INT >= 26) app.startForegroundService(intent)
            else app.startService(intent)
        } catch (_: Exception) {
            pause(null)
        }
    }

    fun pause(one: Job?) {
        jobs
            .filter { one == null || it === one }
            .forEach { j ->
                if (j.state == Status.WAIT) j.state = Status.PAUSE
                else if (j.state == Status.RUN) {
                    j.state = Status.STOP
                    cancel(j)
                }
            }
        pump()
    }

    private fun cancel(j: Job) {
        val c = j.socket
        app.io.execute { runCatching { c?.disconnect() } }
    }

    fun resume(one: Job?) {
        jobs
            .filter {
                (one == null || it === one) &&
                    (it.state == Status.PAUSE || it.state == Status.ERROR)
            }
            .forEach {
                it.state = Status.WAIT
                it.problem = ""
            }
        start()
    }

    fun remove(j: Job, delete: Boolean): Boolean {
        if (j.busy) {
            j.state = Status.REMOVE
            cancel(j)
        } else {
            val f = if (j.state == Status.DONE) j.file else j.part
            if ((delete || j.state != Status.DONE) && f.exists() && !f.delete()) return false
            jobs.remove(j)
        }
        pump()
        return true
    }

    fun pump() {
        if (service != null) {
            val available = (2 - jobs.count { it.busy }).coerceAtLeast(0)
            jobs
                .asReversed()
                .filter { it.state == Status.WAIT }
                .take(available)
                .forEach { j ->
                    j.state = Status.RUN
                    pool.execute {
                        val error =
                            runCatching { transfer(j) { app.main.post { save() } } }
                                .exceptionOrNull()
                        app.main.post {
                            j.speed = 0
                            when {
                                j.state == Status.REMOVE -> {
                                    j.state = Status.PAUSE
                                    if (!j.part.exists() || j.part.delete()) jobs.remove(j)
                                }
                                j.state == Status.STOP -> j.state = Status.PAUSE
                                error != null -> {
                                    j.state = Status.ERROR
                                    j.problem =
                                        (error as? TransferError)?.reason
                                            ?: "اتصال و فضای ذخیره را بررسی کنید"
                                }
                                !j.file.exists() && j.part.renameTo(j.file) -> j.state = Status.DONE
                                else -> {
                                    j.state = Status.ERROR
                                    j.problem = "ذخیرهٔ فایل انجام نشد"
                                }
                            }
                            pump()
                        }
                    }
                }
        }
        save()
        service?.update()
        onChange?.invoke()
    }
}

class TransferService : Service() {
    private val manager
        get() = (application as CCloud).transfers

    private var lock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?) = null

    private fun note(): Notification {
        val channel = "transfers"
        if (Build.VERSION.SDK_INT >= 26)
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(
                    NotificationChannel(channel, "دانلودها", NotificationManager.IMPORTANCE_LOW)
                )
        val builder =
            if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channel)
            else Notification.Builder(this)
        val back =
            Intent(this, MainActivity::class.java)
                .putExtra("downloads", true)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return builder
            .setContentTitle("دانلودهای CCloud")
            .setContentText("${manager.jobs.count { it.active }} دانلود فعال")
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setOngoing(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    1,
                    back,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            )
            .build()
    }

    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        startForeground(42, note())
        if (lock == null)
            lock =
                getSystemService(PowerManager::class.java)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "CCloud:download")
                    .apply { acquire(6 * 3600_000L) }
        manager.service = this
        manager.pump()
        return START_NOT_STICKY
    }

    fun update() {
        if (manager.jobs.none { it.active }) {
            manager.service = null
            stopForeground(true)
            stopSelf()
        } else startForeground(42, note())
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        manager.pause(null)
        stopSelf()
    }

    override fun onDestroy() {
        if (manager.service === this) {
            manager.service = null
            manager.pause(null)
        }
        lock?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }
}
