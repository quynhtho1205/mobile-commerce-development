package vn.edu.uel.fridgemate.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import vn.edu.uel.fridgemate.data.Catalog;
import vn.edu.uel.fridgemate.model.BuyItem;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.FoodLot;
import vn.edu.uel.fridgemate.model.Recipe;
import vn.edu.uel.fridgemate.model.Store;
import vn.edu.uel.fridgemate.model.Taste;

/** Quy tắc hạn dùng, gợi ý món, trừ kho, so giá và đọc hóa đơn. */
@RunWith(RobolectricTestRunner.class)
public class KitchenLogicTest {
    private static final long TODAY = 20_000;

    private Catalog catalog;
    private Shelf shelf;
    private RecipeEngine engine;

    @Before
    public void setUp() {
        catalog = Catalog.get(ApplicationProvider.getApplicationContext());
        shelf = new Shelf(catalog);
        engine = new RecipeEngine(catalog, shelf);
    }

    private FoodLot lot(String food, Double qty, Long bought) {
        Food f = catalog.food(food);
        FoodLot l = new FoodLot();
        l.foodId = food;
        l.name = f.name;
        l.category = f.category;
        l.place = f.place;
        l.unit = f.unit;
        l.qty = qty;
        l.bought = bought;
        shelf.estimate(l);
        return l;
    }

    // Đoán món

    @Test
    public void guessesFoodFromName() {
        assertEquals("trung", catalog.guess("trứng gà").food.id);
        assertEquals("ga", catalog.guess("Đùi gà góc tư").food.id);
        assertEquals("cachua", catalog.guess("ca chua").food.id);
        assertEquals("nam", catalog.guess("nấm đùi gà").food.id);
        assertNull(catalog.guess("bánh trung thu"));
        assertNull(catalog.guess(""));
    }

    @Test
    public void everyRecipeIsUsable() {
        for (Recipe r : catalog.recipes()) {
            assertFalse(r.id, r.steps.isEmpty());
            assertTrue(r.id, r.meals.matches("[STC]+"));
            assertTrue(r.id, Arrays.asList(Recipe.KINDS).contains(r.kind));
            assertTrue(r.id, Arrays.asList(Recipe.CUISINES).contains(r.cuisine));
            for (Recipe.Part p : r.parts) assertTrue(r.id, p.qty > 0);
        }
    }

    // Hạn dùng

    @Test
    public void statusFollowsEstimatedExpiry() {
        assertEquals(Shelf.Status.SOON, shelf.status(lot("ga", 500.0, TODAY - 1), TODAY));
        assertEquals(Shelf.Status.SOON, shelf.status(lot("ga", 500.0, TODAY - 2), TODAY));
        assertEquals(Shelf.Status.CHECK, shelf.status(lot("ga", 500.0, TODAY - 3), TODAY));
        assertEquals(Shelf.Status.FRESH, shelf.status(lot("trung", 10.0, TODAY), TODAY));
        assertEquals("Hôm nay", shelf.timeLeft(lot("ga", 500.0, TODAY - 2), TODAY));
    }

    @Test
    public void unknownPurchaseDateNeedsCheckingOnlyForFreshFood() {
        assertEquals(Shelf.Status.CHECK, shelf.status(lot("cachua", null, null), TODAY));
        assertEquals(Shelf.Status.FRESH, shelf.status(lot("gao", null, null), TODAY));
    }

    @Test
    public void labelDateIsNeverOverwritten() {
        FoodLot l = lot("sua", 900.0, TODAY);
        l.expires = TODAY + 30;
        l.expirySource = FoodLot.LABEL;
        l.place = Food.DRY;
        shelf.estimate(l);
        assertEquals(TODAY + 30, (long) l.expires);
        assertEquals("trên nhãn", Shelf.sourceName(l));
    }

    @Test
    public void groupShowsItsMostWorryingLot() {
        List<Shelf.Group> groups = shelf.groups(Arrays.asList(lot("trung", 6.0, TODAY),
                lot("trung", 4.0, TODAY - 40), lot("ga", 300.0, TODAY - 1)), TODAY);
        assertEquals(2, groups.size());
        assertEquals("ga", groups.get(0).key);
        assertEquals(Shelf.Status.CHECK, groups.get(1).status);
        assertEquals(4.0, groups.get(1).lots.get(0).qty, 0);
        assertEquals("10 quả", Shelf.totalAmount(groups.get(1).lots));
    }

    // Gợi ý món

    @Test
    public void foodToUseSoonComesFirst() {
        List<FoodLot> lots = Arrays.asList(lot("raumuong", 2.0, TODAY - 3), lot("toi", 5.0, TODAY),
                lot("trung", 10.0, TODAY), lot("cachua", 5.0, TODAY));
        List<RecipeEngine.Suggestion> found = engine.suggest(new RecipeEngine.Request(), new Taste(),
                Collections.emptyMap(), lots, TODAY);
        assertTrue(found.get(0).soonCount > 0);
        assertTrue(found.get(0).reason, found.get(0).reason.contains("rau muống"));
        for (RecipeEngine.Suggestion s : found) {
            assertTrue(s.recipe.minutes <= 30);
            assertTrue(s.recipe.meals.contains(Recipe.DINNER));
        }
    }

    @Test
    public void partlyStockedFoodIsNotCalledMissing() {
        // Trứng gần hết hạn nhưng chỉ còn 1 quả, cà chua thì không có.
        FoodLot egg = lot("trung", 1.0, TODAY);
        egg.expires = TODAY + 1;
        String reason = null;
        for (RecipeEngine.Suggestion s : engine.suggest(new RecipeEngine.Request(), new Taste(),
                Collections.emptyMap(), Collections.singletonList(egg), TODAY)) {
            if (s.recipe.id.equals("trung-cachua")) reason = s.reason;
        }
        assertNotNull(reason);
        assertTrue(reason, reason.startsWith("Nấu món này để dùng kịp trứng, chỉ còn 1 ngày thôi. Bạn cần thêm trứng"));
        String missing = reason.substring(reason.indexOf("Bạn mua thêm"));
        assertTrue(reason, missing.contains("cà chua") && !missing.contains("trứng"));
    }

    @Test
    public void tasteRulesAreHardLimits() {
        Taste t = new Taste();
        t.allergies.add("shellfish");
        t.allergies.add("egg");
        t.spicyOk = false;
        for (Recipe r : catalog.recipes()) {
            if (!engine.fits(r, t)) continue;
            assertFalse(r.id, r.spicy);
            for (Recipe.Part p : r.parts) {
                assertFalse(r.id, catalog.food(p.foodId).tags.contains("shellfish"));
                assertFalse(r.id, catalog.food(p.foodId).tags.contains("egg"));
            }
        }
        t = new Taste();
        t.diet = Taste.VEGAN;
        for (Recipe r : catalog.recipes()) {
            if (!engine.fits(r, t)) continue;
            assertFalse(r.id, r.fishSauce);
            for (Recipe.Part p : r.parts) {
                for (String bad : new String[]{"meat", "fish", "shellfish", "egg", "milk"}) {
                    assertFalse(r.id, catalog.food(p.foodId).tags.contains(bad));
                }
            }
        }
    }

    @Test
    public void toolRecipesNeedTheTool() {
        Recipe r = catalog.recipe("ga-khongdau");
        assertFalse(engine.fits(r, new Taste()));
        Taste t = new Taste();
        t.tools.add(r.tool);
        assertTrue(engine.fits(r, t));
    }

    @Test
    public void dislikedDishesGoLast() {
        RecipeEngine.Request q = new RecipeEngine.Request();
        String first = engine.suggest(q, new Taste(), Collections.emptyMap(), new ArrayList<>(), TODAY).get(0).recipe.id;
        List<RecipeEngine.Suggestion> found = engine.suggest(q, new Taste(),
                Collections.singletonMap(first, -1), new ArrayList<>(), TODAY);
        assertEquals(first, found.get(found.size() - 1).recipe.id);
    }

    @Test
    public void needsTellEnoughPartlyUnsureAndCheck() {
        Recipe r = catalog.recipe("trung-cachua");
        FoodLot old = lot("cachua", 4.0, TODAY - 30);
        List<RecipeEngine.Need> needs = engine.needs(r, 2, Arrays.asList(lot("trung", 1.0, TODAY), old), TODAY);
        for (RecipeEngine.Need n : needs) {
            if (n.food.id.equals("trung")) {
                assertEquals(RecipeEngine.Have.PARTLY, n.have);
                assertEquals(n.qty - 1, n.lacking, 0.001);
            }
            if (n.food.id.equals("cachua")) assertEquals(RecipeEngine.Have.CHECK, n.have);
        }
        FoodLot low = lot("trung", null, TODAY);
        low.level = FoodLot.LOW;
        for (RecipeEngine.Need n : engine.needs(r, 2, Collections.singletonList(low), TODAY)) {
            if (n.food.id.equals("trung")) assertEquals(RecipeEngine.Have.UNSURE, n.have);
        }
    }

    // Trừ kho

    @Test
    public void oldestLotIsUsedFirst() {
        FoodLot old = lot("trung", 4.0, TODAY - 10), fresh = lot("trung", 6.0, TODAY);
        Stock.Result r = Stock.use(Arrays.asList(fresh, old),
                Collections.singletonList(new Stock.Used(catalog.food("trung"), 5, "quả")));
        assertEquals(Collections.singletonList(old), r.finished);
        assertEquals(5.0, fresh.qty, 0);
        assertEquals("Trứng: dùng 5 quả, còn lại: 5 quả", r.messages.get(0));
        assertTrue(r.ask.isEmpty());
    }

    @Test
    public void differentUnitIsAskedNotGuessed() {
        FoodLot l = lot("ga", 1.0, TODAY);
        l.unit = "hộp";
        Stock.Result r = Stock.use(Collections.singletonList(l),
                Collections.singletonList(new Stock.Used(catalog.food("ga"), 300, "g")));
        assertEquals(1.0, l.qty, 0);
        assertEquals("ga", r.ask.get(0).id);
        assertTrue(r.changed.isEmpty() && r.finished.isEmpty());
    }

    @Test
    public void usingMoreThanStockedStopsAtZero() {
        FoodLot l = lot("ga", 200.0, TODAY);
        Stock.Result r = Stock.use(Collections.singletonList(l),
                Collections.singletonList(new Stock.Used(catalog.food("ga"), 500, "g")));
        assertEquals(0, l.qty, 0);
        assertEquals("Thịt gà: dùng 200 g, đã hết", r.messages.get(0));
    }

    // So giá

    private BuyItem buy(String food, Double qty, String unit) {
        BuyItem b = new BuyItem();
        b.foodId = food;
        b.name = food == null ? "Lạ" : catalog.food(food).name;
        b.qty = qty;
        b.unit = unit;
        return b;
    }

    @Test
    public void pricesRoundUpToWholePacks() {
        Store s = catalog.stores().get(0);
        Store.Price p = s.prices.get("ga");
        PriceBook.Quote q = new PriceBook(catalog).quote(s,
                Arrays.asList(buy("ga", p.qty + 1, "g"), buy(null, 1.0, "g"), buy("ga", 1.0, "hộp")), s.lat, s.lng);
        assertEquals(2, q.lines.get(0).packs);
        assertEquals(2 * p.price, q.sum);
        assertEquals(1, q.available);
        assertEquals(0, q.km, 0.001);
    }

    @Test
    public void storesSortByCompletenessThenPriceOrByDistance() {
        List<BuyItem> items = Arrays.asList(buy("ga", 500.0, "g"), buy("trung", 10.0, "quả"), buy("tom", 300.0, "g"));
        PriceBook book = new PriceBook(catalog);
        List<PriceBook.Quote> cheap = book.compare(items, catalog.centerLat(), catalog.centerLng(), false, Collections.emptySet());
        for (int i = 1; i < cheap.size(); i++) {
            PriceBook.Quote a = cheap.get(i - 1), b = cheap.get(i);
            assertTrue(a.available > b.available || a.available == b.available && a.sum <= b.sum);
        }
        List<PriceBook.Quote> near = book.compare(items, catalog.centerLat(), catalog.centerLng(), true, Collections.emptySet());
        for (int i = 1; i < near.size(); i++) assertTrue(near.get(i - 1).km <= near.get(i).km);
        assertTrue(book.compare(new ArrayList<>(), 0, 0, true, Collections.emptySet()).isEmpty());
    }

    // Hóa đơn

    @Test
    public void receiptKeepsOnlyFoodAndStatedAmounts() {
        List<FoodLot> found = new ReceiptParser(catalog).parse(Arrays.asList(
                "SIEU THI ABC", "Dia chi: 12 Duong Ga", "Thit heo xay 300g  45.000", "TRUNG GA x2 70.000",
                "Sua tuoi 1L 36.000", "Ca rot 12.000", "Bot giat 1kg 50.000", "Thit heo xay 200g 30.000", "TONG CONG 243.000"));
        assertEquals(4, found.size());
        assertEquals(500.0, found.get(0).qty, 0);
        assertEquals(2.0, found.get(1).qty, 0);
        assertEquals(1000.0, found.get(2).qty, 0);
        assertNull(found.get(3).qty);
    }

    @Test
    public void saucesAreNotTheirIngredient() {
        for (String s : new String[]{"Sốt táo", "sot ca chua", "Apple sauce", "Mứt dâu", "Strawberry jam"}) {
            assertNull(s, catalog.guess(s).food);
            assertEquals(s, 4, catalog.guess(s).category);
        }
        assertNotNull(catalog.guess("Táo").food);
        FoodLot mustard = new FoodLot();
        mustard.name = "Mù tạt";
        mustard.bought = 100L;
        new Shelf(catalog).estimate(mustard);
        assertEquals(160L, (long) mustard.expires);
    }

    @Test
    public void receiptCountsPiecesInAPack() {
        List<FoodLot> found = new ReceiptParser(catalog).parse(Arrays.asList(
                "Trứng gà 10 quả x1 35.000", "Ca rot 3 cu 12.000", "Dau hu x2 14.000"));
        assertEquals(10.0, found.get(0).qty, 0);
        assertEquals(3.0, found.get(1).qty, 0);
        assertEquals(2.0, found.get(2).qty, 0);
        assertEquals(20.0, new ReceiptParser(catalog).parse(Arrays.asList("Trung ga 10 qua x2")).get(0).qty, 0);
    }

    /** Chữ chép từ hai hóa đơn siêu thị thật, bỏ thông tin cửa hàng. */
    @Test
    public void receiptsFromRealSupermarkets() {
        List<FoodLot> bigC = new ReceiptParser(catalog).parse(Arrays.asList("222-Tran Duy Hung, Cau Giay, Ha Noi", "VAT - SAN PHAM - GIA TRI",
                "1 TAO MY RED DELICIO 62.005d", "1,554 x 39.900d/Kg",
                "1 LE N.PHI FORELLE 66.729d", "1,114 x 59.900d/Kg", "1 BO SAP 56.720d", "1,724 x 32.900d/Kg", "1 BO BOOTH 20.363d", "0,486 x 41.900d/Kg", "1 DUA/ THOM LOAI 1 9.900d", "2 DAU COOKING RANEE 32.000d",
                "1 CU DEN 14.393d", "0,778 x 18.500d/Kg", "1 CA TRUNG NAUY SIZE 69.900d", "1 THAN BO 214.656d", "0,688 x 312.000d/Kg", "1 A TAO MY -9.900d"));
        assertEquals("Quả bơ không phải thịt bò, cá trứng không phải trứng", 
                Arrays.asList("Táo", "Lê", "Quả bơ", "Dứa", "Củ dền", "Cá trứng", "Thịt bò"), names(bigC));
        assertNull("Táo tính theo quả nên không đổi từ ký", bigC.get(0).qty);
        assertEquals(1114.0, bigC.get(1).qty, 0);
        assertEquals("Hai dòng bơ cộng lại", 2210.0, bigC.get(2).qty, 0);
        assertEquals(778.0, bigC.get(4).qty, 0);
        assertEquals(688.0, bigC.get(6).qty, 0);

        List<FoodLot> coop = new ReceiptParser(catalog).parse(Arrays.asList("Tang 2, Trung tam thuong mai Mipec",
                "Riverside, so 2, Pho Long Bien II, Phuong", "PHIEU TINH TIEN", "So HD: 84845", "8851932407922 NTT POND vitamin n.milk 4", "VAT10% 1 145.000 145.000",
                "8934673100441 S-STuoiVNMGreenFarmitdg", "VAT8% 1 20.000 20.000", "Thit heo xay kg", "VAT5% 0,272kg 69.900 19.012",
                "8938508492459 Nam ngan nhi kho LY TUONG", "VAT5% 1 20.600 20.600"));
        assertEquals("Địa chỉ, sữa rửa mặt và ngân nhĩ không thành món", Arrays.asList("Sữa tươi", "Thịt heo xay"), names(coop));
        assertEquals(272.0, coop.get(1).qty, 0);
        assertNull(coop.get(0).qty);
    }

    private static List<String> names(List<FoodLot> lots) {
        List<String> out = new ArrayList<>();
        for (FoodLot l : lots) out.add(l.name);
        return out;
    }

    @Test
    public void regionalNamesAreTheSameFood() {
        assertTrue(catalog.isStandardName("dauhu", "Đậu phụ"));
        assertEquals(catalog.food("dauhu").name, catalog.label("dauhu", "Đậu phụ"));
        assertEquals("Ức gà giữ tên riêng", "Ức gà", catalog.label("ga", "Ức gà"));
    }

    @Test
    public void usualStoresHideTheOthers() {
        BuyItem b = new BuyItem();
        b.foodId = "trung";
        b.name = "Trứng";
        b.unit = "quả";
        List<PriceBook.Quote> found = new PriceBook(catalog).compare(Arrays.asList(b), catalog.centerLat(), catalog.centerLng(),
                false, Collections.singleton("coopmart"));
        assertEquals(1, found.size());
        assertEquals("Co.opmart", found.get(0).store.name);
        for (Store s : catalog.stores()) assertFalse(s.name, s.name.toLowerCase().contains("chợ"));
    }

    @Test
    public void everyCuisineHasDishesAndSoyAllergyHidesSoySauce() {
        for (String cuisine : Recipe.CUISINES) {
            long n = catalog.recipes().stream().filter(r -> r.cuisine.equals(cuisine)).count();
            assertTrue(cuisine + " " + n, n >= 4);
        }
        Taste soy = new Taste();
        soy.allergies.add("soy");
        for (Recipe r : catalog.recipes()) {
            boolean mentions = String.join(" ", r.stepsVi).contains("nước tương");
            assertEquals(r.id, mentions, r.soySauce);
            if (mentions) assertFalse(r.id, new RecipeEngine(catalog, new Shelf(catalog)).fits(r, soy));
        }
    }
}
