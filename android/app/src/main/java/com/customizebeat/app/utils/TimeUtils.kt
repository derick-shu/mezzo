package com.customizebeat.app.utils

import android.os.Handler
import android.os.Looper
import com.kunminx.architecture.ui.callback.UnPeekLiveData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale


object TimeUtils {
    /**
     * Format a timestamp as month/day (example: 12/31)
     */
    fun formatToMonthDay(timestamp: Long): String {
        return SimpleDateFormat("MM-dd", Locale.getDefault()).format(Date(timestamp))
    }

    /**
     * English month-day format (example: Dec 31)
     */
    fun formatToChineseMonthDay(timestamp: Long): String {
        return SimpleDateFormat("MMM d", Locale.US).format(Date(timestamp))
    }
}