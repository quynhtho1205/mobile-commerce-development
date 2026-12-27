package vn.edu.uel.fridgemate.logic;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Configuration;

import androidx.annotation.ArrayRes;
import androidx.annotation.PluralsRes;
import androidx.annotation.StringRes;

import java.util.Locale;

import vn.edu.uel.fridgemate.data.AppPrefs;

/**
 * Chữ hiển thị theo ngôn ngữ người dùng chọn trong app. Dùng được ở cả nơi không có màn hình
 * như thông báo và phần tính toán. Chữ nằm trong values (tiếng Việt) và values-en (tiếng Anh).
 */
public final class Words {
    @SuppressLint("StaticFieldLeak") // Chỉ giữ application context.
    private static Context words;
    private static boolean english;

    private Words() { }

    /** Nạp ngôn ngữ đã lưu. Gọi khi mở app và mỗi lần đổi ngôn ngữ. */
    public static void use(Context c) {
        words = wrap(c.getApplicationContext());
        english = AppPrefs.ENGLISH.equals(AppPrefs.language(c));
    }

    /** Bọc context để layout XML cũng lấy đúng ngôn ngữ. Chỉ ghi đè ngôn ngữ, giữ cỡ chữ và chế độ tối. */
    public static Context wrap(Context c) {
        // Bộ chọn ngày của Material lấy tên tháng theo ngôn ngữ mặc định của tiến trình.
        // Android trả nó về ngôn ngữ của máy mỗi lần mở màn hình nên phải đặt lại ở đây.
        Locale.setDefault(locale(c));
        Configuration only = new Configuration();
        only.setLocale(locale(c));
        return c.createConfigurationContext(only);
    }

    private static Locale locale(Context c) {
        return AppPrefs.ENGLISH.equals(AppPrefs.language(c)) ? Locale.UK : new Locale("vi", "VN");
    }

    public static boolean english() {
        return english;
    }

    public static String get(@StringRes int id, Object... args) {
        return args.length == 0 ? words.getString(id) : words.getString(id, args);
    }

    /** Câu có số đếm. Số luôn là tham số đầu tiên của câu. */
    public static String count(@PluralsRes int id, int n, Object... more) {
        Object[] args = new Object[more.length + 1];
        args[0] = n;
        System.arraycopy(more, 0, args, 1, more.length);
        return words.getResources().getQuantityString(id, n, args);
    }

    public static String[] list(@ArrayRes int id) {
        return words.getResources().getStringArray(id);
    }
}
