package com.itheima.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * 与 agent-service 的 fingerprint 保持同一规则：
 * sha256("${service}|${exceptionType}|${requestMethod} ${requestPath}|${message 首行}")
 */
public final class ErrorFingerprint {

    private static final int MESSAGE_FIRST_LINE_LIMIT = 200;

    private ErrorFingerprint() {
    }

    public static String of(String service, String exceptionType, String requestMethod,
                            String requestPath, String message) {
        String raw = safe(service) + "|" + safe(exceptionType) + "|"
                + safe(requestMethod) + " " + safe(requestPath) + "|"
                + firstLine(message);
        return sha256Hex(raw);
    }

    private static String firstLine(String message) {
        if (message == null) {
            return "";
        }
        int end = message.length();
        for (int i = 0; i < message.length(); i++) {
            char c = message.charAt(i);
            if (c == '\n' || c == '\r') {
                end = i;
                break;
            }
        }
        String line = message.substring(0, end).trim();
        return line.length() > MESSAGE_FIRST_LINE_LIMIT
                ? line.substring(0, MESSAGE_FIRST_LINE_LIMIT)
                : line;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("当前 JVM 不支持 SHA-256", e);
        }
    }
}
