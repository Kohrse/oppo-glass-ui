package com.glassui.oppo.app

import android.app.Application
import android.content.Context

/**
 * Entry point of the process. Android creates exactly one instance of this class
 * before any Activity or Service, so it is the natural place to build the
 * [AppContainer] (our manual dependency-injection holder).
 */
class GlassApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Convenience accessor usable from any Context (Activity, Service...). */
val Context.appContainer: AppContainer
    get() = (applicationContext as GlassApp).container
