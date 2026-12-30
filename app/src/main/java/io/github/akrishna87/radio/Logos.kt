package io.github.akrishna87.radio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.SystemClock
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/** Downloads station logos, shrunk to icon size and kept in memory while the app is open. */
object Logos {
    private val cache = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    /** Links that couldn't be loaded and when, so they aren't tried again on every scroll. */
    private val failed = ConcurrentHashMap<String, Long>()
    private const val RETRY_AFTER_MS = 5 * 60_000L
    private val downloads = Semaphore(6)
    private const val MAX_BYTES = 2 * 1024 * 1024

    fun cached(url: String): Bitmap? = cache.get(url)

    private fun failedLately(url: String) = failed[url]?.let { SystemClock.elapsedRealtime() - it < RETRY_AFTER_MS } ?: false

    /**
     * The logo's most vivid colour (as an ARGB int), for tinting the player; null when the logo is
     * all greys, black or white.
     */
    fun accentColor(bitmap: Bitmap): Int? {
        val small = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        val hsv = FloatArray(3)
        var best: Int? = null
        var bestScore = 0f
        for (y in 0 until small.height) {
            for (x in 0 until small.width) {
                val c = small.getPixel(x, y)
                if (android.graphics.Color.alpha(c) < 128) continue
                android.graphics.Color.colorToHSV(c, hsv)
                if (hsv[2] < 0.25f || hsv[2] > 0.98f && hsv[1] < 0.1f) continue
                val score = hsv[1] * (0.5f + hsv[2] / 2)
                if (score > bestScore) {
                    bestScore = score
                    best = c
                }
            }
        }
        if (small !== bitmap) small.recycle()
        return best.takeIf { bestScore > 0.3f }
    }

    /** The station's picture if it's already loaded: the user's own, the directory's, or its website's. */
    fun cachedFor(station: Station): Bitmap? =
        listOfNotNull(station.image.ifEmpty { null }, station.favicon.ifEmpty { null }, WebsiteIcons.known(station.homepage))
            .firstNotNullOfOrNull { cache.get(it) }

    /**
     * The station's picture: the one the user chose, else the directory's logo, else a logo from the
     * station's own website (found once, then remembered).
     */
    suspend fun loadFor(station: Station, sizePx: Int): Bitmap? {
        station.image.takeIf { it.isNotEmpty() }?.let { url -> load(url, sizePx)?.let { return it } }
        station.favicon.takeIf { it.isNotBlank() }?.let { url -> load(url, sizePx)?.let { return it } }
        val homepage = station.homepage
        if (!(homepage.startsWith("https://") || homepage.startsWith("http://"))) return null
        WebsiteIcons.known(homepage)?.let { url -> load(url, sizePx)?.let { return it } }
        if (WebsiteIcons.knownMissing(homepage) || failedLately(homepage)) return null
        val candidates = WebsiteIcons.candidates(homepage)
        if (candidates == null) { // offline, or the website is down: that doesn't mean it has no logo
            failed[homepage] = SystemClock.elapsedRealtime()
            return null
        }
        for (candidate in candidates) {
            val bitmap = load(candidate, sizePx) ?: continue
            WebsiteIcons.remember(homepage, candidate)
            return bitmap
        }
        WebsiteIcons.remember(homepage, null)
        return null
    }

    suspend fun load(url: String, sizePx: Int): Bitmap? {
        if (url.isBlank() || failedLately(url)) return null
        cache.get(url)?.let { return it }
        val bitmap = downloads.withPermit {
            withContext(Dispatchers.IO) { runCatching { download(url, sizePx) }.getOrNull() }
        }
        if (bitmap == null) failed[url] = SystemClock.elapsedRealtime() else cache.put(url, bitmap)
        return bitmap
    }

    private fun download(url: String, sizePx: Int): Bitmap? {
        if (url.startsWith("file://")) {
            val file = java.io.File(android.net.Uri.parse(url).path ?: return null)
            if (!file.isFile || file.length() > MAX_BYTES) return null
            return decode(file.readBytes(), sizePx)
        }
        if (!(url.startsWith("https://") || url.startsWith("http://"))) return null
        var conn = URL(url).openConnection() as HttpURLConnection
        var redirects = 0
        // HttpURLConnection won't follow a redirect between http and https on its own.
        while (true) {
            conn.connectTimeout = 8_000
            conn.readTimeout = 8_000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "Vaanalai/1.0 (Android)")
            val code = conn.responseCode
            if (code in 300..399 && redirects < 3) {
                val next = conn.getHeaderField("Location") ?: return null
                conn.disconnect()
                conn = URL(conn.url, next).openConnection() as HttpURLConnection
                redirects++
                continue
            }
            if (code !in 200..299) return null
            break
        }
        val bytes = try {
            conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    if (out.size() > MAX_BYTES) return null
                }
                out.toByteArray()
            }
        } finally {
            conn.disconnect()
        }
        return decode(bytes, sizePx)
    }

    /** Decodes an image, shrunk to about [sizePx]; null if it isn't one, or is too small to look good. */
    fun decode(bytes: ByteArray, sizePx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= sizePx && bounds.outHeight / (sample * 2) >= sizePx) sample *= 2
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null
        // Tiny favicons (16×16) look like mush when blown up; treat them as missing.
        if (decoded.width < 32 && decoded.height < 32) return null
        return decoded
    }
}
