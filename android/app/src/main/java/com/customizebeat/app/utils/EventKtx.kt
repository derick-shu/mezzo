package com.customizebeat.app.utils

import android.view.View

infix fun View.click(click: (v: View) -> Unit) {
    setOnClickListener {
        val hash = it.hashCode()
        if (hash != ViewClickRecord.id) {
            // Record the previous click
            ViewClickRecord.id = hash
            ViewClickRecord.lastClickTime = System.currentTimeMillis()
            click(it)
        } else {
            val currentTimeMillis = System.currentTimeMillis()
            if ((currentTimeMillis - ViewClickRecord.lastClickTime) > ViewClickRecord.SPACE_TIME) {
                ViewClickRecord.lastClickTime = currentTimeMillis
                click(it)
            }
        }
    }
}

object ViewClickRecord {
    var id = 0
    var lastClickTime = 0L
    const val SPACE_TIME = 800L
}