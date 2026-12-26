package vn.edu.uel.fridgemate.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.Stock;
import vn.edu.uel.fridgemate.model.BuyItem;
import vn.edu.uel.fridgemate.model.FoodLot;
import vn.edu.uel.fridgemate.model.Order;
import vn.edu.uel.fridgemate.model.PendingCook;
import vn.edu.uel.fridgemate.model.Taste;

/** Lưu, đọc lại, và chuyển dữ liệu dùng thử lên tài khoản. */
@RunWith(RobolectricTestRunner.class)
public class KitchenTest {
    /** Tài khoản giả trong bộ nhớ, thay cho Firestore. */
    private static class FakeAccount implements KitchenStore {
        final Map<String, Map<String, Map<String, Object>>> tables = new HashMap<>();
        Sink sink;

        FakeAccount() {
            for (String t : TABLES) tables.put(t, new HashMap<>());
        }

        void send(boolean confirmed) {
            for (String t : TABLES) {
                List<Map<String, Object>> rows = new ArrayList<>();
                tables.get(t).forEach((id, values) -> {
                    Map<String, Object> row = new HashMap<>(values);
                    row.put(ID, id);
                    rows.add(row);
                });
                sink.onTable(t, rows, confirmed);
            }
        }

        @Override
        public void open(Sink sink) {
            this.sink = sink;
        }

        @Override
        public void put(String table, String id, Map<String, Object> values) {
            tables.get(table).put(id, values);
        }

        @Override
        public void remove(String table, String id) {
            tables.get(table).remove(id);
        }

        @Override
        public void close() { }
    }

    private Kitchen kitchen;

    @Before
    public void setUp() {
        kitchen = TestKitchen.fresh();
    }

    private void settle() {
        for (int i = 0; i < 15; i++) TestKitchen.idle();
    }

    @Test
    public void everythingSurvivesRestart() {
        FoodLot egg = kitchen.newLot("trứng gà", Dates.today());
        egg.qty = 10.0;
        egg.opened = Dates.today();
        kitchen.saveLot(egg);
        kitchen.addBuy("Hành tây", 2.0, "củ");
        Taste taste = new Taste();
        taste.allergies.add("milk");
        taste.diet = Taste.NO_PORK;
        kitchen.setTaste(taste);
        kitchen.rate("canh-trung", 1);
        kitchen.setPending(new PendingCook("canh-trung", 3, "T"));
        Order o = new Order();
        o.storeName = "Chợ";
        Order.Line line = new Order.Line();
        line.name = "Trứng";
        line.unit = "quả";
        line.price = 1000;
        o.lines.add(line);
        kitchen.saveOrder(o);
        settle();

        kitchen = TestKitchen.reopen();
        assertEquals(egg.toMap(), kitchen.lots().get(0).toMap());
        assertEquals("Hành tây", kitchen.buys().get(0).name);
        assertTrue(kitchen.taste().allergies.contains("milk"));
        assertEquals(Taste.NO_PORK, kitchen.taste().diet);
        assertEquals(1, (int) kitchen.ratings().get("canh-trung"));
        assertEquals(3, kitchen.pending().people);
        assertEquals(1000, kitchen.orders().get(0).total());
    }

    @Test
    public void buyingTwiceKeepsOneLineWithTheLargerAmount() {
        assertTrue(kitchen.addBuy("cà rốt", 2.0, "củ"));
        assertFalse(kitchen.addBuy("Cà rốt", 5.0, "củ"));
        assertFalse(kitchen.addBuy("CÀ RỐT", 1.0, "củ"));
        assertEquals(1, kitchen.buys().size());
        assertEquals(5.0, kitchen.buys().get(0).qty, 0);
    }

    @Test
    public void unknownFoodCanStillBeBoughtAndStored() {
        assertTrue(kitchen.addBuy("nước rửa chén", null, null));
        BuyItem b = kitchen.buys().get(0);
        assertNull(b.foodId);
        assertEquals("Nước rửa chén", b.name);
        FoodLot l = kitchen.newLot("Xyz", Dates.today());
        kitchen.saveLot(l);
        assertNotNull(kitchen.group("xyz"));
    }

    @Test
    public void cookingUpdatesStockAndClearsReminder() {
        FoodLot egg = kitchen.newLot("Trứng", Dates.today());
        egg.qty = 4.0;
        kitchen.saveLot(egg);
        kitchen.setPending(new PendingCook("canh-trung", 2, "T"));
        kitchen.cook(Collections.singletonList(new Stock.Used(kitchen.catalog.food("trung"), 4, "quả")));
        assertTrue(kitchen.lots().isEmpty());
        assertNull(kitchen.pending());
    }

    @Test
    public void guestDataMovesIntoAnEmptyAccount() {
        kitchen.saveLot(kitchen.newLot("Trứng", Dates.today()));
        kitchen.setTaste(new Taste());
        settle();
        FakeAccount account = new FakeAccount();
        kitchen.signedIn(account);
        account.send(true);
        settle();
        assertEquals(1, account.tables.get(KitchenStore.LOTS).size());
        assertEquals(1, account.tables.get(KitchenStore.SETTINGS).size());
        kitchen.signedOut();
        TestKitchen.awaitReady(kitchen);
        assertTrue(kitchen.lots().isEmpty());
    }

    @Test
    public void accountWithDataIsNeverMixedWithGuestData() {
        kitchen.saveLot(kitchen.newLot("Trứng", Dates.today()));
        settle();
        FakeAccount account = new FakeAccount();
        account.put(KitchenStore.LOTS, "a", kitchen.newLot("Gạo", Dates.today()).toMap());
        kitchen.signedIn(account);
        account.send(true);
        settle();
        assertEquals(1, account.tables.get(KitchenStore.LOTS).size());
        assertEquals("Gạo", kitchen.lots().get(0).name);
        kitchen.signedOut();
        TestKitchen.awaitReady(kitchen);
        assertEquals("Trứng", kitchen.lots().get(0).name);
    }

    @Test
    public void offlineSignInDoesNotImportOrAskTasteAgain() {
        kitchen.saveLot(kitchen.newLot("Trứng", Dates.today()));
        settle();
        FakeAccount account = new FakeAccount();
        kitchen.signedIn(account);
        account.send(false);
        settle();
        assertTrue(kitchen.isReady());
        assertFalse(kitchen.needsTaste());
        assertTrue(account.tables.get(KitchenStore.LOTS).isEmpty());
    }

    @Test
    public void storageErrorStillOpensTheApp() {
        String[] shown = {null};
        kitchen.setErrorListener(m -> shown[0] = m);
        FakeAccount account = new FakeAccount();
        kitchen.signedIn(account);
        account.sink.onError("lỗi");
        settle();
        assertTrue(kitchen.isReady());
        assertEquals("lỗi", shown[0]);
    }

    @Test
    public void brokenSettingsAreIgnored() {
        FakeAccount account = new FakeAccount();
        account.put(KitchenStore.SETTINGS, "taste", Collections.singletonMap("value", "{hỏng"));
        account.put(KitchenStore.SETTINGS, "pending", Collections.singletonMap("value",
                new PendingCook("mon-da-xoa", 2, "T").toJson()));
        kitchen.signedIn(account);
        account.send(true);
        settle();
        assertTrue(kitchen.isReady());
        assertNull(kitchen.pending());
        assertTrue(kitchen.needsTaste());
    }
}
