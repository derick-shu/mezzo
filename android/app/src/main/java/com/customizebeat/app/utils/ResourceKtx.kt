package com.customizebeat.app.utils

import android.graphics.Color
import android.util.TypedValue
import androidx.core.content.ContextCompat
import com.blankj.utilcode.util.Utils

val Int.getColor: Int
    get() = kotlin.run {
        try {
            ContextCompat.getColor(Utils.getApp(), this)
        } catch (_: Exception) {
            Color.parseColor("#000000")
        }
    }

val Int.dp: Int
    get() = kotlin.run {
        try {
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                this.toFloat(),
                Utils.getApp().resources.displayMetrics
            ).toInt()
        } catch (_: java.lang.Exception) {
            0
        }
    }

val Int.SP: Int
    get() = kotlin.run {
        try {
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                this.toFloat(),
                Utils.getApp().resources.displayMetrics
            ).toInt()
        } catch (_: java.lang.Exception) {
            0
        }
    }

val Int.getString: String
    get() = kotlin.run {
        try {
            Utils.getApp().getString(this)
        } catch (_: Exception) {
            ""
        }
    }
