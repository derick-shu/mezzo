package com.customizebeat.app

import android.app.Application
import android.content.Context

class MyApp : Application() {

    private var myApp: MyApp? = null

    companion object {
        lateinit var instance: MyApp
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
    }
}