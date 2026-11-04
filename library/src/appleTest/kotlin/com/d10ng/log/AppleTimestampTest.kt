package com.d10ng.log

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import kotlin.test.Test
import kotlin.test.assertEquals

class AppleTimestampTest {
    @Test
    fun formatsUnixEpochUsingTheLocalTimeZone() {
        val expected = NSDateFormatter().apply { dateFormat = "MM-dd HH:mm:ss.SSS" }
        for (timestamp in listOf(0L, 1709164800123L, -1L)) {
            assertEquals(
                expected.stringFromDate(NSDate(timeIntervalSinceReferenceDate = timestamp / 1000.0 - 978307200.0)),
                formatTimestamp(timestamp),
            )
        }
    }
}
