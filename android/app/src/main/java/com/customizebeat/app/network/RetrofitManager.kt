package com.customizebeat.app.network

import com.customizebeat.app.BuildConfig
import com.customizebeat.app.network.interceptor.HeaderInterceptor
import com.customizebeat.app.network.interceptor.ResponseBodyInterceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitManager {

    private var retrofit: Retrofit? = null

    fun <T> createService(service: Class<T>): T {
        return genericRetrofit().create(service)
    }

    private fun genericRetrofit(): Retrofit {
        retrofit = if (retrofit != null) {
            retrofit
        } else {
            Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .client(genericOkClient())
                .build()
        }
        return retrofit!!
    }

    fun initRetrofit() {
        retrofit = null
    }

    private fun genericOkClient(): OkHttpClient {
        return genericHttpClientBuilder()
            .addInterceptor(HeaderInterceptor())
            .addInterceptor(ResponseBodyInterceptor())
            .build()
    }

    private fun genericHttpClientBuilder(): OkHttpClient.Builder {
        return OkHttpClient.Builder()
            .connectTimeout(20_000L, TimeUnit.MILLISECONDS)
            .readTimeout(30_000, TimeUnit.MILLISECONDS)
            .writeTimeout(50_000, TimeUnit.MILLISECONDS)
    }
}
