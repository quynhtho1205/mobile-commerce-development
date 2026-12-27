package vn.edu.uel.fridgemate.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/** Lựa chọn dành riêng cho máy này: ngôn ngữ, giao diện sáng tối, đã xem phần giới thiệu chưa. */
public final class AppPrefs {
    public static final String VIETNAMESE = "vi", ENGLISH = "en";

    private static final String LANGUAGE = "language", NIGHT = "night", INTRO = "intro_seen";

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

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("app", Context.MODE_PRIVATE);
    }
}
