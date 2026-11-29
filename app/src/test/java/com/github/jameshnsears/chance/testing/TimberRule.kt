package com.github.jameshnsears.chance.testing

import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import timber.log.Timber

class TimberRule : TestRule {
    override fun apply(
        base: Statement,
        description: Description,
    ): Statement =
        object : Statement() {
            override fun evaluate() {
                Timber.uprootAll()
                Timber.plant(
                    object : Timber.DebugTree() {
                        override fun log(
                            priority: Int,
                            tag: String?,
                            message: String,
                            t: Throwable?,
                        ) {
                            println("[$tag] $message")
                            t?.printStackTrace()
                        }
                    },
                )
                try {
                    base.evaluate()
                } finally {
                    Timber.uprootAll()
                }
            }
        }
}
