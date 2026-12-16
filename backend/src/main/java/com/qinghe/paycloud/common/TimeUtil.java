package com.qinghe.paycloud.common;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

public final class TimeUtil {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter COMPACT_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private TimeUtil() {
    }

    public static String fmt(LocalDateTime value) {
        return value == null ? null : DATE_TIME.format(value);
    }

    public static String fmtDate(LocalDate value) {
        return value == null ? null : DATE.format(value);
    }

    public static String compactDate(LocalDate value) {
        return COMPACT_DATE.format(value);
    }

    /** 生成短 ID：前缀 + 毫秒时间 base36 + 4 位随机 */
    public static String newId(String prefix) {
        return prefix + Long.toString(System.currentTimeMillis(), 36)
                + Integer.toString(ThreadLocalRandom.current().nextInt(36 * 36 * 36), 36);
    }
}
