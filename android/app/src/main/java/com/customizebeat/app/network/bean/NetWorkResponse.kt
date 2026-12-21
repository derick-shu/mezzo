package com.customizebeat.app.network.bean

import com.customizebeat.app.network.exception.BaseException


sealed class NetWorkResponse<out T> {

    data class Success<out T>(
        val code: Int,
        val data: T
    ) : NetWorkResponse<T>()

    data class Failure<out T>(val error: BaseException) : NetWorkResponse<T>()
}
