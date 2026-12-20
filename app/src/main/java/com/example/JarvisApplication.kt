package com.example

import android.app.Application
import com.example.firebase.FirebaseBootstrap

/**
 * Ensures FirebaseApp is safely initialized at process startup before any Activity,
 * ViewModel, or Firebase service is accessed. Never crashes if google-services.json is absent.
 */
class JarvisApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseBootstrap.bindApplicationContext(this)
        FirebaseBootstrap.initializeSafely(this, launchIntent = null)
    }
}
