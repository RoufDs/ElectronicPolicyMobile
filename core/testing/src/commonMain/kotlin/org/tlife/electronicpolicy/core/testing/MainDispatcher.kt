package org.tlife.electronicpolicy.core.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Runs a Store test with Dispatchers.Main replaced by a test dispatcher that shares runTest's
 * scheduler (MVIKotlin executors run on Main).
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun runStoreTest(
    timeout: Duration = 10.seconds,
    block: suspend TestScope.(main: TestDispatcher) -> Unit,
) {
    val main = StandardTestDispatcher()
    Dispatchers.setMain(main)
    try {
        runTest(main, timeout = timeout) { block(main) }
    } finally {
        Dispatchers.resetMain()
    }
}
