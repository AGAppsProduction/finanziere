package com.agappsproduction.finanziere.utils;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class PinHasherTest {

    @Test
    public void correctPinVerifies() {
        assertTrue(PinHasher.verify("1234", PinHasher.hash("1234")));
    }

    @Test
    public void wrongPinFails() {
        assertFalse(PinHasher.verify("1235", PinHasher.hash("1234")));
    }

    @Test
    public void sameGetsDifferentSalt() {
        assertNotEquals(PinHasher.hash("1234"), PinHasher.hash("1234"));
    }

    @Test
    public void malformedStoredValueFails() {
        assertFalse(PinHasher.verify("1234", null));
        assertFalse(PinHasher.verify("1234", "garbage"));
        assertFalse(PinHasher.verify("1234", "pbkdf2$x$y$z"));
    }
}
