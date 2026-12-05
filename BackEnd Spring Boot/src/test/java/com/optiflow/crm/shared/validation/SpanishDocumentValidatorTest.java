package com.optiflow.crm.shared.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class SpanishDocumentValidatorTest {
    private final SpanishDocumentValidator validator = new SpanishDocumentValidator();

    @ParameterizedTest
    @ValueSource(strings = {"12345678Z", "12345678z", "00000000T", "X0000000T", "Y0000000Z", "Z0000000M", "x0000000t"})
    void acceptsValidDniAndNie(String document) {
        assertTrue(validator.isValid(document, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345678A", "12345678", "123456789", "X0000000A", "Y0000000T", "Z0000000Z", "A0000000T", "1234 678Z", " 12345678Z", "12345678Z "})
    void rejectsInvalidFormatsAndControlLetters(String document) {
        assertFalse(validator.isValid(document, null));
    }

    @Test
    void nullAndBlankAreAllowedByThisValidator() {
        assertTrue(validator.isValid(null, null));
        assertTrue(validator.isValid("", null));
        assertTrue(validator.isValid("  ", null));
    }
}
