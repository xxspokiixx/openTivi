package com.greatest.player.core

import com.greatest.player.core.parental.PinHash
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHashTest {

    @Test
    fun `hash and verify round trip`() {
        val stored = PinHash.hash("1234")
        assertTrue(PinHash.verify("1234", stored))
        assertFalse(PinHash.verify("9999", stored))
        assertFalse(PinHash.verify("", stored))
    }

    @Test
    fun `same pin hashes differently across salts`() {
        val first = PinHash.hash("1234")
        val second = PinHash.hash("1234")
        assertNotEquals(first, second)
        assertTrue(PinHash.verify("1234", first))
        assertTrue(PinHash.verify("1234", second))
    }

    @Test
    fun `stored format is salt and hash`() {
        val stored = PinHash.hash("0000")
        val parts = stored.split(":")
        assertEquals(2, parts.size)
        assertTrue(parts[0].isNotEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `blank pin is rejected`() {
        PinHash.hash("   ")
    }
}
