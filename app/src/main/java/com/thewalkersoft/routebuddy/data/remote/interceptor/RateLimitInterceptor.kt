package com.thewalkersoft.routebuddy.data.remote.interceptor

import okhttp3.Interceptor
import okhttp3.Response

/**
 * OkHttp interceptor that throttles requests to comply with LocationIQ free-tier rate limits.
 * Free tier: max 2 requests/second.
 *
 * Single Responsibility: request pacing only.
 */
class RateLimitInterceptor(
    private val minIntervalMs: Long = 500L // 2 req/sec → 500 ms between requests
) : Interceptor {

    @Volatile
    private var lastRequestTimeMs: Long = 0L

    override fun intercept(chain: Interceptor.Chain): Response {
        synchronized(this) {
            val now = System.currentTimeMillis()
            val elapsed = now - lastRequestTimeMs
            if (elapsed < minIntervalMs) {
                Thread.sleep(minIntervalMs - elapsed)
            }
            lastRequestTimeMs = System.currentTimeMillis()
        }
        return chain.proceed(chain.request())
    }
}

