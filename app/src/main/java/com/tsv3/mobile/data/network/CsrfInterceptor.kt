package com.tsv3.mobile.data.network

import okhttp3.Interceptor
import okhttp3.Response

/** Подставляет свежий X-CSRF-Token во все mutating-запросы.
 *  Токен обновляется только после /api/auth/session и /api/auth/login. */
class CsrfInterceptor(private val tokenProvider: () -> String?) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider()
        val request = if (token.isNullOrEmpty() || requestIsSafe(chain.request().method)) {
            chain.request()
        } else {
            chain.request().newBuilder()
                .header(HEADER, token)
                .build()
        }
        return chain.proceed(request)
    }

    private fun requestIsSafe(method: String): Boolean =
        method.equals("GET", ignoreCase = true) || method.equals("HEAD", ignoreCase = true)

    private companion object {
        const val HEADER = "X-CSRF-Token"
    }
}
