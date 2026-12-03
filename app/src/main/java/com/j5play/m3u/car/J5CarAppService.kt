package com.j5play.m3u.car

import androidx.car.app.CarAppService
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator

class J5CarAppService : CarAppService() {

    override fun createHostValidator(): HostValidator {
        // Allow Android Auto host and Desktop Head Unit (DHU) for local/sideloaded testing
        return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    }

    override fun onCreateSession(): Session {
        return J5CarSession()
    }
}
