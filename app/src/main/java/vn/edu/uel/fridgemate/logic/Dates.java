package vn.edu.uel.fridgemate.logic;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Ngày trong app được lưu bằng số ngày tính từ 1/1/1970 để cộng trừ cho dễ. */
public final class Dates {
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("d/M");
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("d/M/yyyy");

    private Dates() { }

    public static long today() {
        return LocalDate.now().toEpochDay();
    }

    public static String day(long epochDay) {
        return LocalDate.ofEpochDay(epochDay).format(SHORT);
    }

    public static String full(long epochDay) {
        return LocalDate.ofEpochDay(epochDay).format(FULL);
    }
}
