package com.j5play.m3u.car

import android.content.Intent
import androidx.car.app.Screen
import androidx.car.app.Session

class J5CarSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen {
        return CarPlayerScreen(carContext)
    }
}
