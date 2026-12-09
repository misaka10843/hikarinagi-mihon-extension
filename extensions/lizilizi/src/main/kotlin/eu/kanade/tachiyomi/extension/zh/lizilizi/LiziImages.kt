package eu.kanade.tachiyomi.extension.zh.lizilizi

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.IOException

internal object LiziImages {
    private val normalOrigin = "https://cdn.lzimg.xyz".toHttpUrl()
    private val jpOrigin = "https://t1.imge.store".toHttpUrl()
    private val jpMarker = Regex("""^(?:https?://(?:media\.imgo\.buzz|cdn\.lzimg\.xyz|i\.lzimg\.xyz))?[$]jp[$](?:cf)?""")

    fun url(value: String): String? {
        if (value.isBlank()) return null
        val marker = jpMarker.find(value)
        val resolved = when {
            marker != null -> {
                val path = value.substring(marker.value.length)
                val absolute = path.toHttpUrlOrNull()
                jpOrigin.resolve(absolute?.let { it.encodedPath + (it.encodedQuery?.let { query -> "?$query" } ?: "") } ?: path)
            }
            value.startsWith("/") && !value.startsWith("//") -> normalOrigin.resolve(value)
            else -> value.toHttpUrlOrNull()
        }
        return resolved?.newBuilder()?.fragment(null)?.build()?.toString()
    }

    fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)
        if (!response.isSuccessful || request.url.encodedPath.startsWith("/app/api/")) return response
        if (imageType(response.peekBody(16).bytes()) != null) return response
        val body = response.body ?: return response
        val bytes = body.use { it.bytes() }
        val actualUrl = response.request.url
        val path = actualUrl.encodedPath + (actualUrl.encodedQuery?.let { "?$it" } ?: "")
        decode(bytes, path)
        val format = imageType(bytes) ?: throw IOException("栗子漫畫图片格式或编码不受支持")
        return response.newBuilder()
            .removeHeader("Content-Encoding")
            .header("Content-Type", format)
            .header("Content-Length", bytes.size.toString())
            .body(bytes.toResponseBody(format.toMediaType()))
            .build()
    }

    private fun decode(bytes: ByteArray, path: String) {
        var state = 0x811c9dc5.toInt()
        for (byte in "v7\nimgio-fast-obfuscation-v7\n$path".toByteArray()) {
            state = (state xor (byte.toInt() and 0xff)) * 0x01000193
        }
        if (state == 0) state = 0x9e3779b9.toInt()
        for (index in 0 until minOf(bytes.size, 65_536)) {
            state = state xor (state shl 13)
            state = state xor (state ushr 17)
            state = state xor (state shl 5)
            bytes[index] = (bytes[index].toInt() xor state).toByte()
        }
    }

    private fun imageType(bytes: ByteArray): String? = when {
        bytes.matches(0, "RIFF") && bytes.matches(8, "WEBP") -> "image/webp"
        bytes.matches(0, "\u00ff\u00d8\u00ff") -> "image/jpeg"
        bytes.matches(0, "\u0089PNG\r\n\u001a\n") -> "image/png"
        bytes.matches(0, "GIF87a") || bytes.matches(0, "GIF89a") -> "image/gif"
        bytes.matches(4, "ftyp") && (bytes.matches(8, "avif") || bytes.matches(8, "avis")) -> "image/avif"
        else -> null
    }

    private fun ByteArray.matches(offset: Int, text: String): Boolean =
        size >= offset + text.length && text.indices.all { this[offset + it] == text[it].code.toByte() }
}
