package com.customizebeat.app.network.interceptor

import android.os.Handler
import android.os.Looper
import com.blankj.utilcode.util.ClickUtils
import com.blankj.utilcode.util.ToastUtils
import com.customizebeat.app.constant.Constant
import com.customizebeat.app.utils.LogUtils
import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.Response
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets

class ResponseBodyInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val httpLoggerBuilder = StringBuilder()
        val request = chain.request()
        val url = request.url.toString()
        httpLoggerBuilder.append("Http Method: ").append(request.method)
            .append("\n").append(url).append("\n")
        LogUtils.logRequest(httpLoggerBuilder.toString())
        val response = chain.proceed(request)
        try {
            if (!response.isSuccessful) {
                Constant.requestHappenErrorLiveData.postValue(true)
                httpLoggerBuilder.append("Http status code = ").append(response.code).append("\n")
                if (!response.request.url.toString().contains("SaveTrajectory") &&
                    !response.request.url.toString().contains("getMsgPost")
                ) {
                    ToastUtils.make().show("Failed to connect to the server")
                }
            }
            response.body?.let {
                it.source().request(Long.MAX_VALUE)
                var buffer = it.source().buffer()
                val charset = getCharset(it.contentType())
                if (charset != null && it.contentLength() != 0L) {
                    val responseString = buffer.clone().readString(charset)
                    httpLoggerBuilder.append(responseString)
                    if (responseString.contains("\"code\":401")){
                        loginAgain()
                    }
                }
            }
        } catch (timeoutException: SocketTimeoutException) {
            Constant.requestHappenErrorLiveData.postValue(true)
            httpLoggerBuilder.append(timeoutException.message ?: "Invalid Error")
            if (!response.request.url.toString().contains("SaveTrajectory") &&
                !response.request.url.toString().contains("getMsgPost")
            ) {
                ToastUtils.make().show("Failed to connect to the server")
            }
        }
        LogUtils.logRequest(httpLoggerBuilder.toString())
        return response
    }

    private fun loginAgain() {
        Constant.loginAgainLiveData.postValue(true)
    }

    private fun getCharset(contentType: MediaType?) =
        if (contentType?.charset(StandardCharsets.UTF_8) == null) {
            StandardCharsets.UTF_8
        } else {
            contentType.charset(StandardCharsets.UTF_8)
        }
}