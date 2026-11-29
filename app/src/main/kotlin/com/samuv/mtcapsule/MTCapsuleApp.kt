package com.samuv.mtcapsule

import android.app.Application
import com.samuv.mtcapsule.data.CapsuleHub

class MTCapsuleApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CapsuleHub.init(this)
    }
}
