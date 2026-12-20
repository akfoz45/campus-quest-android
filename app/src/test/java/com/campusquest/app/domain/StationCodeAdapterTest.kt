package com.campusquest.app.domain

import com.campusquest.app.domain.pattern.adapter.ManualStationCodeAdapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StationCodeAdapterTest {

    private val adapter = ManualStationCodeAdapter()

    @Test
    fun adapt_blankOrWhitespaceInput_returnsNull() {
        assertNull(adapter.adapt(""))
        assertNull(adapter.adapt("   \t\n  "))
    }

    @Test
    fun adapt_validCode_trimsWhitespaceAndPreservesSourceLabel() {
        val payload = adapter.adapt("  CQ|SC01|T1  ")
        assertNotNull(payload)
        assertEquals("CQ|SC01|T1", payload!!.rawCode)
        assertEquals("Elle Giriş", payload.sourceLabel)
    }
}
