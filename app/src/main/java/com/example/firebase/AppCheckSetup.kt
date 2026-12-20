package com.example.firebase

import android.content.Context
import android.content.Intent

/**
 * Delegates to [FirebaseBootstrap] so MainActivity and callers always perform
 * safe, null-checked FirebaseApp + App Check initialization.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    FirebaseBootstrap.bindApplicationContext(context)
    FirebaseBootstrap.initializeSafely(context, intent)
}
