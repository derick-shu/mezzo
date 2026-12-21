package com.customizebeat.app.utils

import com.blankj.utilcode.util.SPUtils
import java.util.UUID

object DeviceIdGenerator {

    private const val KEY = "deviceSecret"

    /**
     * The account's login credential: a random UUID created on first launch and kept in app storage.
     *
     * The old version hashed the phone's model fields, so every phone of the same model shared one
     * account and anyone could compute another user's ID. Trade-off of the random ID: uninstalling
     * the app starts a new account.
     */
    fun generatePersistentId(): String {
        val sp = SPUtils.getInstance()
        val saved = sp.getString(KEY, "")
        if (!saved.isNullOrEmpty()) {
            return saved
        }
        val id = UUID.randomUUID().toString()
        sp.put(KEY, id, true) // commit now, so a crash can't lose the account
        return id
    }
}
