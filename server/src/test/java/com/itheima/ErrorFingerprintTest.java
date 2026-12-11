package com.itheima;

import com.itheima.utils.ErrorFingerprint;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ErrorFingerprintTest {

    @Test
    void same_inputs_produce_same_sha256_hex() {
        String a = ErrorFingerprint.of("server", "IllegalStateException", "GET", "/api/x", "boom");
        String b = ErrorFingerprint.of("server", "IllegalStateException", "GET", "/api/x", "boom");
        assertEquals(a, b);
        assertEquals(64, a.length());
    }

    @Test
    void service_is_part_of_fingerprint() {
        assertNotEquals(
                ErrorFingerprint.of("server", "E", "GET", "/p", "m"),
                ErrorFingerprint.of("agent", "E", "GET", "/p", "m"));
    }

    @Test
    void only_first_message_line_is_hashed() {
        assertEquals(
                ErrorFingerprint.of("server", "E", "GET", "/p", "line1\nline2"),
                ErrorFingerprint.of("server", "E", "GET", "/p", "line1\nline3"));
        assertNotEquals(
                ErrorFingerprint.of("server", "E", "GET", "/p", "line1"),
                ErrorFingerprint.of("server", "E", "GET", "/p", "line2"));
    }

    @Test
    void null_fields_are_safe() {
        assertDoesNotThrow(() -> ErrorFingerprint.of(null, null, null, null, null));
        assertEquals(64, ErrorFingerprint.of(null, null, null, null, null).length());
    }
}
