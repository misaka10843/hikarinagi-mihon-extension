package eu.kanade.tachiyomi.extension.zh.lizilizi

import android.app.Application
import android.util.Base64
import androidx.preference.EditTextPreference
import androidx.preference.PreferenceScreen
import androidx.preference.SwitchPreferenceCompat
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import org.json.JSONException
import java.io.IOException
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

class LiziLizi : HttpSource(), ConfigurableSource {
    override val name = "栗子漫畫"
    override val lang = "zh"
    override val supportsLatest = false
    override val baseUrl = "http://ai.qsmm.fun"

    private val preferences by lazy {
        Injekt.get<Application>().getSharedPreferences("source_$id", 0)
    }

    override val client by lazy {
        network.client.newBuilder()
            .addInterceptor(::routeApiRequest)
            .addInterceptor(LiziImages::intercept)
            .addNetworkInterceptor { chain ->
                val response = chain.proceed(chain.request())
                if (chain.request().tag(ApiRequest::class.java) != null && response.isRedirect) {
                    response.close()
                    throw IOException("栗子漫畫接口返回重定向（HTTP ${response.code}）")
                }
                response
            }
            .build()
    }

    private val apiClient by lazy {
        network.client.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    @Volatile
    private var route: Pair<HttpUrl, Long>? = null

    override fun setupPreferenceScreen(screen: PreferenceScreen) {
        screen.addPreference(EditTextPreference(screen.context).apply {
            key = TOKEN
            title = "章节授权 JWT"
            summary = "填入自己账户的授权，用于读取官方章节。"
            setOnBindEditTextListener { editText ->
                editText.inputType = android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
        })
        screen.addPreference(SwitchPreferenceCompat(screen.context).apply {
            key = ALLOW_HTTP
            title = "允许通过 HTTP 发送章节授权"
            summary = "当前官方线路可能使用 HTTP。启用后，JWT 会以明文经过网络。"
            setDefaultValue(false)
        })
    }

    override fun popularMangaRequest(page: Int) = catalogRequest(page)

    override fun popularMangaParse(response: Response): MangasPage {
        val manga = data(response).objects("category_list").mapNotNull(::manga).distinctBy { it.url }
        return MangasPage(manga, manga.isNotEmpty())
    }

    override fun searchMangaRequest(page: Int, query: String, filters: FilterList): Request =
        if (query.isBlank()) catalogRequest(page) else apiRequest("/app/api/search/full", "q" to query.trim())

    override fun searchMangaParse(response: Response): MangasPage {
        if (response.request.url.encodedPath == CATALOG) return popularMangaParse(response)
        return MangasPage(data(response).objects("search_full").mapNotNull(::manga).distinctBy { it.url }, false)
    }

    override fun latestUpdatesRequest(page: Int) = throw UnsupportedOperationException()
    override fun latestUpdatesParse(response: Response) = throw UnsupportedOperationException()

    override fun mangaDetailsRequest(manga: SManga) = apiRequest(manga.url)

    override fun mangaDetailsParse(response: Response): SManga {
        val detail = data(response)
        return SManga.create().apply {
            url = response.request.url.encodedPath
            title = detail.text("name") ?: throw IOException("漫画详情缺少名称")
            author = detail.text("author")
            genre = detail.text("tags")
            description = detail.text("content")
            thumbnail_url = cover(detail)
            status = when (detail.optInt("isend", -1)) {
                0 -> SManga.ONGOING
                1 -> SManga.COMPLETED
                else -> SManga.UNKNOWN
            }
            initialized = true
        }
    }

    override fun chapterListRequest(manga: SManga) = mangaDetailsRequest(manga)

    override fun chapterListParse(response: Response): List<SChapter> {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return data(response).objects("chapters")
            .sortedBy { chapter ->
                chapter.optInt("order").takeIf { it > 0 }
                    ?: CHAPTER_NUMBER.find(chapter.optString("name"))?.groupValues?.get(1)?.toIntOrNull()
                    ?: Int.MAX_VALUE
            }
            .mapNotNull { chapter ->
                val chapterId = chapter.optLong("id").takeIf { it > 0 } ?: return@mapNotNull null
                SChapter.create().apply {
                    url = "/app/api/chapter/v3/$chapterId"
                    name = chapter.text("name") ?: "章节 $chapterId"
                    date_upload = chapter.text("created_at")?.take(10)?.let {
                        runCatching { dateFormat.parse(it)?.time }.getOrNull()
                    } ?: 0L
                }
            }
            .distinctBy { it.url }
            .reversed()
    }

    override fun pageListRequest(chapter: SChapter): Request {
        val token = preferences.getString(TOKEN, "").orEmpty().trim()
            .replace(TOKEN_PREFIX, "").trim()
        if (token.isEmpty()) throw IOException("请先在栗子漫畫源设置中填写章节授权 JWT")
        if (!JWT.matches(token)) throw IOException("章节授权 JWT 格式无效")
        return apiRequest(chapter.url).newBuilder().tag(ApiRequest::class.java, ApiRequest(token)).build()
    }

    override fun pageListParse(response: Response): List<Page> {
        val pictures = data(response).optJSONArray("pics")
            ?: throw IOException("章节响应缺少图片列表")
        if (pictures.length() == 0) throw IOException("章节图片列表为空")
        return List(pictures.length()) { index ->
            val path = pictures.optString(index)
            val image = LiziImages.url(path)
                ?: throw IOException("章节第 ${index + 1} 页的图片地址无效")
            Page(index, imageUrl = image)
        }
    }

    override fun imageUrlParse(response: Response): String = throw UnsupportedOperationException()

    private fun catalogRequest(page: Int) = apiRequest(CATALOG, "page" to page.toString())

    private fun manga(item: JSONObject): SManga? {
        val comicId = item.optLong("id").takeIf { it > 0 } ?: return null
        val name = item.text("name") ?: return null
        return SManga.create().apply {
            url = "/app/api/v2/detail/$comicId"
            title = name
            thumbnail_url = cover(item)
        }
    }

    private fun cover(item: JSONObject) =
        (item.text("picY") ?: item.text("picX") ?: item.text("cover"))?.let(LiziImages::url)

    private fun apiRequest(path: String, vararg query: Pair<String, String>): Request {
        val target = baseUrl.toHttpUrl().newBuilder().encodedPath(path)
        query.forEach { (key, value) -> target.addQueryParameter(key, value) }
        return Request.Builder()
            .url(target.build())
            .tag(ApiRequest::class.java, ApiRequest())
            .header("Accept", "application/json")
            .header("User-Agent", "Dart/3.5 (dart:io)")
            .build()
    }

    private fun routeApiRequest(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val api = request.tag(ApiRequest::class.java) ?: return chain.proceed(request)
        val origin = apiOrigin()
        if (api.token != null && !origin.isHttps && !preferences.getBoolean(ALLOW_HTTP, false)) {
            throw IOException("官方线路使用 HTTP。请在源设置中确认是否允许发送章节授权")
        }
        val timestamp = (System.currentTimeMillis() / 1000).toString()
        val path = request.url.encodedPath
        val target = origin.newBuilder().encodedPath(path).encodedQuery(request.url.encodedQuery)
        target.addQueryParameter("lzsign", signature(path, timestamp))
        target.addQueryParameter("t", timestamp)
        val routed = request.newBuilder().url(target.build())
        api.token?.let { routed.header("Authorization", it) }
        return chain.proceed(routed.build())
    }

    private fun apiOrigin(): HttpUrl {
        val now = android.os.SystemClock.elapsedRealtime()
        route?.let { (url, expires) -> if (now < expires) return url }
        synchronized(this) {
            route?.let { (url, expires) -> if (now < expires) return url }
            val origin = try {
                apiClient.newCall(Request.Builder().url(BOOTSTRAP).build()).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("配置 HTTP ${response.code}")
                    val ciphertext = Base64.decode(response.body!!.string().trim(), Base64.DEFAULT)
                    val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
                    cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(CONFIG_KEY.toByteArray(), "AES"))
                    JSONObject(cipher.doFinal(ciphertext).toString(Charsets.UTF_8)).getString("domain")
                        .toHttpUrlOrNull()?.takeIf { it.username.isEmpty() && it.password.isEmpty() &&
                            it.encodedPath == "/" && it.query == null && it.fragment == null }
                        ?: throw IOException("配置中的线路无效")
                }
            } catch (_: IOException) {
                return route?.first ?: baseUrl.toHttpUrl()
            } catch (_: java.security.GeneralSecurityException) {
                throw IOException("栗子漫畫线路配置解码失败")
            } catch (_: JSONException) {
                throw IOException("栗子漫畫线路配置格式错误")
            } catch (_: IllegalArgumentException) {
                throw IOException("栗子漫畫线路配置编码无效")
            }
            route = origin to (now + 15 * 60 * 1000)
            return origin
        }
    }

    private fun data(response: Response): JSONObject = response.use {
        val envelope = try {
            JSONObject(it.body!!.string())
        } catch (_: JSONException) {
            throw IOException("栗子漫畫接口响应格式错误")
        }
        val code = envelope.optInt("code", -1)
        if (code != 201) throw IOException("栗子漫畫接口返回错误（代码 $code）")
        envelope.optJSONObject("data") ?: throw IOException("栗子漫畫接口响应缺少数据")
    }

    private fun JSONObject.text(key: String): String? =
        if (isNull(key)) null else optString(key).trim().takeIf(String::isNotEmpty)

    private fun JSONObject.objects(key: String): List<JSONObject> {
        val items = optJSONArray(key) ?: throw IOException("栗子漫畫接口响应缺少 $key 列表")
        return (0 until items.length()).mapNotNull(items::optJSONObject)
    }

    private class ApiRequest(val token: String? = null)

    companion object {
        private const val CATALOG = "/app/api/category/list"
        private const val TOKEN = "chapter_jwt"
        private const val ALLOW_HTTP = "allow_http_token"
        private const val BOOTSTRAP = "https://lz-1382057604.cos.ap-hongkong.myqcloud.com/5A6F4D2B7E9A1C3D8F0B2E4A6C8E0D2F4B6A8C0E2D4F6A8B0C2E4D6F8A0C2E4B.json"
        private const val CONFIG_KEY = "f8d992c74b29491d8a3e3fd5f07389d8"
        private const val SIGN_PREFIX = "q2sIObYXCp2uBZgCNBlY93J3z67hK0wS"
        private val TOKEN_PREFIX = Regex("^(?:jwt:\\s*|bearer\\s+)", RegexOption.IGNORE_CASE)
        private val JWT = Regex("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+")
        private val CHAPTER_NUMBER = Regex("第\\s*(\\d+)\\s*[话話]")

        private fun signature(path: String, timestamp: String) =
            MessageDigest.getInstance("MD5").digest("$SIGN_PREFIX$path$timestamp".toByteArray())
                .joinToString("") { "%02x".format(it) }
    }
}
