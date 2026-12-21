package com.customizebeat.app.utils

import android.util.Log
import com.customizebeat.app.BuildConfig

object LogUtils {

    fun log(msg: String) {
        if (BuildConfig.DEBUG) {
            Log.i("share111", msg)
        }
    }

    fun logRequest(msg: String) {
        if (BuildConfig.DEBUG) {
            Log.i("share222", msg)
        }
    }

    fun logByTag(tag: String, msg: String) {
        if (BuildConfig.DEBUG) {
            Log.i(tag, msg)
        }
    }
}