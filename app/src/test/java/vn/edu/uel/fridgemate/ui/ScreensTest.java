package vn.edu.uel.fridgemate.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.Manifest;
import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.location.LocationManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.test.core.app.ApplicationProvider;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowActivity;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Account;
import vn.edu.uel.fridgemate.data.Draft;
import vn.edu.uel.fridgemate.data.Kitchen;
import vn.edu.uel.fridgemate.data.TestKitchen;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.model.BuyItem;
import vn.edu.uel.fridgemate.model.FoodLot;
import vn.edu.uel.fridgemate.model.Order;
import vn.edu.uel.fridgemate.model.PendingCook;
import vn.edu.uel.fridgemate.model.Store;
import vn.edu.uel.fridgemate.model.Taste;

/**
 * Mở từng màn hình như người dùng, bấm nút và kiểm tra kết quả.
 * Ảnh chụp mỗi màn hình được lưu ở app/build/screens.
 */
@RunWith(RobolectricTestRunner.class)
public class ScreensTest {
    private final List<ActivityController<?>> opened = new ArrayList<>();
    private Application app;
    private Kitchen kitchen;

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

    private <T extends Activity> T open(Class<T> type, Intent intent) {
        ActivityController<T> c = Robolectric.buildActivity(type, intent).setup();
        opened.add(c);
        settle();
        return c.get();
    }

    private <T extends Activity> T open(Class<T> type) {
        return open(type, new Intent(app, type));
    }

    private MainActivity tab(int tab) {
        return open(MainActivity.class, new Intent(app, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, tab));
    }

    private static void settle() {
        for (int i = 0; i < 4; i++) TestKitchen.idle();
    }

    private void readyKitchen() {
        kitchen.setTaste(new Taste());
        kitchen.loadSample();
        settle();
    }

    private static void click(View v) {
        assertNotNull(v);
        assertTrue("Nút đang bị khóa", v.isEnabled());
        v.performClick();
        settle();
    }

    private static void click(Activity a, int id) {
        click(a.findViewById(id));
    }

    private static String text(View v) {
        StringBuilder out = new StringBuilder();
        if (v.getVisibility() != View.VISIBLE) return "";
        if (v instanceof TextView) out.append(((TextView) v).getText()).append('\n');
        if (v instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) out.append(text(((ViewGroup) v).getChildAt(i)));
        }
        return out.toString();
    }

    private static String text(Activity a) {
        return text(a.getWindow().getDecorView());
    }

    private static void assertShows(Activity a, String expected) {
        assertTrue("Thiếu chữ \"" + expected + "\" trong:\n" + text(a), text(a).contains(expected));
    }

    private static View find(View root, String label) {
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

    private static AlertDialog dialog() {
        settle();
        return (AlertDialog) ShadowDialog.getLatestDialog();
    }

    private Intent next() {
        return Shadows.shadowOf(app).getNextStartedActivity();
    }

    private void assertNext(Class<?> type) {
        Intent i = next();
        assertNotNull("Không mở " + type.getSimpleName(), i);
        assertEquals(type.getName(), i.getComponent().getClassName());
    }

    private static void shoot(View root, String name) {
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

    private static void shoot(Activity a, String name) {
        shoot(a.getWindow().getDecorView(), name);
        View scroll = a.findViewById(R.id.scroll);
        if (scroll != null) shootWhole((ViewGroup) scroll, name + "-full");
    }

    /** Vẽ cả phần phải cuộn mới thấy. */
    private static void shootWhole(ViewGroup scroll, String name) {
        View all = scroll.getChildAt(0);
        shoot(all, name);
    }

    // Lần đầu mở app

    @Test
    public void firstLaunchAsksToSignInOrTry() {
        Account.setGuest(app, false);
        open(MainActivity.class);
        assertNext(LoginActivity.class);
        LoginActivity login = open(LoginActivity.class);
        assertFalse(login.findViewById(R.id.sign_in).isEnabled());
        assertShows(login, "chưa nối Firebase");
        shoot(login, "01-login");
        click(login, R.id.guest);
        assertTrue(Account.isGuest(app));
        assertNext(MainActivity.class);
    }

    @Test
    public void newKitchenGoesThroughTasteThenScan() {
        MainActivity main = tab(R.id.tab_today);
        assertNext(TasteActivity.class);
        assertShows(main, "Tủ bếp đang trống");
        shoot(main, "03-today-empty");
        TasteActivity taste = open(TasteActivity.class,
                new Intent(app, TasteActivity.class).putExtra(TasteActivity.EXTRA_FIRST, true));
        ((Chip) find(taste.findViewById(R.id.allergies), "Trứng")).setChecked(true);
        shoot(taste, "02-taste");
        click(taste, R.id.save);
        assertTrue(kitchen.taste().allergies.contains("egg"));
        assertNext(ScanActivity.class);
    }

    @Test
    public void skippingTasteDoesNotAskAgain() {
        TasteActivity taste = open(TasteActivity.class,
                new Intent(app, TasteActivity.class).putExtra(TasteActivity.EXTRA_FIRST, true));
        click(taste, R.id.skip);
        assertFalse(kitchen.needsTaste());
    }

    // Quét và xem lại

    @Test
    public void scanWithoutFirebaseExplainsAndOffersSample() {
        ScanActivity scan = open(ScanActivity.class);
        assertShows(scan, "chưa nối Firebase");
        shoot(scan, "04-scan");
        click(scan, R.id.sample);
        assertNext(ReviewActivity.class);
        assertTrue(kitchen.draft.sample);

        ReviewActivity review = open(ReviewActivity.class);
        assertShows(review, "không phải AI");
        shoot(review, "05-review");
        click(review, R.id.save);
        assertTrue("Chưa trả lời ngày mua thì chưa lưu", kitchen.lots().isEmpty());
        ((Chip) ((ChipGroup) review.findViewById(R.id.when)).getChildAt(1)).setChecked(true);
        settle();
        click(review, R.id.save);
        assertEquals(6, kitchen.lots().size());
        for (FoodLot l : kitchen.lots()) {
            assertEquals(Dates.today() - 3, (long) l.bought);
            assertNull("Không được tự đoán số lượng từ ảnh", l.qty);
        }
        assertNext(MainActivity.class);
    }

    @Test
    public void notRememberingTheDateMarksFreshFoodForChecking() {
        kitchen.draft = new Draft(Draft.Source.FRIDGE);
        kitchen.draft.lots.add(kitchen.newLot("Cà chua", null));
        ReviewActivity review = open(ReviewActivity.class);
        ((Chip) ((ChipGroup) review.findViewById(R.id.when)).getChildAt(2)).setChecked(true);
        settle();
        assertShows(review, "Chưa rõ ngày mua");
        click(review, R.id.save);
        assertNull(kitchen.lots().get(0).expires);
    }

    @Test
    public void receiptScreenWorksWithoutFirebase() {
        ScanActivity scan = open(ScanActivity.class, new Intent(app, ScanActivity.class).putExtra(ScanActivity.EXTRA_RECEIPT, true));
        assertFalse(text(scan).contains("Firebase"));
        assertShows(scan, "không gửi đi đâu");
        shoot(scan, "06-receipt");
    }

    @Test
    public void lostDraftClosesReview() {
        kitchen.draft = null;
        assertTrue(open(ReviewActivity.class).isFinishing());
    }

    @Test
    public void typingByHandFillsInWhatTheAppKnows() {
        kitchen.draft = new Draft(Draft.Source.MANUAL);
        ReviewActivity review = open(ReviewActivity.class);
        Dialog sheet = ShadowDialog.getLatestDialog();
        assertNotNull(sheet);
        click(sheet.findViewById(R.id.save));
        assertTrue("Thiếu tên thì chưa đóng", sheet.isShowing());
        ((TextView) sheet.findViewById(R.id.name)).setText("trứng gà");
        settle();
        assertEquals("quả", ((TextView) sheet.findViewById(R.id.unit)).getText().toString());
        ((TextView) sheet.findViewById(R.id.qty)).setText("abc");
        click(sheet.findViewById(R.id.save));
        assertTrue("Số sai thì chưa đóng", sheet.isShowing());
        ((TextView) sheet.findViewById(R.id.qty)).setText("10");
        shoot(sheet.getWindow().getDecorView(), "07-add-by-hand");
        click(sheet.findViewById(R.id.save));
        assertShows(review, "Trứng gà");
        click(review, R.id.save);
        assertEquals(10.0, kitchen.lots().get(0).qty, 0);
        assertEquals("trung", kitchen.lots().get(0).foodId);
        assertEquals(Dates.today() + 28, (long) kitchen.lots().get(0).expires);
    }

    // Kho

    @Test
    public void todayShowsWhatMatters() {
        readyKitchen();
        kitchen.setPending(new PendingCook("canh-kimchi", 2, "C"));
        MainActivity main = tab(R.id.tab_today);
        assertShows(main, "món nên dùng sớm");
        assertShows(main, "Bạn đã nấu Canh kimchi đậu hũ chưa?");
        assertShows(main, "món cần kiểm tra");
        assertShows(main, "Hành tây");
        shoot(main, "08-today");
        int before = kitchen.lots().size();
        click(main, R.id.not_cooked);
        assertNull(kitchen.pending());
        assertEquals("Chưa nấu thì kho giữ nguyên", before, kitchen.lots().size());
    }

    @Test
    public void pantryFiltersAndSearches() {
        readyKitchen();
        MainActivity main = tab(R.id.tab_pantry);
        shoot(main, "09-pantry");
        ((TextView) main.findViewById(R.id.search)).setText("trung");
        settle();
        String list = text(main.findViewById(R.id.list));
        assertTrue(list, list.contains("Trứng") && !list.contains("Thịt gà"));
        ((TextView) main.findViewById(R.id.search)).setText("zzz");
        settle();
        assertShows(main, "Không có món nào khớp");
        main.openPantry(PantryFragment.CHECK);
        settle();
        list = text(main.findViewById(R.id.list));
        assertTrue(list, list.contains("Cà chua") && !list.contains("Gạo"));
    }

    @Test
    public void itemLevelsAndUndo() {
        readyKitchen();
        ItemActivity item = open(ItemActivity.class, new Intent(app, ItemActivity.class).putExtra("key", "trung"));
        assertShows(item, "2 lần mua");
        shoot(item, "10-item");
        click(item, R.id.little);
        assertTrue(kitchen.group("trung").isLow());
        click(item, R.id.much);
        assertFalse(kitchen.group("trung").isLow());
        click(item, R.id.none);
        assertNull(kitchen.group("trung"));
        click(dialog().getButton(AlertDialog.BUTTON_NEUTRAL));
        assertEquals("10 quả", Shelf.totalAmount(kitchen.group("trung").lots));
        assertFalse(item.isFinishing());
        click(item, R.id.none);
        click(dialog().getButton(AlertDialog.BUTTON_POSITIVE));
        assertNotNull(kitchen.findBuy("Trứng"));
        assertTrue(item.isFinishing());
    }

    // Nấu

    @Test
    public void cookTabRespectsConditions() {
        readyKitchen();
        MainActivity main = tab(R.id.tab_cook);
        shoot(main, "11-cook");
        ((TextView) main.findViewById(R.id.search)).setText("không có món này");
        settle();
        assertShows(main, "Không có món nào hợp");
        click(main, R.id.more);
        Dialog sheet = ShadowDialog.getLatestDialog();
        shoot(sheet.getWindow().getDecorView(), "12-filters");
        click(sheet.findViewById(R.id.clear));
        assertEquals(0, kitchen.request.extraCount());
    }

    @Test
    public void cookingFlowDeductsOnlyAfterConfirming() {
        readyKitchen();
        kitchen.request.people = 2;
        RecipeActivity recipe = open(RecipeActivity.class, new Intent(app, RecipeActivity.class).putExtra("id", "canh-trung"));
        shoot(recipe, "13-recipe");
        double eggs = 0;
        for (FoodLot l : kitchen.group("trung").lots) eggs += l.qty;
        click(recipe, R.id.cook);
        assertNotNull(kitchen.pending());
        assertEquals("Bấm nấu thì chưa trừ", 10, eggs, 0);
        assertShows(recipe, "Nấu xong, cập nhật kho");
        while (next() != null) { }
        click(recipe, R.id.cook);
        assertNext(CookedActivity.class);

        CookedActivity cooked = open(CookedActivity.class);
        shoot(cooked, "14-cooked-edit");
        click(cooked, R.id.confirm);
        assertNull(kitchen.pending());
        double left = 0;
        for (FoodLot l : kitchen.group("trung").lots) left += l.qty;
        assertTrue(left < eggs);
        assertShows(cooked, "Trứng: dùng");
        assertShows(cooked, "Cà chua còn bao nhiêu?");
        shoot(cooked, "15-cooked-result");
        click(cooked, R.id.like);
        assertEquals(1, (int) kitchen.ratings().get("canh-trung"));
        click(find(cooked.findViewById(R.id.asks), "Hết"));
        assertNull(kitchen.group("cachua"));
    }

    @Test
    public void badAmountStopsBeforeChangingStock() {
        readyKitchen();
        kitchen.setPending(new PendingCook("canh-trung", 2, "T"));
        CookedActivity cooked = open(CookedActivity.class);
        ((TextView) cooked.findViewById(R.id.input)).setText("1.2.3");
        click(cooked, R.id.confirm);
        assertNotNull(kitchen.pending());
    }

    @Test
    public void oldNotificationDoesNotDeductTwice() {
        readyKitchen();
        int before = kitchen.lots().size();
        CookedActivity cooked = open(CookedActivity.class, new Intent(app, CookedActivity.class).putExtra(CookedActivity.EXTRA_AUTO, true));
        assertTrue(cooked.isFinishing());
        assertEquals(before, kitchen.lots().size());
    }

    @Test
    public void missingIngredientsGoToTheShoppingList() {
        kitchen.setTaste(new Taste());
        RecipeActivity recipe = open(RecipeActivity.class, new Intent(app, RecipeActivity.class).putExtra("id", "bo-hanhtay"));
        click(recipe, R.id.missing);
        assertNotNull(kitchen.findBuy("Thịt bò"));
        assertNotNull(kitchen.findBuy("Hành tây"));
    }

    // Đi chợ

    @Test
    public void shoppingWarnsAboutFoodStillInStock() {
        readyKitchen();
        MainActivity main = tab(R.id.tab_shop);
        ((TextView) main.findViewById(R.id.new_item)).setText("trứng gà");
        click(main, R.id.add_item);
        AlertDialog d = dialog();
        assertTrue(d.isShowing());
        assertNull(kitchen.findBuy("trứng gà"));
        click(d.getButton(AlertDialog.BUTTON_POSITIVE));
        assertNotNull(kitchen.findBuy("trứng gà"));
    }

    @Test
    public void deniedLocationStillComparesPrices() {
        readyKitchen();
        kitchen.addBuy("Thịt bò", 300.0, "g");
        MainActivity main = tab(R.id.tab_shop);
        click(main, R.id.find_stores);
        // Từ chối quyền: trả kết quả rỗng cho yêu cầu vừa gửi.
        ShadowActivity.PermissionsRequest asked = Shadows.shadowOf(main).getLastRequestedPermission();
        assertEquals(Manifest.permission.ACCESS_COARSE_LOCATION, asked.requestedPermissions[0]);
        main.onRequestPermissionsResult(asked.requestCode, asked.requestedPermissions,
                new int[]{PackageManager.PERMISSION_DENIED});
        settle();
        assertShows(main, "Bạn chưa cho phép vị trí");
        assertShows(main, "giá mẫu");
        shoot(main, "16-shop");
    }

    @Test
    public void locationSwitchedOffFallsBack() {
        readyKitchen();
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION);
        LocationManager m = app.getSystemService(LocationManager.class);
        for (String p : m.getAllProviders()) Shadows.shadowOf(m).setProviderEnabled(p, false);
        MainActivity main = tab(R.id.tab_shop);
        click(main, R.id.find_stores);
        assertShows(main, "Điện thoại đang tắt vị trí");
    }

    @Test
    public void boughtItemsAreReviewedThenStored() {
        kitchen.setTaste(new Taste());
        kitchen.addBuy("Cà rốt", 3.0, "củ");
        kitchen.addBuy("Trứng", 10.0, "quả");
        BuyItem b = kitchen.buys().get(0);
        b.done = true;
        kitchen.saveBuy(b);
        MainActivity main = tab(R.id.tab_shop);
        click(main, R.id.bought);
        assertNext(ReviewActivity.class);
        click(open(ReviewActivity.class), R.id.save);
        assertEquals(1, kitchen.lots().size());
        assertEquals(3.0, kitchen.lots().get(0).qty, 0);
        assertEquals("Trứng", kitchen.buys().get(0).name);
        assertEquals(1, kitchen.buys().size());
    }

    @Test
    public void mockOrderFromCheckoutToPantry() {
        kitchen.setTaste(new Taste());
        kitchen.addBuy("Thịt gà", 600.0, "g");
        kitchen.addBuy("Trứng", 10.0, "quả");
        String store = null;
        for (Store s : kitchen.catalog.stores()) if (s.delivers && store == null) store = s.id;
        StoreActivity screen = open(StoreActivity.class, new Intent(app, StoreActivity.class).putExtra("id", store)
                .putExtra("lat", 10.87).putExtra("lng", 106.78));
        click(screen, R.id.order);
        assertTrue("Thiếu địa chỉ thì chưa đặt", kitchen.orders().isEmpty());
        ((TextView) screen.findViewById(R.id.address)).setText("Ký túc xá khu B");
        shoot(screen, "17-store");
        click(screen, R.id.order);
        assertEquals(1, kitchen.orders().size());
        assertTrue(kitchen.buys().isEmpty());
        assertNext(OrdersActivity.class);

        OrdersActivity orders = open(OrdersActivity.class);
        shoot(orders, "18-orders");
        click(orders, R.id.cancel);
        click(dialog().getButton(AlertDialog.BUTTON_POSITIVE));
        assertEquals("Hủy đơn thì món quay lại danh sách", 2, kitchen.buys().size());

        Order again = kitchen.orders().get(0);
        again.status = Order.PLACED;
        kitchen.saveOrder(again);
        settle();
        click(orders, R.id.receive);
        assertNext(ReviewActivity.class);
        click(open(ReviewActivity.class), R.id.save);
        assertEquals(Order.STORED, kitchen.orders().get(0).status);
        assertEquals(2, kitchen.lots().size());
    }

    @Test
    public void pickupStoreHasNoCheckout() {
        kitchen.addBuy("Trứng", 10.0, "quả");
        for (Store s : kitchen.catalog.stores()) {
            if (s.delivers) continue;
            StoreActivity screen = open(StoreActivity.class, new Intent(app, StoreActivity.class).putExtra("id", s.id));
            assertEquals(View.GONE, screen.findViewById(R.id.order).getVisibility());
            return;
        }
    }

    @Test
    public void deliverySlotsSkipThePast() {
        assertTrue(StoreActivity.slots(LocalTime.of(6, 0))[0].startsWith("Hôm nay, 8"));
        assertTrue(StoreActivity.slots(LocalTime.of(17, 30))[0].startsWith("Ngày mai, 8"));
    }

    // Của tôi

    @Test
    public void meTabWorksForGuests() {
        readyKitchen();
        kitchen.rate("canh-trung", 1);
        kitchen.rate("ga-khogung", -1);
        MainActivity main = tab(R.id.tab_me);
        assertShows(main, "Đang dùng thử trên máy này");
        assertShows(main, "Không hợp: Gà kho gừng cay");
        assertShows(main, "chưa cho phép FridgeMate gửi thông báo");
        shoot(main, "19-me");
        click(main, R.id.test_cook);
        assertNull("Chưa nấu gì thì không có câu hỏi", kitchen.pending());
    }

    @Test
    public void emptyKitchenHasNoBrokenTabs() {
        kitchen.setTaste(new Taste());
        MainActivity main = tab(R.id.tab_today);
        BottomNavigationView nav = main.findViewById(R.id.nav);
        for (int id : new int[]{R.id.tab_pantry, R.id.tab_cook, R.id.tab_shop, R.id.tab_me, R.id.tab_today}) {
            nav.setSelectedItemId(id);
            settle();
        }
        nav.setSelectedItemId(R.id.tab_shop);
        settle();
        assertShows(main, "Chưa có gì cần mua");
        assertTrue(open(OrdersActivity.class).findViewById(R.id.empty).getVisibility() == View.VISIBLE);
    }

    @Test
    public void screensSurviveRecreation() {
        readyKitchen();
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class,
                new Intent(app, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, R.id.tab_cook)).setup();
        settle();
        c.recreate();
        settle();
        opened.add(c);
        assertShows(c.get(), "Nấu gì");
        int visible = 0;
        for (Fragment f : c.get().getSupportFragmentManager().getFragments()) if (!f.isHidden()) visible++;
        assertEquals(1, visible);
    }
}
