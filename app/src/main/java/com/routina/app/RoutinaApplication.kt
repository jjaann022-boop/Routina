package com.routina.app

import android.app.Application
import com.routina.app.core.Prefs
import com.routina.app.core.Store

/** Runs before any activity, service or receiver, so settings are always loaded. */
class RoutinaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.load(this)
        Store.load(this)
    }
}
