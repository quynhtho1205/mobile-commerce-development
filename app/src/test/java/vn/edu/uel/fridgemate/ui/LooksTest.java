package vn.edu.uel.fridgemate.ui;

import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.text.Layout;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.viewpager2.widget.ViewPager2;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.ParameterizedRobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.shadows.ShadowActivity;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.regex.Pattern;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.AppPrefs;
import vn.edu.uel.fridgemate.data.Draft;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.model.FoodLot;
import vn.edu.uel.fridgemate.model.Order;
import vn.edu.uel.fridgemate.model.PendingCook;

/**
 * Mở mọi màn hình ở hai ngôn ngữ, sáng và tối, cỡ chữ thường và lớn trên khổ OPPO Reno8 T 5G.
 * Soát chữ bị cắt, chữ chưa dịch, nút quá nhỏ và hình bấm được mà TalkBack không đọc được tên.
 */
@RunWith(ParameterizedRobolectricTestRunner.class)
public class LooksTest extends ScreenTestBase {
    /** Chữ có dấu chỉ có trong tiếng Việt. Ký hiệu đ của tiền thì vẫn dùng trong bản tiếng Anh. */
    private static final Pattern VIETNAMESE =
            Pattern.compile("[ăâêôơưĂÂÊÔƠƯàáảãạằắẳẵặầấẩẫậèéẻẽẹềếểễệìíỉĩịòóỏõọồốổỗộờớởỡợùúủũụừứửữựỳýỷỹỵĐ]");

    @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1} {2} {3}")
    public static Collection<Object[]> looks() {
        return Arrays.asList(new Object[][]{
                {"vi", "notnight", 1f, "port"}, {"vi", "night", 1f, "port"}, {"en", "notnight", 1f, "port"}, {"en", "night", 1f, "port"},
                {"vi", "notnight", 1.2f, "port"}, {"vi", "notnight", 1.3f, "port"}, {"en", "notnight", 1.3f, "port"}, {"vi", "notnight", 2f, "port"}, {"en", "notnight", 2f, "port"},
                {"vi", "notnight", 1f, "land"}, {"en", "night", 1.3f, "land"}});
    }

    private final String language, night, name, turn;
    private final float fontScale;
    private final List<String> problems = new ArrayList<>();

    public LooksTest(String language, String night, float fontScale, String turn) {
        this.language = language;
        this.night = night;
        this.fontScale = fontScale;
        this.turn = turn;
        name = (turn.equals("land") ? "wide-" : "look-") + language + "-" + (night.equals("night") ? "dark" : "light") + "-" + Math.round(fontScale * 100) + "-";
    }

    @Before
    public void chooseLook() {
        RuntimeEnvironment.setQualifiers(turn.equals("land") ? "+w804dp-h360dp-land-" + night : "+" + night);
        RuntimeEnvironment.setFontScale(fontScale);
        kitchen.setLanguage(language);
    }

    @After
    public void resetLook() {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    @Test
    public void everyScreenIsReadable() {
        IntroActivity intro = open(IntroActivity.class);
        ViewPager2 pages = intro.findViewById(R.id.pages);
        for (int i = 0; i < IntroActivity.PAGES; i++) {
            pages.setCurrentItem(i, false);
            settle();
            check(intro, "00-intro" + (i + 1));
        }
        check(open(LoginActivity.class), "01-login");
        check(open(TasteActivity.class), "02-taste");
        check(tab(R.id.tab_today), "03-today-empty");
        check(tab(R.id.tab_pantry), "04-pantry-empty");
        check(open(ScanActivity.class), "05-scan");

        readyKitchen();
        kitchen.setPending(new PendingCook("canh-kimchi", 2, "C"));
        kitchen.rate("canh-trung", 1);
        kitchen.rate("ga-khogung", -1);
        kitchen.addBuy("Thịt bò", 400.0, "g");
        kitchen.addBuy("Trứng", 10.0, "quả");
        settle();
        int[] tabs = {R.id.tab_today, R.id.tab_pantry, R.id.tab_cook, R.id.tab_shop, R.id.tab_me};
        String[] names = {"06-today", "07-pantry", "08-cook", "09-shop", "10-me"};
        for (int i = 0; i < tabs.length; i++) check(tab(tabs[i]), names[i]);
        check(open(NoticesActivity.class), "20-notices");
        check(open(DemoActivity.class), "21-demo");
        PolicyActivity policy = open(PolicyActivity.class);
        check(policy, "23-privacy");
        click(find(policy.getWindow().getDecorView(), Words.get(R.string.terms_short)));
        check(policy, "24-terms");
        check(open(PasswordActivity.class), "22-password");
        kitchen.setPending(null);
        settle();
        check(tab(R.id.tab_today), "06-today-suggestion");
        kitchen.setPending(new PendingCook("canh-kimchi", 2, "C"));
        settle();
        MainActivity cook = tab(R.id.tab_cook);
        click(cook, R.id.more);
        check(ShadowDialog.getLatestDialog(), "11-filters");
        click(ShadowDialog.getLatestDialog().findViewById(R.id.more));
        settle();
        check(ShadowDialog.getLatestDialog(), "11-filters-all");
        MainActivity shop = tab(R.id.tab_shop);
        click(shop, R.id.find_stores);
        ShadowActivity.PermissionsRequest asked = Shadows.shadowOf(shop).getLastRequestedPermission();
        shop.onRequestPermissionsResult(asked.requestCode, asked.requestedPermissions, new int[]{PackageManager.PERMISSION_DENIED});
        settle();
        check(shop, "12-stores");

        ItemActivity item = open(ItemActivity.class, new Intent(app, ItemActivity.class).putExtra("key", "trung"));
        check(item, "13-item");
        FoodLot eggs = kitchen.group("trung").lots.get(0);
        LotSheet.show(item, eggs, lot -> { }, () -> { });
        settle();
        check(ShadowDialog.getLatestDialog(), "14-lot");
        check(open(RecipeActivity.class, new Intent(app, RecipeActivity.class).putExtra("id", "canh-kimchi")), "15-recipe");
        check(open(CookedActivity.class), "16-cooked");
        kitchen.draft = new Draft(Draft.Source.FRIDGE);
        for (String food : new String[]{"Thịt gà", "Rau muống", "Trứng"}) kitchen.draft.lots.add(kitchen.newLot(food, Dates.today()));
        check(open(ReviewActivity.class), "17-review");
        check(open(StoreActivity.class, new Intent(app, StoreActivity.class)
                .putExtra("id", kitchen.catalog.stores().get(0).id)), "18-store");
        kitchen.saveOrder(order());
        settle();
        check(open(OrdersActivity.class), "19-orders");
        assertTrue(String.join("\n", problems), problems.isEmpty());
    }

    private Order order() {
        Order o = new Order();
        o.storeName = kitchen.catalog.stores().get(0).name;
        o.address = "12 Main St";
        o.slot = (Dates.today() + 1) + "|8";
        o.fee = 15_000;
        o.placed = System.currentTimeMillis();
        o.status = Order.PLACED;
        Order.Line l = new Order.Line();
        l.foodId = "bo";
        l.name = "Thịt bò";
        l.qty = 500.0;
        l.unit = "g";
        l.price = 150_000;
        o.lines.add(l);
        return o;
    }

    private void check(Activity a, String screen) {
        shoot(a, name + screen);
        inspect(a.findViewById(android.R.id.content), screen);
    }

    private void check(Dialog d, String screen) {
        shoot(d.getWindow().getDecorView(), name + screen);
        inspect(d.getWindow().getDecorView(), screen);
    }

    private void inspect(View v, String screen) {
        if (v.getVisibility() != View.VISIBLE) return;
        // Nút Thêm món đã thu tròn thì chữ được giấu đi, chỉ còn dấu cộng và nhãn đọc.
        boolean iconOnly = v instanceof ExtendedFloatingActionButton && !((ExtendedFloatingActionButton) v).isExtended();
        if (v instanceof TextView && !iconOnly) inspectText((TextView) v, screen);
        if (v.isClickable() && v.getWidth() > 0 && !(v instanceof EditText)) {
            float density = v.getResources().getDisplayMetrics().density;
            if (v.getHeight() < 47 * density) problems.add(screen + ": thấp hơn 48dp: " + describe(v));
            if (textAndDescriptions(v).trim().isEmpty() && !screen.contains("lot") && !screen.contains("filters")) {
                problems.add(screen + ": TalkBack không có gì để đọc: " + describe(v));
            }
        }
        if (v instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) inspect(((ViewGroup) v).getChildAt(i), screen);
        }
    }

    private void inspectText(TextView v, String screen) {
        String text = v.getText().toString();
        if (language.equals("en") && VIETNAMESE.matcher(text).find() && !isName(text)) {
            problems.add(screen + ": chưa dịch: " + text);
        }
        Layout layout = v.getLayout();
        if (text.isEmpty() || layout == null || v.getWidth() == 0) return;
        for (int i = 0; i < layout.getLineCount(); i++) {
            if (layout.getEllipsisCount(i) > 0) problems.add(screen + ": bị cắt bằng dấu ba chấm: " + text);
        }
        int room = v.getHeight() - v.getCompoundPaddingTop() - v.getCompoundPaddingBottom();
        if ((!(v instanceof EditText) || v instanceof AutoCompleteTextView) && layout.getHeight() > room + 3) problems.add(screen + ": thiếu chiều cao: " + text);
        if (layout.getLineMax(0) > v.getWidth() + 3) problems.add(screen + ": thiếu chiều ngang: " + text);
        // Từ bị bẻ đôi vì cột quá hẹp.
        for (int i = 0; i < layout.getLineCount() - 1; i++) {
            int end = layout.getLineEnd(i);
            if (end > 0 && end < text.length() && Character.isLetter(text.charAt(end - 1)) && Character.isLetter(text.charAt(end))) {
                problems.add(screen + ": từ bị bẻ đôi: " + text);
                break;
            }
        }
    }

    /** Tên riêng giữ nguyên tiếng Việt ở cả hai ngôn ngữ. */
    private boolean isName(String text) {
        if (text.equals("Tiếng Việt")) return true;
        return kitchen.catalog.stores().stream().anyMatch(s -> text.contains(s.name));
    }

    private static String describe(View v) {
        String id = v.getId() == View.NO_ID ? "" : String.valueOf(v.getId() > 0xffffff ? v.getResources().getResourceEntryName(v.getId()) : v.getId());
        return v.getClass().getSimpleName() + " " + id + " " + textAndDescriptions(v).trim();
    }

    private static String textAndDescriptions(View v) {
        String own = v.getContentDescription() == null ? "" : v.getContentDescription() + " ";
        if (v instanceof TextView) own += ((TextView) v).getText();
        if (v instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) own += textAndDescriptions(((ViewGroup) v).getChildAt(i));
        }
        return own;
    }
}
