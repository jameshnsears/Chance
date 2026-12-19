package com.github.jameshnsears.chance.logging

import android.util.Log
import timber.log.Timber

class ReleaseLogTree : Timber.Tree() {
    override fun log(
        priority: Int,
        tag: String?,
        message: String,
        t: Throwable?,
    ) {
        if (priority >= Log.WARN) {
            Log.println(priority, tag, message)
            t?.let { Log.println(priority, tag, Log.getStackTraceString(it)) }
        }
    }
}
