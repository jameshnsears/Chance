package com.github.jameshnsears.chance.logging

import timber.log.Timber

class DebugLogTree : Timber.DebugTree() {
    override fun createStackElementTag(element: StackTraceElement): String = "${super.createStackElementTag(element)}:${element.lineNumber}"
}
