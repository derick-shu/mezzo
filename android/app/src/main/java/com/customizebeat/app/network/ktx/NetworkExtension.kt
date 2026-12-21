package com.customizebeat.app.network.ktx

import android.util.MalformedJsonException
import com.blankj.utilcode.util.ToastUtils
import com.customizebeat.app.constant.Constant
import com.customizebeat.app.network.bean.NetWorkResponse
import com.customizebeat.app.utils.AppToast
import com.customizebeat.app.utils.LogUtils
import com.google.gson.JsonSyntaxException
import kotlinx.coroutines.flow.FlowCollector
import java.net.ConnectException

suspend fun <T> FlowCollector<T>.apiEmit(
    response: NetWorkResponse<T>,
    analysisEvent: (Boolean) -> Unit = {}
) {
    when (response) {
        is NetWorkResponse.Success -> {
            emit(response.data)
            analysisEvent.invoke(true)
        }

        is NetWorkResponse.Failure -> {
            analysisEvent.invoke(false)
            throw response.error
        }
    }
}

suspend fun <T> httpCall(
    showToast: Boolean = true,
    call: suspend () -> T
): T? {
    return try {
        call.invoke()
    } catch (t: Exception) {
        LogUtils.logRequest(("Request failed: " + t.message))
        Constant.requestHappenErrorLiveData.postValue(true)
        when (t) {
            is JsonSyntaxException -> {
                if (showToast) {
                    ToastUtils.make().show("Failed to parse the response. Please check the server.")
                }
            }

            is ConnectException -> {
                if (showToast) {
                    ToastUtils.make().show("Network connection failed. Please check your network.")
                }
            }

            is MalformedJsonException -> {
                if (showToast) {
                    ToastUtils.make().show("Unexpected response type. Please check the server.")
                }
            }

            else -> {
                if (showToast) {
                    if (t.message != "Job was cancelled") {
                        if (!t.message.isNullOrEmpty()) {
                            AppToast.showToast(t.message ?: "")
                        }
                    }
                }
            }
        }
        null
    }
}
