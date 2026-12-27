package vn.edu.uel.fridgemate.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.widget.ListView;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.viewpager2.widget.ViewPager2;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;

import java.util.Locale;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Account;
import vn.edu.uel.fridgemate.data.AppPrefs;
import vn.edu.uel.fridgemate.data.TestKitchen;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.Recipe;
import vn.edu.uel.fridgemate.notify.Notifier;

/** Đổi ngôn ngữ, đổi sáng tối và phần giới thiệu lần đầu. */
@RunWith(RobolectricTestRunner.class)
public class ChoicesTest extends ScreenTestBase {
    @After
    public void resetTheme() {
        AppPrefs.setNightMode(app, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    @Test
    public void firstLaunchShowsThreePagesOnce() {
        app.getSharedPreferences("app", Context.MODE_PRIVATE).edit().clear().commit();
        Account.setGuest(app, false);
        open(MainActivity.class);
        assertNext(IntroActivity.class);
        IntroActivity intro = open(IntroActivity.class);
        assertShows(intro, "Biết trong bếp còn gì");
        click(intro, R.id.next);
        click(intro, R.id.next);
        assertEquals(2, ((ViewPager2) intro.findViewById(R.id.pages)).getCurrentItem());
        assertFalse("Chưa xem hết thì chưa đánh dấu", AppPrefs.introSeen(app));
        click(intro, R.id.next);
        assertNext(MainActivity.class);
        assertTrue(intro.isFinishing());
        open(MainActivity.class);
        assertNext(LoginActivity.class);
    }

    @Test
    public void introOpenedAgainOnlyCloses() {
        IntroActivity intro = open(IntroActivity.class);
        click(intro, R.id.skip);
        assertTrue(intro.isFinishing());
        assertNull(next());
    }

    @Test
    public void switchingLanguageKeepsTheKitchen() {
        readyKitchen();
        kitchen.addBuy("Thịt bò", 400.0, "g");
        int groups = kitchen.groups().size();
        MainActivity main = tab(R.id.tab_me);
        choose(main, R.id.language, 1);
        assertNext(MainActivity.class);
        assertEquals(AppPrefs.ENGLISH, AppPrefs.language(app));
        assertShows(tab(R.id.tab_pantry), "Water spinach");

        assertEquals(groups, kitchen.groups().size());
        assertEquals("Chicken", kitchen.group("ga").name);
        // Mua thêm khi đang ở tiếng Anh vẫn gộp với lần mua ghi bằng tiếng Việt.
        kitchen.saveLot(kitchen.newLot("Chicken", Dates.today()));
        assertEquals(groups, kitchen.groups().size());
        assertEquals(2, kitchen.group("ga").lots.size());
        assertFalse("Beef đã có trong danh sách dưới tên Thịt bò", kitchen.addBuy("Beef", 100.0, "g"));

        kitchen.setLanguage(AppPrefs.VIETNAMESE);
        assertEquals("Thịt gà", kitchen.group("ga").name);
    }

    /** Mở dòng cài đặt rồi chọn mục thứ i trong hộp hiện ra. */
    private static void choose(MainActivity main, int row, int i) {
        click(main, row);
        ListView items = dialog().getListView();
        items.performItemClick(items.getChildAt(i), i, i);
        settle();
    }

    @Test
    public void languageSurvivesRestart() {
        kitchen.setLanguage(AppPrefs.ENGLISH);
        Words.use(app);
        assertEquals("Chicken", TestKitchen.reopen().catalog.food("ga").name);
    }

    @Test
    public void openingAScreenSetsTheLanguageOfTheDatePicker() {
        Locale device = Locale.getDefault();
        try {
            // Android làm đúng như vậy mỗi lần mở một màn hình.
            Locale.setDefault(Locale.US);
            tab(R.id.tab_me);
            assertEquals("vi", Locale.getDefault().getLanguage());
        } finally {
            Locale.setDefault(device);
        }
    }

    @Test
    public void ownNamesAreNeverTranslated() {
        kitchen.saveLot(kitchen.newLot("Gà bà ngoại cho", Dates.today()));
        kitchen.setLanguage(AppPrefs.ENGLISH);
        assertEquals("Gà bà ngoại cho", kitchen.groups().get(0).name);
        assertEquals("ga", kitchen.groups().get(0).foodId);
    }

    @Test
    public void everyFoodAndRecipeHasEnglish() {
        kitchen.setLanguage(AppPrefs.ENGLISH);
        for (Food f : kitchen.catalog.foods()) {
            assertNotNull(f.name, kitchen.catalog.guess(f.name));
            assertEquals("Gõ tên tiếng Anh phải ra đúng món", f.id, kitchen.catalog.guess(f.name).food.id);
            for (int place = 0; place < 3; place++) assertEquals(f.id, f.days[place] > 0, !f.sources[place].isEmpty());
        }
        for (Recipe r : kitchen.catalog.recipes()) assertEquals(r.id, r.stepsVi.size(), r.stepsEn.size());
        for (int list : new int[]{R.array.units, R.array.units_many}) assertEquals(Food.UNITS.length, Words.list(list).length);
        assertEquals(Food.CATEGORIES.length, Words.list(R.array.categories).length);
        assertEquals(Recipe.KINDS.length, Words.list(R.array.kinds).length);
    }

    @Test
    public void englishFormatsNumbersAndNotifications() {
        kitchen.setLanguage(AppPrefs.ENGLISH);
        assertEquals("1.5 kg", Text.amount(1500.0, "g"));
        assertEquals("1 piece", Text.amount(1.0, "quả"));
        assertEquals("2 pieces", Text.amount(2.0, "quả"));
        assertEquals("1,234,500\u00a0đ", Text.money(1_234_500));
        assertEquals("11 Apr", Dates.day(100));
        Shadows.shadowOf(app).grantPermissions("android.permission.POST_NOTIFICATIONS");
        Notifier.showCook(app, "Egg and tomato soup");
        Notification n = Shadows.shadowOf(app.getSystemService(NotificationManager.class)).getAllNotifications().get(0);
        assertEquals("Did you cook Egg and tomato soup?", n.extras.getString(Notification.EXTRA_TITLE));
    }

    @Test
    public void themeChoiceIsApplied() {
        readyKitchen();
        MainActivity main = tab(R.id.tab_me);
        choose(main, R.id.theme, 2);
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppPrefs.nightMode(app));
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppCompatDelegate.getDefaultNightMode());
        MainActivity dark = tab(R.id.tab_me);
        assertEquals(0xFF101A17, dark.getColor(R.color.mist));
        assertShows(dark, "Của tôi");
    }
}
