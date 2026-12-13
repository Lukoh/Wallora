package com.goforer.wallora.core.common

import org.junit.Assert.*
import org.junit.Test

class PasswordHasherTest {
    @Test fun newSaltAndVerification() {
        val a = PasswordHasher.hashPassword("wallora-test")
        val b = PasswordHasher.hashPassword("wallora-test")
        assertNotEquals(a.saltBase64, b.saltBase64)
        assertTrue(PasswordHasher.verifyPassword("wallora-test", a.hashBase64, a.saltBase64))
        assertFalse(PasswordHasher.verifyPassword("different", a.hashBase64, a.saltBase64))
    }
}
