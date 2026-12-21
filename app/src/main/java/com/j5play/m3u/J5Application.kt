package com.j5play.m3u

import android.app.Application
import com.j5play.m3u.data.AppRepository
import com.j5play.m3u.ev.EvGpsTripTracker
import com.j5play.m3u.player.CarPlaybackBridge

class J5Application : Application() {

    lateinit var repository: AppRepository
        private set

    lateinit var carBridge: CarPlaybackBridge
        private set

    lateinit var gpsTripTracker: EvGpsTripTracker
        private set

    override fun onCreate() {
        super.onCreate()
        repository = AppRepository(this)
        carBridge = CarPlaybackBridge(repository)
        gpsTripTracker = EvGpsTripTracker(this)
    }

    companion object {
        fun from(context: android.content.Context): J5Application {
            return context.applicationContext as J5Application
        }
    }
}
