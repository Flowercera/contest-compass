package com.itheima.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * 与 agent-service 的 fingerprint 保持同一规则（跨语言契约）：
 * sha256("${service}|${exceptionType}|${requestMethod} ${requestPath}|${message 首行}")
 * <p>
 * 首行：在首个 \r 或 \n 处截断；仅裁剪首尾 ASCII 空格与制表符；
 * 按 Unicode 码点截断到 200 个（不是 UTF-16 单元）。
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
        String line = trimAsciiSpaceAndTab(message.substring(0, end));
        return limitCodePoints(line, MESSAGE_FIRST_LINE_LIMIT);
    }

    private static String trimAsciiSpaceAndTab(String value) {
        int start = 0;
        int end = value.length();
        while (start < end && isAsciiBlank(value.charAt(start))) {
            start++;
        }
        while (end > start && isAsciiBlank(value.charAt(end - 1))) {
            end--;
        }
        return value.substring(start, end);
    }

    private static boolean isAsciiBlank(char c) {
        return c == ' ' || c == '\t';
    }

    private static String limitCodePoints(String value, int max) {
        if (value.codePointCount(0, value.length()) <= max) {
            return value;
        }
        int end = value.offsetByCodePoints(0, max);
        return value.substring(0, end);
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
