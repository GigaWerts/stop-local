package com.gigawerts.stoplocal

import android.app.Application

class StopApplication : Application() {
    lateinit var controller: GameController
        private set

    override fun onCreate() {
        super.onCreate()
        controller = GameController(this)
    }
}
