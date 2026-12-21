package com.customizebeat.app.utils

import com.customizebeat.app.BuildConfig

object CommonUtil {
    /**
     * The backend stores page images as paths like "/jpg/123_page_1.jpg" and serves them under
     * /api/static/. Turn a stored path into a full URL (full URLs pass through unchanged).
     */
    fun getImageUrl(cover: String?): String {
        return if (cover.isNullOrEmpty()) {
            ""
        } else if (cover.startsWith("http")) {
            cover
        } else {
            BuildConfig.STATIC_BASE_URL.trimEnd('/') + "/" + cover.trimStart('/')
        }
    }
}
