package com.customizebeat.app.utils

import android.content.Context
import android.os.Build
import android.os.Environment
import java.io.File
import java.util.UUID

object DeviceIdGenerator {

    fun generatePersistentId(): String {
        val hardwareInfo = listOf(
            Build.BOARD,
            Build.BRAND,
            Build.DEVICE,
            Build.HARDWARE,
            Build.MANUFACTURER,
            Build.MODEL,
            Build.PRODUCT
        ).joinToString(":")

        return UUID.nameUUIDFromBytes(hardwareInfo.toByteArray()).toString()
    }
}