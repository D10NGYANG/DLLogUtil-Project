package com.d10ng.log

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class LoggerTest {
    @BeforeTest
    fun reset() {
        LoggerFactory.getAll().keys.forEach(LoggerFactory::remove)
        LoggerFactory.setGlobalLogLevel(LogLevel.NONE)
    }

    @AfterTest
    fun cleanup() = reset()

    @Test
    fun registryAndGlobalLevels() {
        val first = LoggerFactory.create("first")
        assertSame(first, LoggerFactory.create("first"))
        val snapshot = LoggerFactory.getAll()
        LoggerFactory.setGlobalLogLevel(LogLevel.INFO)
        val second = LoggerFactory.create("second")
        assertEquals(LogLevel.INFO, first.miniLevel)
        assertEquals(LogLevel.INFO, second.miniLevel)
        LoggerFactory.setLogLevel("second", LogLevel.ERROR)
        assertEquals(LogLevel.ERROR, LoggerFactory.getLogLevel("second"))
        assertEquals(LogLevel.INFO, first.miniLevel)
        LoggerFactory.setGlobalLogLevel(LogLevel.WARN)
        assertEquals(LogLevel.WARN, second.miniLevel)
        LoggerFactory.remove("first")
        assertNull(LoggerFactory.get("first"))
        assertEquals(setOf("first"), snapshot.keys)
        assertNotSame(first, LoggerFactory.create("first"))
    }

    @Test
    fun disabledLogsStayLazyAndSubscribersReceiveAllLevels() = runTest {
        val logger = LoggerFactory.create("lazy")
        var evaluations = 0
        logger.d { evaluations++; "disabled" }
        assertEquals(0, evaluations)
        val entries = mutableListOf<LogEntry>()
        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            LoggerFactory.logDataFlow.collect { entries += it }
        }
        logger.d { evaluations++; "captured" }
        runCurrent()
        assertEquals(1, evaluations)
        assertEquals("captured", entries.single().message)
        assertEquals(LogLevel.DEBUG, entries.single().level)
        job.cancelAndJoin()
        logger.d { evaluations++; "disabled again" }
        assertEquals(1, evaluations)
    }

    @Test
    fun slowSubscriberKeepsOnlyLatestBufferedMessages() = runTest {
        val logger = LoggerFactory.create("buffer")
        val gate = CompletableDeferred<Unit>()
        val messages = mutableListOf<String>()
        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            LoggerFactory.logDataFlow.collect {
                messages += it.message
                if (it.message == "first") gate.await()
            }
        }
        logger.i { "first" }
        runCurrent()
        repeat(2048) { n -> logger.i { n.toString() } }
        gate.complete(Unit)
        runCurrent()
        assertEquals(listOf("first") + (1024..2047).map(Int::toString), messages)
        job.cancelAndJoin()
    }

    @Test
    fun platformOutputAcceptsLiteralFormatDirectives() {
        platformLog(LogEntry("tag %@ %s", LogLevel.INFO, "中文🙂 100% %% %d %@ %s", 0))
        platformLog(LogEntry("silent", LogLevel.NONE, "must not print", 0))
    }
}
