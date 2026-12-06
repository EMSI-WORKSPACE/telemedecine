package com.emsi.telemedecine.helper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class DateHelper {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private DateHelper() {}

    public static String format(LocalDate d)          { return d == null ? "" : d.format(DATE); }
    public static String format(LocalTime t)          { return t == null ? "" : t.format(TIME); }
    public static String format(LocalDateTime dt)     { return dt == null ? "" : dt.format(DATE_TIME); }

    public static boolean isFuture(LocalDate date, LocalTime time) {
        return LocalDateTime.of(date, time).isAfter(LocalDateTime.now());
    }

    /** True if [start1,end1) overlaps [start2,end2). Useful for availability slots. */
    public static boolean overlaps(LocalTime start1, LocalTime end1, LocalTime start2, LocalTime end2) {
        return start1.isBefore(end2) && start2.isBefore(end1);
    }
}