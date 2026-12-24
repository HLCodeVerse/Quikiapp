package com.example

import com.example.core.inferRegionFromPin
import com.example.core.validateCityForPin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PinValidationTest {

    @Test
    fun pin761108_infersGanjamOdishaAndRejectsBengaluru() {
        val info = inferRegionFromPin("761108")
        assertNotNull(info)
        assertEquals("Ganjam", info!!.suggestedCity)
        assertEquals("Odisha", info.state)

        val mismatchError = validateCityForPin("Bengaluru", "761108")
        assertNotNull(mismatchError)
        assertTrue(mismatchError!!.contains("Ganjam"))
        assertTrue(mismatchError.contains("Odisha"))

        assertNull(validateCityForPin("Ganjam", "761108"))
        assertNull(validateCityForPin("Berhampur", "761108"))
    }

    @Test
    fun pin560038_acceptsBengaluruAndRejectsGanjam() {
        assertNull(validateCityForPin("Bengaluru", "560038"))
        assertNotNull(validateCityForPin("Ganjam", "560038"))
    }

    @Test
    fun invalidShortPin_isRejected() {
        assertNotNull(validateCityForPin("Bengaluru", "560"))
    }
}
