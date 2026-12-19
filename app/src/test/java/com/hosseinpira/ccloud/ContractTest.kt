package com.hosseinpira.ccloud

import com.sun.net.httpserver.HttpServer
import java.io.File
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.concurrent.*
import java.util.concurrent.atomic.AtomicInteger
import org.json.*
import org.junit.*
import org.junit.Assert.*

class ContractTest {
    private fun release(tag: String): AndroidRelease {
        val body = """{"tag_name":"$tag","html_url":"$RELEASES/tag/$tag"}"""
        return Request(Kind.RELEASE).parse(body).release!!
    }

    @Test
    fun releaseVersionsComparedAsNumbers() {
        assertTrue(release("v2.10.0").newerThan("2.9.12"))
        assertTrue(release("2.2.10").newerThan("2.2.9"))
        assertTrue(release("V3.0").newerThan("2.12.100"))
        assertFalse(release("2.2.5").newerThan("2.2.5"))
        assertFalse(release("2.5").newerThan("2.5.0"))
        assertFalse(release("v2.2.4").newerThan("2.2.5"))
    }

    @Test
    fun rejectUnexpectedTagOrReleasePage() {
        for (value in listOf("", "2.2.7-alpha", "2.2.7/../", "beta", "v2.v8.1", "v3.0.0?x")) {
            assertThrows(IllegalArgumentException::class.java) { release(value) }
        }
        for (suffix in listOf(""","prerelease":true""", ""","draft":true""")) {
            assertThrows(IllegalArgumentException::class.java) {
                Request(Kind.RELEASE)
                    .parse("""{"tag_name":"v3.0.0","html_url":"$RELEASES/tag/v3.0.0"$suffix}""")
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            Request(Kind.RELEASE)
                .parse(
                    """{"tag_name":"v2.6.0","html_url":"https://example.org/releases/tag/v2.6.0"}"""
                )
        }
    }

    @Test
    fun onlyUniversalApkInCurrentRelease() {
        val tag = "v2.2.7"
        val name = "CCloud-2.2.7-universal.apk"
        val url = "$RELEASES/download/$tag/$name"
        val data = JSONObject().put("tag_name", tag).put("html_url", "$RELEASES/tag/$tag")
        fun change(value: String, filename: String = name) =
            AndroidRelease.read(
                data.put(
                    "assets",
                    JSONArray()
                        .put(JSONObject().put("name", filename).put("browser_download_url", value)),
                )
            )
        assertNull(AndroidRelease.read(data).apk)
        assertNull(change(url.replace("v2.2.7", "v2.2.5")).apk)
        assertNull(change(url.replace("github.com", "example.org")).apk)
        assertNull(
            change(url.replace("universal", "arm64"), name.replace("universal", "arm64")).apk
        )
        assertEquals(url, change(url).apk)
    }

    @Test
    fun releaseNeverUsesTheCatalogServerOrPrivateKey() {
        val calls = mutableListOf<String>()
        val results = LinkedBlockingQueue<Result<Page>>()
        val path = "https://api.github.com/repos/frank-vpl/CCloud-Android/releases/latest"
        assertEquals(path, Request(Kind.RELEASE).path("hidden"))
        val catalog =
            Catalog(
                Connection("https://example.org", "hidden"),
                { it() },
                {
                    calls.add(it)
                    throw NoPublicRelease()
                },
            )
        try {
            catalog.request(Request(Kind.RELEASE)) { results.add(it) }
            assertTrue(results.poll(5, TimeUnit.SECONDS)!!.exceptionOrNull() is NoPublicRelease)
            assertEquals(listOf(path), calls)
        } finally {
            catalog.close()
        }
    }

    @Test
    fun originalTitleRules() {
        for (title in
            listOf(
                "",
                " ",
                "\u200c\u200f",
                "به روزرسانی(نصب کنار نسخه قبلی)",
                "فیلم",
                "فيلم عربي",
                "اعلام جنگ آخرین شاگرد",
                "فیلم 123",
            )) assertFalse(title, visibleTitle(title))
        for (title in
            listOf(
                "Night 12",
                "Dune Part Three ( نسخه پرده ای )",
                "Soul Patrol · گشت روح",
                "Kampfansage Der letzte Schüler",
                "東京物語",
                "Начало",
            )) assertTrue(title, visibleTitle(title))
    }

    @Test
    fun noHiddenMediaEntersLists() {
        val records =
            """[{"id":1,"title":"Night"},{"id":2,"title":"فیلم"},{"id":3,"title":"Night · شب"},{"id":4,"title":"  "},{"id":5,"type":"tv","title":"Test"},null,{"id":1,"title":"Night"}]"""
        for (kind in listOf(Kind.MOVIE, Kind.SERIES)) assertEquals(
            listOf(1L, 3L),
            Request(kind).parse(records).films.map { it.id },
        )
        val search =
            """{"posters":[{"id":5,"type":"movie","title":"شب"},{"id":6,"type":"series","title":"Day"}]}"""
        assertEquals("Day", Request(Kind.SEARCH).parse(search).films.single().title)
        assertTrue(films(JSONArray("""[{"type":"movie","id":1,"title":"فیلم"}]""")).isEmpty())
    }

    @Test
    fun persianFieldsAndOriginalFallback() {
        val o = JSONObject().put("title", "Night").put("id", 2).put("type", "movie")
        o.put(
            "description",
            "نام پارسی سریال： شب روشن\r\nخلاصه داستان :\n\nداستان قسمت 12\nدر شهر لندن.\nزیرنویس چسبیده",
        )
        val f = Film.read(o)!!
        assertEquals("شب روشن", f.name)
        assertEquals("داستان قسمت 12 در شهر لندن.", f.synopsis)
        assertTrue(f.clipboard().startsWith("شب روشن\nNight\n"))
        for (s in listOf("نام فارسی:   ", "عنوان پارسی: \u200c", "خلاصه: روز")) {
            o.put("description", s)
            assertEquals("Night", Film.read(o)!!.name)
        }
    }

    @Test
    fun countriesAndMetadata() {
        for (s in
            listOf(
                "ایران",
                " ايران ",
                "Iran",
                "IRAN",
                "Islamic Republic of Iran",
                "جمهوری اسلامی ایران",
            )) assertFalse(visibleCountry(s))
        for (s in
            listOf("عراق", "Iranian diaspora", "Ireland", "United States", "آلمان")) assertTrue(
            visibleCountry(s)
        )
        val f =
            films(
                    JSONArray(
                        """[{"id":1,"type":"serie","title":"Night","country":[{"id":2,"title":"ایران"}]}]"""
                    )
                )
                .first()
        assertTrue(f.clipboard().contains("ایران"))
    }

    @Test
    fun queueSkipsOnlyUnplayableEpisodes() {
        val seasons =
            seasons(
                JSONArray(
                    """[{"episodes":[{"id":1,"description":null,"sources":[false,{"url":"https://example.org/a","quality":720}]},{"id":2,"sources":null}]},{"title":"دوم","episodes":[{"id":3,"sources":[{"url":"file:///foo"},{"url":"https://example.org/b"}]}]}]"""
                )
            )
        assertEquals(2, seasons[0].episodes.size)
        val f = Film.read(JSONObject("""{"id":12,"title":"Dark","type":"serie"}"""))!!
        val list = queue(f, seasons)
        assertEquals(listOf("serie:12:episode:1", "serie:12:episode:3"), list.map { it.key })
        assertEquals("720", list.first().source!!.quality)
        assertEquals("https://example.org/b", list.last().address)
    }

    @Test
    fun urlsAndPlaylists() {
        for (s in
            listOf(
                "file:///etc/a",
                "https://user:pwd@example.org",
                "javascript:alert(0)",
                "http:///a",
                "",
            )) assertFalse(web(s))
        assertTrue(Source("http://example.org/media.mkv?key=x").direct)
        assertFalse(Source("https://example.org/m.M3U8?token=a").direct)
        assertFalse(Source("https://example.org/m.mpd#hi").direct)
        assertFalse(Source("https://example.org/h", type = "hls").direct)
        assertFalse(safeName("../../فیلم.mkv").contains("/"))
    }

    @Test
    fun originalRoutes() {
        assertEquals(
            "movie/by/filtres/4/imdb/2/k/",
            Request(Kind.MOVIE, 4, Order.IMDB, 2).path("k"),
        )
        assertEquals("poster/by/filtres/0/5/created/0/k/", Request(Kind.COUNTRY, 5).path("k"))
        assertEquals("search/a%2Fb%20c/k/", Request(Kind.SEARCH, term = "a/b c").path("k"))
        assertEquals("season/by/serie/11/k/", Request(Kind.SEASONS, 11).path("k"))
        assertEquals(3, Connection().roots.size)
        assertEquals(
            listOf("https://example.org/api"),
            Connection("https://example.org/api/").roots,
        )
        assertEquals(1, Connection(key = "secret").roots.size)
    }

    @Test
    fun sharePendingRequestsExpiryAndRefresh() {
        var time = 0L
        val calls = AtomicInteger()
        val latch = CountDownLatch(1)
        val api =
            Catalog(
                Connection("https://example.org"),
                { it() },
                {
                    calls.incrementAndGet()
                    latch.await(3, TimeUnit.SECONDS)
                    """[{"id":2,"title":"Dark"}]"""
                },
                { time },
            )
        try {
            val q = Request(Kind.MOVIE)
            val results = LinkedBlockingQueue<Result<Page>>()
            fun request(refresh: Boolean = false) {
                api.request(q, refresh) { results.put(it) }
            }
            fun verify() =
                assertEquals(2L, results.poll(4, TimeUnit.SECONDS)!!.getOrThrow().films.single().id)
            request()
            request()
            latch.countDown()
            verify()
            verify()
            assertEquals(1, calls.get())
            time = 119999
            request()
            verify()
            assertEquals(1, calls.get())
            time = 120000
            request()
            verify()
            assertEquals(2, calls.get())
            request(true)
            verify()
            assertEquals(3, calls.get())
        } finally {
            api.close()
        }
    }

    @Test
    fun trailerDoesNotReplaceMainFilm() {
        val film =
            films(
                    JSONArray(
                        """[{"id":4,"type":"movie","title":"Film","sources":[{"quality":"تیزر","url":"https://example.org/t"},{"url":"https://example.org/m"}]}]"""
                    )
                )
                .single()
        assertEquals("https://example.org/m", film.item().address)
        assertNotEquals(film.key, film.item(0).key)
    }

    @Test
    fun resumeBoundary() {
        val item = Item("k", "t", emptyList())
        assertEquals(84999L, Resume(item, 84999, 100000).start)
        assertEquals(0L, Resume(item, 85000, 100000).start)
        assertEquals(7000L, Resume(item, 7000, 0).start)
    }

    private fun transferCase(code: Int, invalid: Boolean = false) {
        val bytes = ByteArray(217000) { (it * 53).toByte() }
        val dir = Files.createTempDirectory("film").toFile()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val headers = CopyOnWriteArrayList<String>()
        server.createContext("/film") { h ->
            try {
                val range = h.requestHeaders.getFirst("Range")
                headers.add("$range/${h.requestHeaders.getFirst("If-Range")}")
                val status = if (range == null) 200 else code
                val from = if (status == 206) 901 else 0
                if (status == 206)
                    h.responseHeaders.add(
                        "Content-Range",
                        "bytes ${if (invalid) 7 else from}-${bytes.size-1}/${bytes.size}",
                    )
                h.responseHeaders.add("ETag", "\"a\"")
                if (status >= 400) h.sendResponseHeaders(status, -1)
                else {
                    h.sendResponseHeaders(status, (bytes.size - from).toLong())
                    h.responseBody.use { it.write(bytes, from, bytes.size - from) }
                }
            } finally {
                h.close()
            }
        }
        server.start()
        try {
            val job =
                Job(
                    "1",
                    "x",
                    "http://127.0.0.1:${server.address.port}/film",
                    "",
                    File(dir, "a.mp4"),
                    Status.RUN,
                )
            job.part.writeBytes(bytes.copyOf(901))
            job.validator = "\"a\""
            transfer(job)
            assertEquals("bytes=901-/\"a\"", headers[0])
            assertEquals(if (code >= 400 || invalid) 2 else 1, headers.size)
            assertArrayEquals(bytes, job.part.readBytes())
            assertFalse(job.file.exists())
        } finally {
            server.stop(0)
            dir.deleteRecursively()
        }
    }

    @Test fun partial206() = transferCase(206)

    @Test fun invalidRangeRestarts() = transferCase(206, true)

    @Test fun full200Restarts() = transferCase(200)

    @Test fun expired412Restarts() = transferCase(412)

    @Test fun refused416Restarts() = transferCase(416)
}
