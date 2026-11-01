package com.musicconvert.util

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URI

/** 进入前台或手动检查时读取公开版本配置，不上传音频。 */
object UpdateChecker {

    const val DOWNLOAD_URL = "https://pan.quark.cn/s/b96c401fa924"
    const val MANIFEST_URL =
        "https://gitee.com/piaomiaozhishang/uni-audio-convert/raw/master/update.json"

    sealed interface Result {
        data class Newer(val version: String, val title: String, val announcement: String, val url: String = DOWNLOAD_URL, val forceUpdate: Boolean = false, val versionCode: Long = 0) : Result
        data class Latest(val url: String = DOWNLOAD_URL) : Result
        data class Failed(val message: String) : Result
    }

    suspend fun check(current: String, currentCode: Long = 0, sdk: Int = Int.MAX_VALUE): Result = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL("$MANIFEST_URL?t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "MusicConvert")
                setRequestProperty("Accept", "application/json")
                instanceFollowRedirects = true
            }
            val code = conn.responseCode
            currentCoroutineContext().ensureActive()
            if (code == 404) return@withContext Result.Failed("尚未发布更新配置")
            if (code != 200) return@withContext Result.Failed("服务器返回 $code")

            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val buffer = CharArray(4096)
                val body = StringBuilder()
                var size = reader.read(buffer)
                while (size >= 0) {
                    currentCoroutineContext().ensureActive()
                    body.append(buffer, 0, size)
                    require(body.length <= 64 * 1024)
                    size = reader.read(buffer)
                }
                body.toString()
            }
            currentCoroutineContext().ensureActive()
            parseManifest(text, current, currentCode, sdk)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.Failed("暂时无法检查更新，请稍后重试")
        } finally {
            conn?.disconnect()
        }
    }

    fun parseManifest(text: String, current: String, currentCode: Long = 0, sdk: Int = Int.MAX_VALUE): Result = try {
        val obj = JSONObject(text.trim().removePrefix("\uFEFF"))
        val version = ((obj.opt("versionName") ?: obj.opt("version")) as? String)?.trim().orEmpty()
        require(validVersion(version) && validVersion(current))
        val url = (obj.opt("url") as? String)?.trim() ?: DOWNLOAD_URL
        val uri = URI(url)
        require(uri.scheme in listOf("https", "http") && !uri.host.isNullOrBlank() && uri.userInfo == null)
        fun integer(key: String, fallback: Long): Long {
            if (!obj.has(key)) return fallback
            val value = obj.get(key)
            require(value is Number && value.toString().matches(Regex("[0-9]+")))
            return value.toString().toLong()
        }
        val code = integer("versionCode", 0)
        require(code in 0..2_100_000_000L)
        val minSdk = integer("minSdk", 26)
        require(minSdk in 1..Int.MAX_VALUE.toLong())
        val force = obj.opt("forceUpdate") ?: false
        require(force is Boolean)
        require(sdk >= minSdk) { "设备系统版本不支持新版" }
        if (if (code > 0 && currentCode > 0) code > currentCode else compare(version, current) > 0) {
            Result.Newer(
                version,
                (obj.opt("title") as? String)?.trim()?.takeIf { it.isNotEmpty() }?.take(80) ?: "发现新版本",
                ((obj.opt("notes") ?: obj.opt("announcement")) as? String)?.trim()?.takeIf { it.isNotEmpty() }?.take(8000)
                    ?: "新版本已发布，包含功能改进与问题修复，建议下载更新。",
                url, force, code,
            )
        } else Result.Latest(url)
    } catch (_: Exception) {
        Result.Failed("更新配置无效，请稍后重试")
    }

    private fun validVersion(version: String): Boolean =
        Regex("[vV]?[0-9]+(?:\\.[0-9]+){0,3}(?:[-+][a-zA-Z0-9.+-]+)?").matches(version) &&
            version.trimStart('v', 'V').substringBefore('-').substringBefore('+')
                .split('.').all { it.toLongOrNull() != null }

    // preview 等后缀不当作不同正式版本，避免同版本反复提醒。
    fun compare(a: String, b: String): Int {
        fun segments(v: String) = v.trim().trimStart('v', 'V')
            .substringBefore('-').substringBefore('+').split('.').map { it.toLong() }
        val left = segments(a)
        val right = segments(b)
        for (i in 0 until maxOf(left.size, right.size)) {
            val result = left.getOrElse(i) { 0 }.compareTo(right.getOrElse(i) { 0 })
            if (result != 0) return result
        }
        return 0
    }
}
