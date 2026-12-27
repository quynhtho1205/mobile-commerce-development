package vn.edu.uel.fridgemate.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.robolectric.Robolectric;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Kitchen;
import vn.edu.uel.fridgemate.data.TestKitchen;
import vn.edu.uel.fridgemate.model.Taste;

/** Công cụ chung để mở màn hình, bấm nút, đọc chữ và chụp ảnh trong test. */
abstract class ScreenTestBase {
    final List<ActivityController<?>> opened = new ArrayList<>();
    Application app;
    Kitchen kitchen;

    @Before
    public void setUp() {
        app = ApplicationProvider.getApplicationContext();
        kitchen = TestKitchen.fresh();
    }

    @After
    public void tearDown() {
        for (ActivityController<?> c : opened) if (!c.get().isDestroyed()) c.pause().stop().destroy();
    }

    // Công cụ

    <T extends Activity> T open(Class<T> type, Intent intent) {
        ActivityController<T> c = Robolectric.buildActivity(type, intent).setup();
        opened.add(c);
        settle();
        return c.get();
    }

    <T extends Activity> T open(Class<T> type) {
        return open(type, new Intent(app, type));
    }

    MainActivity tab(int tab) {
        return open(MainActivity.class, new Intent(app, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, tab));
    }

    static void settle() {
        for (int i = 0; i < 4; i++) TestKitchen.idle();
    }

    void readyKitchen() {
        kitchen.setTaste(new Taste());
        kitchen.loadSample();
        settle();
    }

    static void click(View v) {
        assertNotNull(v);
        assertTrue("Nút đang bị khóa", v.isEnabled());
        v.performClick();
        settle();
    }

    static void click(Activity a, int id) {
        click(a.findViewById(id));
    }

    static String text(View v) {
        StringBuilder out = new StringBuilder();
        if (v.getVisibility() != View.VISIBLE) return "";
        if (v instanceof TextView) out.append(((TextView) v).getText()).append('\n');
        if (v instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) out.append(text(((ViewGroup) v).getChildAt(i)));
        }
        return out.toString();
    }

    static String text(Activity a) {
        return text(a.getWindow().getDecorView());
    }

    static void assertShows(Activity a, String expected) {
        assertTrue("Thiếu chữ \"" + expected + "\" trong:\n" + text(a), text(a).contains(expected));
    }

    static View find(View root, String label) {
        if (root instanceof TextView && root.getVisibility() == View.VISIBLE
                && label.contentEquals(((TextView) root).getText())) return root;
        if (root instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) root).getChildCount(); i++) {
                View v = find(((ViewGroup) root).getChildAt(i), label);
                if (v != null) return v;
            }
        }
        return null;
    }

    static AlertDialog dialog() {
        settle();
        return (AlertDialog) ShadowDialog.getLatestDialog();
    }

    Intent next() {
        return Shadows.shadowOf(app).getNextStartedActivity();
    }

    void assertNext(Class<?> type) {
        Intent i = next();
        assertNotNull("Không mở " + type.getSimpleName(), i);
        assertEquals(type.getName(), i.getComponent().getClassName());
    }

    static void shoot(View root, String name) {
        settle();
        Bitmap b = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(b));
        File dir = new File("build/screens");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    static void shoot(Activity a, String name) {
        shoot(a.getWindow().getDecorView(), name);
        View scroll = a.findViewById(R.id.scroll);
        if (scroll != null) shootWhole((ViewGroup) scroll, name + "-full");
    }

    /** Vẽ cả phần phải cuộn mới thấy. */
    static void shootWhole(ViewGroup scroll, String name) {
        View all = scroll.getChildAt(0);
        shoot(all, name);
    }
}
