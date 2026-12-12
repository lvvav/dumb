package com.dumb.app

import android.app.Application

class DumbApp : Application() {
    override fun onCreate() {
        super.onCreate()
        app = this
    }

    companion object {
        lateinit var app: Application
            private set
    }
}
