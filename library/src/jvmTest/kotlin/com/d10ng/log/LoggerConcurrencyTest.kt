package com.d10ng.log

import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.*

class LoggerConcurrencyTest {
    @Test
    fun concurrentCreationReturnsOneInstanceAndRegistryAllowsConcurrentUpdates() {
        val pool = Executors.newFixedThreadPool(8)
        try {
            repeat(300) { round ->
                val barrier = CyclicBarrier(8)
                val results = pool.invokeAll((0 until 8).map {
                    Callable {
                        barrier.await(10, TimeUnit.SECONDS)
                        LoggerFactory.create("same-$round")
                    }
                }).map { it.get(10, TimeUnit.SECONDS) }
                results.forEach { assertSame(results.first(), it) }
                LoggerFactory.remove("same-$round")
            }
            pool.invokeAll((0 until 8).map { worker ->
                Callable {
                    repeat(500) { n ->
                        val tag = "shared-${n % 10}"
                        LoggerFactory.create(tag).miniLevel = LogLevel.ERROR
                        LoggerFactory.setGlobalLogLevel(LogLevel.NONE)
                        LoggerFactory.setLogLevel(tag, LogLevel.DEBUG)
                        LoggerFactory.getLogLevel(tag)
                        LoggerFactory.getAll().forEach { (_, logger) -> logger.miniLevel }
                        if (worker % 2 == 0) LoggerFactory.remove(tag)
                    }
                }
            }).forEach { it.get(30, TimeUnit.SECONDS) }
            LoggerFactory.setGlobalLogLevel(LogLevel.WARN)
            assertTrue(LoggerFactory.getAll().values.all { it.miniLevel == LogLevel.WARN })
            assertEquals(LogLevel.WARN, LoggerFactory.create("after-concurrency").miniLevel)
        } finally {
            pool.shutdownNow()
            assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS))
            LoggerFactory.getAll().keys.forEach(LoggerFactory::remove)
            LoggerFactory.setGlobalLogLevel(LogLevel.NONE)
        }
    }
}
