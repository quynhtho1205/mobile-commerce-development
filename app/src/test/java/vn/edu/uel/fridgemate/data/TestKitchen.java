package vn.edu.uel.fridgemate.data;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.os.Looper;

import androidx.test.core.app.ApplicationProvider;

import org.robolectric.Shadows;

import java.lang.reflect.Field;

import vn.edu.uel.fridgemate.logic.Words;

/** Tạo bếp trống cho mỗi test, vì Kitchen là một đối tượng dùng chung toàn app. */
public final class TestKitchen {
    private TestKitchen() { }

    public static Kitchen fresh() {
        Context c = ApplicationProvider.getApplicationContext();
        c.deleteDatabase("fridgemate.db");
        AppPrefs.setIntroSeen(c);
        AppPrefs.setLanguage(c, AppPrefs.VIETNAMESE);
        Words.use(c);
        Catalog.get(c).useLanguage();
        Account.setGuest(c, true);
        return reopen();
    }

    /** Như khi tắt app rồi mở lại: đọc lại mọi thứ từ nơi lưu. */
    public static Kitchen reopen() {
        try {
            Field f = Kitchen.class.getDeclaredField("instance");
            f.setAccessible(true);
            f.set(null, null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        Kitchen k = Kitchen.get(ApplicationProvider.getApplicationContext());
        awaitReady(k);
        return k;
    }

    public static void awaitReady(Kitchen k) {
        long end = System.currentTimeMillis() + 10_000;
        while (!k.isReady() && System.currentTimeMillis() < end) idle();
        assertTrue("Dữ liệu bếp không đọc được", k.isReady());
        idle();
    }

    public static void idle() {
        try {
            Thread.sleep(20);
        } catch (InterruptedException e) {
            throw new AssertionError(e);
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }
}
