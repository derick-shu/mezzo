package com.customizebeat.app.network.interceptor

import com.customizebeat.app.utils.CacheUtils
import okhttp3.Interceptor
import okhttp3.Interceptor.Chain
import okhttp3.Response

class HeaderInterceptor : Interceptor {

    override fun intercept(chain: Chain): Response {
        val request = chain.request()
        val requestBuilder = request.newBuilder()
        val headerRequest =
            requestBuilder.header("Content-Type", "application/json")
                .header("Authorization", CacheUtils.getLoginToken())
                .build()
        return chain.proceed(headerRequest)
    }
}