package com.customizebeat.app.utils

import com.blankj.utilcode.util.SPUtils


object CacheUtils {

    // Administrator
    fun setLoginToken(token: String) {
        SPUtils.getInstance().put("loginToken", token)
    }

    fun getLoginToken(): String {
        return SPUtils.getInstance().getString("loginToken", "")
    }

    fun isLogin(): Boolean {
        return getLoginToken().isNotEmpty()
    }
}