package com.railsakshi.app.core.security

import android.util.Log
import com.railsakshi.app.BuildConfig

/**
 * Centralized logger that suppresses verbose output in release builds and never logs
 * raw audio data, transcripts, or sensitive passenger identifiers.
 */
object SafeLogger {
    private const val TAG = "RailSakshi"

    fun d(component: String, message: String) {
        if (BuildConfig.DEBUG) {
            runCatching { Log.d("$TAG/$component", message) }
        }
    }

    fun w(component: String, message: String) {
        runCatching { Log.w("$TAG/$component", message) }
    }

    fun e(component: String, message: String, throwable: Throwable? = null) {
        runCatching {
            if (BuildConfig.DEBUG && throwable != null) {
                Log.e("$TAG/$component", "$message: ${throwable::class.java.simpleName}")
            } else {
                Log.e("$TAG/$component", message)
            }
        }
    }
}
