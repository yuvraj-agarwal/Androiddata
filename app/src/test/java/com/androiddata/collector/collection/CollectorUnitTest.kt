package com.androiddata.collector.collection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceInfoCollectorTest {
    @Test
    fun densityBucket_mapsCommonDpi() {
        assertEquals("xxhdpi", DeviceInfoCollector.densityBucket(480))
        assertEquals("xhdpi", DeviceInfoCollector.densityBucket(320))
        assertEquals("mdpi", DeviceInfoCollector.densityBucket(160))
    }
}

class ResearchScopeNoticeTest {
    @Test
    fun noticeMentionsConsentAndNoOtherApps() {
        val notice = com.androiddata.collector.util.ResearchScope.NOTICE.lowercase()
        assertTrue(notice.contains("consent"))
        assertTrue(notice.contains("does not intercept"))
    }
}
