package vn.edu.uel.fridgemate.data;

import android.content.Context;
import android.content.SharedPreferences;

/** Lựa chọn dành riêng cho máy này: ngôn ngữ. */
public final class AppPrefs {
    public static final String VIETNAMESE = "vi", ENGLISH = "en";

    private static final String LANGUAGE = "language";

    private AppPrefs() { }

    /** Mặc định tiếng Việt, không theo ngôn ngữ của máy. */
    public static String language(Context c) {
        return prefs(c).getString(LANGUAGE, VIETNAMESE);
    }

    public static void setLanguage(Context c, String language) {
        prefs(c).edit().putString(LANGUAGE, language).apply();
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("app", Context.MODE_PRIVATE);
    }
}
