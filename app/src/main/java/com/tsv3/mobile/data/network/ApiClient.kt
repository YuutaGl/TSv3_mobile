package com.tsv3.mobile.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CookieJar
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(val code: Int, message: String) : Exception(message)

class UnauthorizedException : Exception("Сессия истекла")

/** Один HTTP-клиент на весь процесс. baseUrl читается динамически: рестарт туннеля
 *  меняет адрес, но не требует пересборки APK. */
class ApiClient(
    private val baseUrlProvider: () -> String?,
    cookieJar: CookieJar,
    private val csrfProvider: () -> String?
) {
    private val client = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .addInterceptor(CsrfInterceptor(csrfProvider))
        .retryOnConnectionFailure(true)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun get(path: String): JSONObject = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url(path)).get().build()
        execute(request)
    }

    suspend fun postJson(path: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url(path))
            .post(body.toString().toRequestBody(jsonType))
            .build()
        execute(request)
    }

    private fun url(path: String): String {
        val base = baseUrlProvider()
            ?: throw ApiException(0, "Адрес сервера не настроен")
        if (!path.startsWith("/")) throw ApiException(0, "Некорректный путь API")
        return base + path
    }

    private fun execute(request: Request): JSONObject {
        val response = try {
            client.newCall(request).execute()
        } catch (e: IOException) {
            throw ApiException(0, "Нет связи с порталом. Проверьте адрес и сеть")
        }
        response.use { resp ->
            val text = resp.body?.string().orEmpty()
            val code = resp.code
            if (code == 401) throw UnauthorizedException()
            if (!resp.isSuccessful) {
                val message = runCatching { JSONObject(text).optString("error") }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: "Ошибка сервера ($code)"
                throw ApiException(code, message)
            }
            return runCatching { JSONObject(text) }
                .getOrElse { throw ApiException(code, "Некорректный ответ сервера") }
        }
    }
}
