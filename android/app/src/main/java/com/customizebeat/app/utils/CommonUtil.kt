package com.customizebeat.app.utils

import com.customizebeat.app.BuildConfig

object CommonUtil {
    fun getImageUrl(cover: String): String {
        return if (cover.isNullOrEmpty()) {
            ""
        } else {
            if (cover.startsWith("http")) {
                cover
            } else {
                cover
            }
        }
    }
}
