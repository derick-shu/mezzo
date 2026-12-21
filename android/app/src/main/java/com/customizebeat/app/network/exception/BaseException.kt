package com.customizebeat.app.network.exception

import java.io.IOException

open class BaseException(
    var code: Int = CODE_DEFAULT,
    message: String = "Request failed"
) : IOException(message) {

    companion object {
        const val CODE_DEFAULT = -1                 // Default unknown error
    }
}