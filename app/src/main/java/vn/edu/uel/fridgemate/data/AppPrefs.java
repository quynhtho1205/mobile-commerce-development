package vn.edu.uel.fridgemate.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import java.util.Collections;
import java.util.Set;

/** Lựa chọn dành riêng cho máy này: ngôn ngữ, giao diện sáng tối, đã xem phần giới thiệu và các tin nào. */
public final class AppPrefs {
    public static final String VIETNAMESE = "vi", ENGLISH = "en";

    private static final String LANGUAGE = "language", NIGHT = "night", INTRO = "intro_seen", NOTICES = "notices_seen";

    private AppPrefs() { }

    /** Mặc định tiếng Việt, không theo ngôn ngữ của máy. */
    public static String language(Context c) {
        return prefs(c).getString(LANGUAGE, VIETNAMESE);
    }

    public static void setLanguage(Context c, String language) {
        prefs(c).edit().putString(LANGUAGE, language).apply();
    }

    /** Một trong các hằng MODE_NIGHT của AppCompatDelegate, mặc định theo máy. */
    public static int nightMode(Context c) {
        return prefs(c).getInt(NIGHT, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public static void setNightMode(Context c, int mode) {
        prefs(c).edit().putInt(NIGHT, mode).apply();
    }

    public static boolean introSeen(Context c) {
        return prefs(c).getBoolean(INTRO, false);
    }

    public static void setIntroSeen(Context c) {
        prefs(c).edit().putBoolean(INTRO, true).apply();
    }

    /** Khóa của các tin sau nút chuông mà người dùng đã mở xem. */
    public static Set<String> seenNotices(Context c) {
        return prefs(c).getStringSet(NOTICES, Collections.emptySet());
    }

    public static void setSeenNotices(Context c, Set<String> keys) {
        prefs(c).edit().putStringSet(NOTICES, keys).apply();
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("app", Context.MODE_PRIVATE);
    }
}
