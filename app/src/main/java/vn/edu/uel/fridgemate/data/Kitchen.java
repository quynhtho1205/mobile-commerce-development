package vn.edu.uel.fridgemate.data;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.RecipeEngine;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Stock;
import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.model.BuyItem;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.FoodLot;
import vn.edu.uel.fridgemate.model.Order;
import vn.edu.uel.fridgemate.model.PendingCook;
import vn.edu.uel.fridgemate.model.Recipe;
import vn.edu.uel.fridgemate.model.Taste;
import vn.edu.uel.fridgemate.notify.Notifier;

/**
 * Toàn bộ dữ liệu bếp đang mở. Mọi màn hình đọc và sửa qua lớp này.
 * Chỉ gọi từ luồng giao diện, trừ {@link #awaitReady()}.
 */
public final class Kitchen {
    public interface Listener {
        void onKitchenChanged();
    }

    public interface ErrorListener {
        void onKitchenError(String message);
    }

    private static final String TASTE = "taste", RATINGS = "ratings", PENDING = "pending";

    @SuppressLint("StaticFieldLeak") // Chỉ giữ application context.
    private static Kitchen instance;

    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final LocalStore local;
    private final Set<Listener> listeners = new CopyOnWriteArraySet<>();
    private final CountDownLatch firstLoad = new CountDownLatch(1);

    private KitchenStore store;
    private ErrorListener errorListener;
    private boolean ready;
    private boolean notifying;
    /** Đang chờ xem tài khoản có trống không để chuyển dữ liệu trên máy lên. */
    private boolean importPending;
    /** Đang chép dữ liệu trên máy lên tài khoản. */
    private boolean importing;
    private final Set<String> loaded = new HashSet<>();
    private final Set<String> confirmedEmpty = new HashSet<>();
    private boolean settingsConfirmed;

    private final List<FoodLot> lots = new ArrayList<>();
    private final List<BuyItem> buys = new ArrayList<>();
    private final List<Order> orders = new ArrayList<>();
    private final Map<String, Integer> ratings = new LinkedHashMap<>();
    private Taste taste;
    private PendingCook pending;

    /** Danh sách món đang chờ người dùng xem lại, chưa nằm trong kho. */
    public Draft draft;
    /** Khóa các món vừa cất, để tab Tủ bếp chạy hiệu ứng rơi vào ngăn. */
    public final Set<String> justStored = new HashSet<>();
    /** Bộ lọc của tab Nấu gì, giữ lại khi đổi tab. */
    public final RecipeEngine.Request request = new RecipeEngine.Request();

    public final Catalog catalog;
    public final Shelf shelf;
    public final RecipeEngine recipes;

    public static synchronized Kitchen get(Context context) {
        if (instance == null) instance = new Kitchen(context.getApplicationContext());
        return instance;
    }

    private Kitchen(Context context) {
        this.context = context;
        catalog = Catalog.get(context);
        shelf = new Shelf(catalog);
        recipes = new RecipeEngine(catalog, shelf);
        local = new LocalStore(context);
        String uid = Account.uid(context);
        open(uid == null ? local : new CloudStore(uid));
    }

    // Tài khoản

    /** Chuyển sang dữ liệu của tài khoản. Tài khoản còn trống thì nhận dữ liệu đang có trên máy. */
    public void signedIn(String uid) {
        signedIn(new CloudStore(uid));
    }

    void signedIn(KitchenStore account) {
        importPending = true;
        open(account);
    }

    public void signedOut() {
        importPending = false;
        open(local);
    }

    private void open(KitchenStore next) {
        if (store != null) store.close();
        store = next;
        ready = false;
        loaded.clear();
        confirmedEmpty.clear();
        settingsConfirmed = false;
        importing = false;
        lots.clear();
        buys.clear();
        orders.clear();
        ratings.clear();
        taste = null;
        pending = null;
        draft = null;
        next.open(new KitchenStore.Sink() {
            @Override
            public void onTable(String table, List<Map<String, Object>> rows, boolean confirmed) {
                main.post(() -> {
                    if (store == next) receive(table, rows, confirmed);
                });
            }

            @Override
            public void onError(String message) {
                main.post(() -> {
                    if (store != next) return;
                    if (!ready) becomeReady();
                    if (errorListener != null) errorListener.onKitchenError(message);
                });
            }
        });
    }

    private void receive(String table, List<Map<String, Object>> rows, boolean confirmed) {
        switch (table) {
            case KitchenStore.LOTS:
                lots.clear();
                for (Map<String, Object> r : rows) lots.add(FoodLot.from(id(r), r));
                break;
            case KitchenStore.BUYS:
                buys.clear();
                for (Map<String, Object> r : rows) buys.add(BuyItem.from(id(r), r));
                buys.sort(Comparator.comparingLong(b -> b.added));
                break;
            case KitchenStore.ORDERS:
                orders.clear();
                for (Map<String, Object> r : rows) orders.add(Order.from(id(r), r));
                orders.sort(Comparator.comparingLong(o -> -o.placed));
                break;
            default:
                readSettings(rows);
                settingsConfirmed |= confirmed;
        }
        loaded.add(table);
        if (confirmed && rows.isEmpty()) confirmedEmpty.add(table);
        else confirmedEmpty.remove(table);
        if (importPending && confirmed && !rows.isEmpty()) importPending = false;
        if (importPending && confirmedEmpty.size() == KitchenStore.TABLES.length) {
            importPending = false;
            importLocal(store);
        }
        if (loaded.size() == KitchenStore.TABLES.length) {
            if (!ready) becomeReady();
            else changed();
        }
    }

    private void importLocal(KitchenStore target) {
        importing = true;
        local.open(new KitchenStore.Sink() {
            private int tables;

            @Override
            public void onTable(String table, List<Map<String, Object>> rows, boolean confirmed) {
                main.post(() -> {
                    if (store != target) return;
                    for (Map<String, Object> r : rows) {
                        Map<String, Object> values = new HashMap<>(r);
                        values.remove(KitchenStore.ID);
                        target.put(table, id(r), values);
                    }
                    if (++tables == KitchenStore.TABLES.length) {
                        local.close();
                        local.clear();
                        importing = false;
                        changed();
                    }
                });
            }

            @Override
            public void onError(String message) {
                main.post(() -> importing = false);
            }
        });
    }

    private static String id(Map<String, Object> row) {
        return String.valueOf(row.get(KitchenStore.ID));
    }

    private void readSettings(List<Map<String, Object>> rows) {
        taste = null;
        pending = null;
        ratings.clear();
        for (Map<String, Object> r : rows) {
            String value = String.valueOf(r.get("value"));
            try {
                switch (id(r)) {
                    case TASTE: taste = Taste.fromJson(value); break;
                    case PENDING: pending = PendingCook.fromJson(value); break;
                    case RATINGS:
                        JSONObject j = new JSONObject(value);
                        for (Iterator<String> it = j.keys(); it.hasNext(); ) {
                            String k = it.next();
                            ratings.put(k, j.getInt(k));
                        }
                        break;
                    default:
                }
            } catch (JSONException ignored) {
                // Thiết lập hỏng thì coi như chưa có, người dùng khai lại được.
            }
        }
        if (pending != null && catalog.recipe(pending.recipeId) == null) pending = null;
    }

    private void becomeReady() {
        ready = true;
        firstLoad.countDown();
        changed();
    }

    public boolean isReady() {
        return ready;
    }

    /** Dành cho luồng nền: chờ dữ liệu đọc xong lần đầu. */
    public boolean awaitReady() {
        try {
            return firstLoad.await(20, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public void addListener(Listener l) {
        listeners.add(l);
    }

    public void removeListener(Listener l) {
        listeners.remove(l);
    }

    public void setErrorListener(ErrorListener l) {
        errorListener = l;
    }

    /** Gộp nhiều thay đổi liên tiếp thành một lần vẽ lại. */
    private void changed() {
        if (notifying) return;
        notifying = true;
        main.post(() -> {
            notifying = false;
            for (Listener l : listeners) l.onKitchenChanged();
        });
    }

    // Kho

    public List<FoodLot> lots() {
        return Collections.unmodifiableList(lots);
    }

    public List<Shelf.Group> groups() {
        return shelf.groups(lots, Dates.today());
    }

    public Shelf.Group group(String key) {
        for (Shelf.Group g : groups()) if (g.key.equals(key)) return g;
        return null;
    }

    public void saveLot(FoodLot lot) {
        lots.removeIf(l -> l.id.equals(lot.id));
        lots.add(lot);
        store.put(KitchenStore.LOTS, lot.id, lot.toMap());
        changed();
    }

    public void saveLots(Collection<FoodLot> list) {
        for (FoodLot l : new ArrayList<>(list)) saveLot(l);
    }

    public void removeLots(Collection<FoodLot> list) {
        for (FoodLot l : new ArrayList<>(list)) {
            lots.removeIf(x -> x.id.equals(l.id));
            store.remove(KitchenStore.LOTS, l.id);
        }
        changed();
    }

    /** Tạo một lần mua mới từ tên món, tự điền những gì app biết. */
    public FoodLot newLot(String name, Long bought) {
        FoodLot lot = new FoodLot();
        lot.bought = bought;
        rename(lot, name);
        return lot;
    }

    /** Đổi tên món và cập nhật nhóm, nơi cất, đơn vị, hạn ước tính theo món mới. */
    public void rename(FoodLot lot, String name) {
        lot.name = name;
        Catalog.Guess g = catalog.guess(name);
        Food f = g == null ? null : g.food;
        lot.foodId = f == null ? null : f.id;
        if (g != null) lot.category = g.category;
        if (f != null) {
            lot.place = f.place;
            if (lot.qty == null) lot.unit = f.unit;
        }
        shelf.estimate(lot);
    }

    /** Trừ kho theo lượng đã dùng rồi xóa lời nhắc đang chờ. */
    public Stock.Result cook(List<Stock.Used> used) {
        Stock.Result r = Stock.use(lots, used);
        saveLots(r.changed);
        removeLots(r.finished);
        setPending(null);
        return r;
    }

    /** Đổi ngôn ngữ của cả app: chữ trên màn hình, tên món, công thức và tên kênh thông báo. */
    public void setLanguage(String language) {
        AppPrefs.setLanguage(context, language);
        Words.use(context);
        catalog.useLanguage();
        Notifier.createChannels(context);
        changed();
    }

    // Danh sách mua

    public List<BuyItem> buys() {
        return Collections.unmodifiableList(buys);
    }

    public BuyItem findBuy(String name) {
        for (BuyItem b : buys) {
            if (Text.plain(b.name).equals(Text.plain(name)) || catalog.label(b.foodId, b.name).equals(name)) return b;
        }
        return null;
    }

    /**
     * Thêm vào danh sách mua. Món đã có thì nâng lượng lên mức cần, không tạo dòng trùng.
     *
     * @return true nếu là dòng mới
     */
    public boolean addBuy(String name, Double qty, String unit) {
        Catalog.Guess g = catalog.guess(name);
        Food f = g == null ? null : g.food;
        if (qty == null && f != null) {
            qty = f.pack;
            unit = f.unit;
        }
        BuyItem old = findBuy(name);
        if (old != null) {
            if (qty != null && (unit == null || unit.equals(old.unit)) && (old.qty == null || old.qty < qty)) {
                old.qty = qty;
            }
            old.done = false;
            saveBuy(old);
            return false;
        }
        BuyItem b = new BuyItem();
        b.foodId = f == null ? null : f.id;
        b.name = Text.capital(name);
        b.qty = qty;
        b.unit = unit != null ? unit : f != null ? f.unit : "g";
        if (!buys.isEmpty()) b.added = Math.max(b.added, buys.get(buys.size() - 1).added + 1);
        saveBuy(b);
        return true;
    }

    public void saveBuy(BuyItem b) {
        int at = -1;
        for (int i = 0; i < buys.size(); i++) if (buys.get(i).id.equals(b.id)) at = i;
        if (at < 0) buys.add(b);
        else buys.set(at, b);
        store.put(KitchenStore.BUYS, b.id, b.toMap());
        changed();
    }

    public void removeBuys(Collection<BuyItem> list) {
        for (BuyItem b : new ArrayList<>(list)) {
            buys.removeIf(x -> x.id.equals(b.id));
            store.remove(KitchenStore.BUYS, b.id);
        }
        changed();
    }

    // Đơn đặt thử

    public List<Order> orders() {
        return Collections.unmodifiableList(orders);
    }

    public Order order(String id) {
        for (Order o : orders) if (o.id.equals(id)) return o;
        return null;
    }

    public void saveOrder(Order o) {
        orders.removeIf(x -> x.id.equals(o.id));
        orders.add(o);
        orders.sort(Comparator.comparingLong(x -> -x.placed));
        store.put(KitchenStore.ORDERS, o.id, o.toMap());
        changed();
    }

    // Khẩu vị và món đang nấu

    /**
     * Người dùng chưa từng khai khẩu vị. Khi mất mạng mà chưa chắc tài khoản có gì thì trả về false,
     * để không hỏi lại rồi ghi đè khẩu vị đã lưu.
     */
    public boolean needsTaste() {
        return ready && !importPending && !importing && settingsConfirmed && taste == null;
    }

    public Taste taste() {
        return taste == null ? new Taste() : taste;
    }

    public void setTaste(Taste t) {
        taste = t;
        saveSetting(TASTE, t.toJson());
    }

    public Map<String, Integer> ratings() {
        return Collections.unmodifiableMap(ratings);
    }

    public void rate(String recipeId, int rating) {
        ratings.put(recipeId, rating);
        saveSetting(RATINGS, new JSONObject(ratings).toString());
    }

    public PendingCook pending() {
        return pending;
    }

    public void setPending(PendingCook p) {
        pending = p;
        saveSetting(PENDING, p == null ? null : p.toJson());
    }

    public List<RecipeEngine.Suggestion> suggest() {
        return recipes.suggest(request, taste(), ratings, lots, Dates.today());
    }

    public List<RecipeEngine.Need> needs(Recipe r, int people) {
        return recipes.needs(r, people, lots, Dates.today());
    }

    private void saveSetting(String key, String value) {
        if (value == null) store.remove(KitchenStore.SETTINGS, key);
        else store.put(KitchenStore.SETTINGS, key, Collections.singletonMap("value", value));
        changed();
    }

    // Dữ liệu mẫu

    /** Thay toàn bộ kho và danh sách mua bằng dữ liệu mẫu để trình diễn. */
    public void loadSample() {
        removeLots(lots);
        removeBuys(buys);
        for (Order o : orders) store.remove(KitchenStore.ORDERS, o.id);
        orders.clear();
        setPending(null);
        long t = Dates.today();
        sample("Thịt gà", 500.0, t - 1);
        sample("Rau muống", 1.0, t - 3);
        sample("Đậu hũ", 2.0, t - 3);
        sample("Cà chua", null, null);
        sample("Cà rốt", 3.0, t - 4);
        sample("Trứng", 4.0, t - 20);
        sample("Trứng", 6.0, t - 2);
        FoodLot kimchi = newLot("Kimchi", t - 6);
        kimchi.qty = 400.0;
        kimchi.expires = t + 20;
        kimchi.expirySource = FoodLot.LABEL;
        saveLot(kimchi);
        sample("Sữa tươi", 900.0, t - 2);
        FoodLot pork = newLot("Thịt heo", t - 12);
        pork.qty = 300.0;
        pork.place = Food.FREEZER;
        shelf.estimate(pork);
        saveLot(pork);
        sample("Gạo", 3000.0, t - 15);
        addBuy("Hành tây", 2.0, "củ");
    }

    private void sample(String name, Double qty, Long bought) {
        FoodLot l = newLot(name, bought);
        l.qty = qty;
        saveLot(l);
    }
}
