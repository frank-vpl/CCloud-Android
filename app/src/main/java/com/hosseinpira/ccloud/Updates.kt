package com.hosseinpira.ccloud

import java.io.IOException
import org.json.JSONObject

private const val REPOSITORY = "frank-vpl/CCloud-Android"
const val RELEASE_API = "https://api.github.com/repos/$REPOSITORY/releases/latest"
const val RELEASES = "https://github.com/$REPOSITORY/releases"
const val USER_AGENT = "CCloud-Android/" + BuildConfig.VERSION_NAME

class NoPublicRelease : IOException()

internal fun String.persianDigits() =
    map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")

/** فقط انتشار پایدار با برچسب عددی را در همین مخزن می‌پذیریم. */
data class AndroidRelease private constructor(val tag: String, val page: String, val apk: String?) {
    val version
        get() = tag.removePrefix("v").removePrefix("V")

    fun newerThan(installed: String): Boolean {
        val local = parts(installed)
        val remote = parts(tag)
        for (i in 0..2) if (remote[i] != local[i]) return remote[i] > local[i]
        return false
    }

    companion object {
        private val stable = Regex("""[vV]?[0-9]{1,8}\.[0-9]{1,8}(?:\.[0-9]{1,8})?""")

        private fun parts(value: String): List<Int> {
            require(stable.matches(value))
            return value.removePrefix("v").removePrefix("V").split('.').map { it.toInt() } + 0
        }

        fun read(obj: JSONObject): AndroidRelease {
            require(!obj.optBoolean("draft") && !obj.optBoolean("prerelease"))
            val tag = obj.txt("tag_name")
            require(stable.matches(tag))
            val page = "$RELEASES/tag/$tag"
            require(obj.txt("html_url") == page)
            val asset =
                obj.optJSONArray("assets").objects().firstOrNull {
                    val name = it.txt("name")
                    name.matches(
                        Regex("""[a-zA-Z0-9._-]+[-_]universal\.apk""", RegexOption.IGNORE_CASE)
                    ) && it.txt("browser_download_url") == "$RELEASES/download/$tag/$name"
                }
            return AndroidRelease(tag, page, asset?.txt("browser_download_url"))
        }
    }
}

fun MainActivity.checkForUpdate() {
    sheet("بررسی به‌روزرسانی…") { dialog -> option(dialog, "انصراف", Icon.Close) {} }
    val progress = modal ?: return
    cloud.catalog.request(Request(Kind.RELEASE), force = true) { result ->
        if (
            isDestroyed ||
                isFinishing ||
                tab != Tab.SETTINGS ||
                modal !== progress ||
                !progress.isShowing
        )
            return@request
        val release = result.getOrNull()?.release
        when {
            release == null -> {
                val message =
                    if (result.exceptionOrNull() is NoPublicRelease)
                        "هنوز انتشار عمومی در دسترس نیست"
                    else "بررسی نسخه انجام نشد"
                sheet(message) { d ->
                    option(d, "تلاش دوباره", Icon.Refresh, true) { checkForUpdate() }
                    option(d, "صفحهٔ انتشارهای اندروید", Icon.External) { browse(RELEASES) }
                }
            }
            release.newerThan(BuildConfig.VERSION_NAME) -> {
                sheet("نسخهٔ ${release.version.persianDigits()} آماده است") { d ->
                    release.apk?.let { url ->
                        option(d, "دریافت نسخهٔ جدید", Icon.Download, true) { browse(url) }
                    }
                    option(d, "مشاهدهٔ تغییرات", Icon.External) { browse(release.page) }
                }
            }
            else ->
                sheet("برنامه به‌روز است") { d ->
                    option(d, "مشاهدهٔ آخرین انتشار", Icon.External) { browse(release.page) }
                }
        }
    }
}
