package vn.edu.uel.fridgemate.logic;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Ngày trong app được lưu bằng số ngày tính từ 1/1/1970 để cộng trừ cho dễ. */
public final class Dates {
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("d/M");
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("d/M/yyyy");
    /** Tiếng Anh ghi tên tháng vì 5/6 dễ bị đọc nhầm thành ngày 6 tháng 5. */
    private static final DateTimeFormatter SHORT_EN = DateTimeFormatter.ofPattern("d MMM", Locale.UK);
    private static final DateTimeFormatter FULL_EN = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.UK);

    private Dates() { }

    public static long today() {
        return LocalDate.now().toEpochDay();
    }

    public static String day(long epochDay) {
        return LocalDate.ofEpochDay(epochDay).format(Words.english() ? SHORT_EN : SHORT);
    }

    public static String full(long epochDay) {
        return LocalDate.ofEpochDay(epochDay).format(Words.english() ? FULL_EN : FULL);
    }
}
