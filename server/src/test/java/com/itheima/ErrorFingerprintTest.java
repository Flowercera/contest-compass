package com.itheima;

import com.itheima.utils.ErrorFingerprint;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ErrorFingerprintTest {

    @Test
    void matches_known_answer_vectors() {
        // raw: server|IllegalStateException|GET /api/x|boom
        assertEquals("a9d627e2f762987e28bf19e00d523adb999bf57343319b5e8c56fb706fb6755c",
                ErrorFingerprint.of("server", "IllegalStateException", "GET", "/api/x", "boom"));
        // raw: server|E|GET /p|line1（消息在孤立 \r 处截断）
        assertEquals("827506292a34b30b1fffe128c01b72bf3db9601d57cb8205e0d337fbbfc33a68",
                ErrorFingerprint.of("server", "E", "GET", "/p", "line1\rline2"));
        // raw 的 message 部分为 199 个 A + 1 个 emoji = 200 个 Unicode 码点
        assertEquals("624f5f3b56e0a27e28626ee07b4f2d6d81a4469a27c4b34c3db2c774afd4f1cd",
                ErrorFingerprint.of("server", "E", "GET", "/p", "A".repeat(199) + "😀"));
    }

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
        String expected = ErrorFingerprint.of("server", "E", "GET", "/p", "line1");
        assertEquals(expected, ErrorFingerprint.of("server", "E", "GET", "/p", "line1\nline2"));
        assertEquals(expected, ErrorFingerprint.of("server", "E", "GET", "/p", "line1\rline2"));
        assertEquals(expected, ErrorFingerprint.of("server", "E", "GET", "/p", "line1\r\nline2"));
        assertNotEquals(expected, ErrorFingerprint.of("server", "E", "GET", "/p", "line2"));
    }

    @Test
    void trims_only_ascii_space_and_tab() {
        String expected = ErrorFingerprint.of("server", "E", "GET", "/p", "boom");
        assertEquals(expected, ErrorFingerprint.of("server", "E", "GET", "/p", "  boom\t"));
        // 全角空格不在裁剪集合内，Java 与 Python 必须一致保留
        assertNotEquals(expected, ErrorFingerprint.of("server", "E", "GET", "/p", "　boom　"));
    }

    @Test
    void caps_at_200_code_points() {
        String line200 = "a".repeat(200);
        assertEquals(
                ErrorFingerprint.of("server", "E", "GET", "/p", line200),
                ErrorFingerprint.of("server", "E", "GET", "/p", "a".repeat(201)));
        assertNotEquals(
                ErrorFingerprint.of("server", "E", "GET", "/p", "a".repeat(199)),
                ErrorFingerprint.of("server", "E", "GET", "/p", line200));
    }

    @Test
    void null_fields_are_safe() {
        assertDoesNotThrow(() -> ErrorFingerprint.of(null, null, null, null, null));
        assertEquals(64, ErrorFingerprint.of(null, null, null, null, null).length());
        assertEquals(
                ErrorFingerprint.of("", "", "", "", ""),
                ErrorFingerprint.of(null, null, null, null, null));
    }
}
