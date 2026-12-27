package vn.edu.uel.fridgemate.ui;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.Manifest;
import android.app.Dialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.navigation.NavigationBarView;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import org.robolectric.RuntimeEnvironment;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowActivity;
import org.robolectric.shadows.ShadowDialog;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.HashSet;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Account;
import vn.edu.uel.fridgemate.data.Draft;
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
public class ScreensTest extends ScreenTestBase {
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
        login.findViewById(R.id.register).callOnClick();
        settle();
        assertShows(login, "Bạn điền email và mật khẩu ở hai ô trên");
        shoot(login, "01-login-empty");
        click(login, R.id.guest);
        assertTrue(Account.isGuest(app));
        assertNext(MainActivity.class);
    }

    @Test
    public void changingPasswordChecksTheFieldsFirst() {
        PasswordActivity page = open(PasswordActivity.class);
        TextView current = page.findViewById(R.id.current), changed = page.findViewById(R.id.changed), again = page.findViewById(R.id.again);
        click(page, R.id.save);
        assertShows(page, "Bạn nhập mật khẩu nhé");
        current.setText("Abcdef1!");
        changed.setText("Abcdef1!");
        again.setText("Abcdef2!");
        click(page, R.id.save);
        assertShows(page, "Mật khẩu mới phải khác mật khẩu hiện tại");
        assertShows(page, "Hai lần nhập chưa giống nhau");
        assertFalse(page.isFinishing());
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
        assertFalse("Vừa cất xong không được báo là trong tủ đã có", text(review).contains("Bạn còn"));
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
        assertEquals("Đang hỏi món vừa nấu thì chưa gợi ý thêm", View.GONE, main.findViewById(R.id.suggestion).getVisibility());
        shoot(main, "08-today-asking");
        int before = kitchen.lots().size();
        click(main, R.id.not_cooked);
        assertNull(kitchen.pending());
        assertEquals("Chưa nấu thì kho giữ nguyên", before, kitchen.lots().size());
        assertEquals(View.VISIBLE, main.findViewById(R.id.suggestion).getVisibility());
        assertShows(main, "Nấu món này để dùng kịp");
        shoot(main, "08-today");
        while (next() != null) { }
        click(main, R.id.open_dish);
        assertNext(RecipeActivity.class);
        click(main, R.id.more_dishes);
        assertEquals(R.id.tab_cook, ((BottomNavigationView) main.findViewById(R.id.nav)).getSelectedItemId());
    }

    @Test
    public void bellShowsADotOnlyForUnseenNews() {
        kitchen.setTaste(new Taste());
        MainActivity main = tab(R.id.tab_today);
        View dot = main.findViewById(R.id.bell_dot);
        assertEquals(View.GONE, dot.getVisibility());
        assertShows(open(NoticesActivity.class), "Chưa có tin nào");

        kitchen.loadSample();
        kitchen.setPending(new PendingCook("canh-kimchi", 2, "C"));
        settle();
        assertEquals(View.VISIBLE, dot.getVisibility());
        click(main, R.id.bell);
        assertNext(NoticesActivity.class);
        NoticesActivity notices = open(NoticesActivity.class);
        assertShows(notices, "Bạn đã nấu Canh kimchi đậu hũ chưa?");
        assertShows(notices, "Thịt gà");
        assertShows(notices, "ước tính");
        shoot(notices, "20-notices");
        kitchen.setPending(null);
        settle();
        assertEquals("Xem rồi thì hết chấm đỏ", View.GONE, dot.getVisibility());

        Order o = new Order();
        o.storeName = "Chợ Sớm Mai";
        o.slot = (Dates.today() + 1) + "|8";
        o.status = Order.PLACED;
        kitchen.saveOrder(o);
        settle();
        assertEquals("Đơn mới lại có chấm đỏ", View.VISIBLE, dot.getVisibility());
        assertShows(notices, "Đơn thử ở Chợ Sớm Mai");
    }

    @Test
    public void sampleDataStartsTheDemoAgain() {
        readyKitchen();
        kitchen.saveOrder(new Order());
        Notices.markSeen(app, kitchen);
        MainActivity main = tab(R.id.tab_today);
        View dot = main.findViewById(R.id.bell_dot);
        assertEquals(View.GONE, dot.getVisibility());
        DemoActivity demo = open(DemoActivity.class);
        click(demo, R.id.sample);
        dialog().getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick();
        settle();
        main = tab(R.id.tab_today);
        assertEquals(View.VISIBLE, main.findViewById(R.id.bell_dot).getVisibility());
        assertEquals("Đơn cũ đã xóa", 0, kitchen.orders().size());
    }

    @Test
    public void storedItemIsVisibleDespiteAnOldSearch() {
        readyKitchen();
        MainActivity main = tab(R.id.tab_pantry);
        TextView search = main.findViewById(R.id.search);
        search.setText("trung");
        settle();
        assertNull(find(main.findViewById(R.id.list), "Kimchi"));
        main.onNewIntent(new Intent(app, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, R.id.tab_pantry));
        settle();
        assertEquals("", search.getText().toString());
        assertNotNull(find(main.findViewById(R.id.list), "Kimchi"));
    }

    @Test
    public void keyboardHidesTheAddButton() {
        readyKitchen();
        MainActivity main = tab(R.id.tab_pantry);
        main.onKeyboard(true);
        assertEquals(View.GONE, main.findViewById(R.id.add).getVisibility());
        main.onKeyboard(false);
        assertEquals(View.VISIBLE, main.findViewById(R.id.add).getVisibility());
    }

    @Test
    public void searchingThePantryKeepsResultsInView() {
        readyKitchen();
        MainActivity main = tab(R.id.tab_pantry);
        TextView search = main.findViewById(R.id.search);
        search.requestFocus();
        search.setText("trung");
        main.onKeyboard(true);
        settle();
        assertEquals("Hình tủ cất đi để thấy kết quả", View.GONE, main.findViewById(R.id.fridge).getVisibility());
        assertEquals(View.GONE, main.findViewById(R.id.nav).getVisibility());
        shoot(main, "09-pantry-typing");
        main.onKeyboard(false);
        assertEquals(View.VISIBLE, main.findViewById(R.id.fridge).getVisibility());
        assertEquals(View.VISIBLE, main.findViewById(R.id.nav).getVisibility());
    }

    /** Nút phải nằm trọn trong các khung chứa nó, không bị cắt mép. */
    private static void assertInsideParents(View v) {
        int bottom = v.getBottom();
        for (View p = (View) v.getParent(); p.getParent() instanceof View; p = (View) p.getParent()) {
            assertTrue(p + " cao " + p.getHeight() + ", nút tới " + bottom, bottom + p.getPaddingBottom() <= p.getHeight());
            bottom += p.getTop();
        }
    }

    @Test
    public void rareFiltersStayFoldedUntilNeeded() {
        readyKitchen();
        MainActivity main = tab(R.id.tab_cook);
        click(main, R.id.more);
        Dialog sheet = ShadowDialog.getLatestDialog();
        assertEquals(View.GONE, sheet.findViewById(R.id.more_box).getVisibility());
        assertInsideParents(sheet.findViewById(R.id.done));
        click(sheet.findViewById(R.id.more));
        assertEquals(View.VISIBLE, sheet.findViewById(R.id.more_box).getVisibility());
        shoot(sheet.getWindow().getDecorView(), "12-filters-all");
        sheet.dismiss();
        kitchen.request.level = 1;
        click(main, R.id.more);
        assertEquals("Đang lọc thì phải thấy điều kiện đó", View.VISIBLE,
                ShadowDialog.getLatestDialog().findViewById(R.id.more_box).getVisibility());
    }

    @Test
    public void unknownAmountsReadNaturally() {
        readyKitchen();
        FoodLot known = kitchen.newLot("Trứng", null), unknown = kitchen.newLot("Trứng", null);
        known.qty = 2.0;
        assertTrue(Shelf.knowsAmount(Arrays.asList(known)));
        assertFalse(Shelf.knowsAmount(Arrays.asList(known, unknown)));
    }

    @Test
    public void tabStaysBlankUntilTheKitchenIsLoaded() {
        readyKitchen();
        MainActivity main = tab(R.id.tab_pantry);
        kitchen.signedOut();
        assertFalse(kitchen.isReady());
        main.openTab(R.id.tab_today);
        main.getSupportFragmentManager().executePendingTransactions();
        View today = main.getSupportFragmentManager().findFragmentByTag(String.valueOf(R.id.tab_today)).requireView();
        assertEquals(View.INVISIBLE, today.getVisibility());
        settle();
        assertTrue(kitchen.isReady());
        assertEquals(View.VISIBLE, today.getVisibility());
        assertEquals(View.GONE, today.findViewById(R.id.pending).getVisibility());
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
    public void pantryDrawingFiltersByPlace() {
        readyKitchen();
        MainActivity main = tab(R.id.tab_pantry);
        ViewGroup fridge = main.findViewById(R.id.fridge);
        assertEquals(View.GONE, main.findViewById(R.id.showing).getVisibility());
        click(fridge.getChildAt(1));
        String list = text(main.findViewById(R.id.list));
        assertTrue(list, list.contains("Thịt heo") && !list.contains("Trứng"));
        assertShows(main, "Đang xem: Ngăn đông");
        shoot(main, "09-pantry-freezer");
        click(main, R.id.filter);
        ListView items = dialog().getListView();
        items.performItemClick(items.getChildAt(2), 2, 2);
        settle();
        assertShows(main, "Đang xem: Ngăn đông, Rau củ quả");
        click(main, R.id.showing);
        assertTrue(text(main.findViewById(R.id.list)).contains("Trứng"));
        click(fridge.getChildAt(0));
        click(fridge.getChildAt(0));
        assertEquals("Bấm lại ngăn đang chọn thì bỏ lọc", View.GONE, main.findViewById(R.id.showing).getVisibility());
    }

    @Test
    public void addButtonShrinksWhileScrolling() {
        readyKitchen();
        MainActivity main = tab(R.id.tab_pantry);
        ExtendedFloatingActionButton add = main.findViewById(R.id.add);
        assertTrue(add.isExtended());
        main.findViewById(R.id.scroll).scrollTo(0, 300);
        settle();
        assertFalse(add.isExtended());
        assertEquals("Thêm món", add.getContentDescription().toString());
        main.openTab(R.id.tab_today);
        settle();
        assertTrue("Tab khác đang ở đầu trang", add.isExtended());
    }

    @Test
    public void dislikesAreSearchedByName() {
        readyKitchen();
        TasteActivity taste = open(TasteActivity.class);
        ChipGroup chips = taste.findViewById(R.id.dislikes);
        assertEquals(6, chips.getChildCount());
        TextView search = taste.findViewById(R.id.dislike);
        search.setText("cai ngot");
        search.onEditorAction(EditorInfo.IME_ACTION_DONE);
        settle();
        assertEquals(7, chips.getChildCount());
        search.setText("Hành tây");
        search.onEditorAction(EditorInfo.IME_ACTION_DONE);
        settle();
        assertEquals("Món đã có nút thì chỉ chọn nút đó", 7, chips.getChildCount());
        shoot(taste, "02-taste-dislikes");
        click(taste, R.id.save);
        assertEquals(new HashSet<>(Arrays.asList("caingot", "hanhtay")), kitchen.taste().dislikes);
        assertEquals("Mở lại vẫn thấy món đã chọn", 7,
                ((ChipGroup) open(TasteActivity.class).findViewById(R.id.dislikes)).getChildCount());
    }

    @Test
    public void itemSuggestsTwoDishes() {
        readyKitchen();
        ItemActivity item = open(ItemActivity.class, new Intent(app, ItemActivity.class).putExtra("key", "trung"));
        assertShows(item, "Nấu gì với trứng");
        assertEquals(2, ((RecyclerView) item.findViewById(R.id.dishes)).getAdapter().getItemCount());
        ItemActivity check = open(ItemActivity.class, new Intent(app, ItemActivity.class).putExtra("key", "cachua"));
        assertEquals("Món cần kiểm tra thì không rủ nấu", View.GONE, check.findViewById(R.id.dishes_box).getVisibility());
        while (next() != null) { }
        click(item, R.id.cook);
        assertNext(MainActivity.class);
        assertTrue(kitchen.request.mustUse.contains("trung"));
    }

    @Test
    public void itemLevelsAndUndo() {
        readyKitchen();
        ItemActivity item = open(ItemActivity.class, new Intent(app, ItemActivity.class).putExtra("key", "trung"));
        assertShows(item, "Bạn đã mua 2 lần");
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
        assertShows(main, "Mình chưa tìm được món hợp");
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
        assertShows(recipe, "Nấu xong, cập nhật tủ bếp");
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
    public void deniedLocationCanBeAllowedLater() {
        readyKitchen();
        MainActivity main = tab(R.id.tab_shop);
        assertEquals(View.GONE, main.findViewById(R.id.allow_location).getVisibility());
        click(main, R.id.find_stores);
        denyLocation(main);
        assertEquals(View.VISIBLE, main.findViewById(R.id.allow_location).getVisibility());
        assertNull("Lần đầu từ chối thì không tự mở cài đặt", openedSettings(main));

        // Android không hiện hộp hỏi nữa nên phải mở trang cài đặt của app.
        click(main, R.id.allow_location);
        denyLocation(main);
        Intent settings = openedSettings(main);
        assertNotNull(settings);
        assertEquals("package:" + app.getPackageName(), settings.getDataString());

        Shadows.shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION);
        LocationManager m = app.getSystemService(LocationManager.class);
        for (String p : m.getAllProviders()) Shadows.shadowOf(m).setProviderEnabled(p, false);
        main.getSupportFragmentManager().findFragmentByTag(String.valueOf(R.id.tab_shop)).onStart();
        settle();
        assertShows(main, "Điện thoại đang tắt vị trí");
        assertEquals(View.GONE, main.findViewById(R.id.allow_location).getVisibility());
    }

    /** Robolectric ghi cả hộp hỏi quyền vào danh sách màn hình đã mở, nên phải lọc ra. */
    private Intent openedSettings(MainActivity main) {
        Intent i;
        while ((i = Shadows.shadowOf(main).getNextStartedActivity()) != null) {
            if (Settings.ACTION_APPLICATION_DETAILS_SETTINGS.equals(i.getAction())) return i;
        }
        return null;
    }

    private void denyLocation(MainActivity main) {
        ShadowActivity.PermissionsRequest asked = Shadows.shadowOf(main).getLastRequestedPermission();
        main.onRequestPermissionsResult(asked.requestCode, asked.requestedPermissions,
                new int[]{PackageManager.PERMISSION_DENIED});
        settle();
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
        assertEquals("100|8", StoreActivity.slots(100, LocalTime.of(6, 0)).get(0));
        assertEquals("101|8", StoreActivity.slots(100, LocalTime.of(17, 30)).get(0));
        assertEquals("11/4, 8 đến 10 giờ", StoreActivity.slotName("100|8"));
        assertEquals("Đơn cũ giữ nguyên chữ", "Hôm nay, 8 đến 10 giờ", StoreActivity.slotName("Hôm nay, 8 đến 10 giờ"));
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
        while (next() != null) { }
        click(main, R.id.demo);
        assertNext(DemoActivity.class);
        DemoActivity demo = open(DemoActivity.class);
        shoot(demo, "21-demo");
        click(demo, R.id.test_cook);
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

    @Test
    public void rotatingKeepsWhatIsBeingDone() {
        readyKitchen();
        MainActivity main = tab(R.id.tab_shop);
        ((TextView) main.findViewById(R.id.new_item)).setText("Nước mắm");
        rotate("+w804dp-h360dp-land");
        assertSame("Xoay máy không được mở lại màn hình", main, opened.get(opened.size() - 1).get());
        assertEquals(View.VISIBLE, main.findViewById(R.id.rail).getVisibility());
        assertEquals(View.GONE, main.findViewById(R.id.nav).getVisibility());
        assertEquals(R.id.tab_shop, ((NavigationBarView) main.findViewById(R.id.rail)).getSelectedItemId());
        assertEquals("Nước mắm", ((TextView) main.findViewById(R.id.new_item)).getText().toString());
        ((NavigationBarView) main.findViewById(R.id.rail)).setSelectedItemId(R.id.tab_me);
        settle();
        rotate("+w360dp-h804dp-port");
        assertEquals(View.VISIBLE, main.findViewById(R.id.nav).getVisibility());
        assertEquals(R.id.tab_me, ((NavigationBarView) main.findViewById(R.id.nav)).getSelectedItemId());
        assertShows(main, "Khẩu vị của nhà");
    }

    @Test
    public void policiesOpenFromLoginAndFromMe() {
        TextView agree = open(LoginActivity.class).findViewById(R.id.agree);
        android.text.style.ClickableSpan[] links = ((android.text.Spanned) agree.getText())
                .getSpans(0, agree.length(), android.text.style.ClickableSpan.class);
        assertEquals(2, links.length);
        for (android.text.style.ClickableSpan link : links) {
            link.onClick(agree);
            assertNext(PolicyActivity.class);
        }
        readyKitchen();
        MainActivity me = tab(R.id.tab_me);
        while (next() != null) { }
        click(me, R.id.policy);
        assertNext(PolicyActivity.class);
        PolicyActivity policy = open(PolicyActivity.class);
        assertShows(policy, "8. Thay đổi và liên hệ");
        click(find(policy.getWindow().getDecorView(), "Điều khoản"));
        assertShows(policy, "6. Về dự án");
    }

    private void rotate(String qualifiers) {
        RuntimeEnvironment.setQualifiers(qualifiers);
        opened.get(opened.size() - 1).configurationChange(app.getResources().getConfiguration());
        settle();
    }
}
