package vn.edu.uel.fridgemate.ui;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.Nullable;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.databinding.ActivityStoreBinding;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.PriceBook;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.model.BuyItem;
import vn.edu.uel.fridgemate.model.Order;
import vn.edu.uel.fridgemate.model.Store;

/** Tiền từng món ở một nơi bán và biểu mẫu đặt mua thử. */
public class StoreActivity extends BaseActivity {
    private static final String EXTRA_ID = "id", EXTRA_LAT = "lat", EXTRA_LNG = "lng", ADDRESS = "address";

    private ActivityStoreBinding view;
    private final RowAdapter lines = new RowAdapter();
    private Store store;
    private PriceBook.Quote quote;
    private String slot;
    private boolean ordered;

    static void open(Context c, String storeId, double lat, double lng) {
        c.startActivity(new Intent(c, StoreActivity.class).putExtra(EXTRA_ID, storeId)
                .putExtra(EXTRA_LAT, lat).putExtra(EXTRA_LNG, lng));
    }

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        view = ActivityStoreBinding.inflate(getLayoutInflater());
        setContentView(view.getRoot());
        for (Store s : kitchen.catalog.stores()) if (s.id.equals(getIntent().getStringExtra(EXTRA_ID))) store = s;
        if (store == null) {
            finish();
            return;
        }
        view.lines.setAdapter(lines);
        view.name.setText(store.name);
        view.priceNote.setText(Words.get(R.string.store_price_note));
        Ui.show(view.checkout, store.delivers);
        Ui.show(view.feeRow, store.delivers);
        Ui.show(view.order, store.delivers);
        Ui.show(view.pickup, !store.delivers);
        view.address.setText(prefs().getString(ADDRESS, ""));
        Ui.onText(view.address, s -> Ui.error(view.addressBox, null));
        List<String> slots = slots(Dates.today(), LocalTime.now());
        String[] names = new String[slots.size()];
        for (int i = 0; i < names.length; i++) names[i] = slotName(slots.get(i));
        slot = slots.get(0);
        Ui.menu(view.slot, names, 0, i -> slot = slots.get(i));
        view.directions.setOnClickListener(v -> directions());
        view.order.setOnClickListener(v -> order());
    }

    /** Các khung giờ còn kịp, ghi dạng "ngày|giờ bắt đầu" để hiển thị được ở mọi ngôn ngữ. */
    static List<String> slots(long today, LocalTime now) {
        List<String> out = new ArrayList<>();
        int[] starts = {8, 11, 16, 18};
        for (int h : starts) if (now.getHour() < h - 1) out.add(today + "|" + h);
        for (int h : starts) out.add((today + 1) + "|" + h);
        return out;
    }

    static String slotName(String slot) {
        String[] p = slot.split("\\|");
        if (p.length != 2) return slot;
        int hour = Integer.parseInt(p[1]);
        return Words.get(R.string.slot, Dates.day(Long.parseLong(p[0])), hour, hour + 2);
    }

    private SharedPreferences prefs() {
        return prefs(this);
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("checkout", MODE_PRIVATE);
    }

    /** Đăng xuất thì người dùng sau trên máy này không được thấy địa chỉ cũ. */
    static void forgetAddress(Context c) {
        prefs(c).edit().clear().apply();
    }

    @Override
    protected void render() {
        if (store == null || ordered) return;
        List<BuyItem> items = new ArrayList<>();
        for (BuyItem b : kitchen.buys()) if (!b.done) items.add(b);
        quote = new PriceBook(kitchen.catalog).quote(store, items,
                getIntent().getDoubleExtra(EXTRA_LAT, store.lat), getIntent().getDoubleExtra(EXTRA_LNG, store.lng));
        view.meta.setText(Words.get(R.string.store_summary, Text.number(Math.round(quote.km * 10) / 10.0),
                quote.available, items.size()));
        List<RowItem> rows = new ArrayList<>();
        for (PriceBook.Line l : quote.lines) {
            RowItem row = RowItem.of(kitchen.catalog.label(l.item.foodId, l.item.name)).icon(kitchen.catalog.iconFor(l.item.name, 4), l.packs == 0);
            if (l.packs == 0) row.subtitle(Words.get(R.string.no_price_here)).tag(Words.get(R.string.unavailable), R.color.muted, R.color.line);
            else row.subtitle(Words.get(R.string.packs, l.packs, Text.amount(l.packQty, unitOf(l.item)))).tag(Text.money(l.price), Shelf.Status.FRESH);
            rows.add(row);
        }
        lines.submit(rows);
        long fee = store.delivers ? store.fee : 0;
        view.sum.setText(Text.money(quote.sum));
        view.fee.setText(Text.money(fee));
        view.total.setText(Text.money(quote.sum + fee));
        view.order.setEnabled(quote.available > 0);
    }

    private String unitOf(BuyItem item) {
        return kitchen.catalog.food(item.foodId).unit;
    }

    /** Vị trí trong app là số mẫu nên nhờ bản đồ tìm cửa hàng thật cùng tên ở gần người dùng. */
    private void directions() {
        Uri place = Uri.parse("geo:" + getIntent().getDoubleExtra(EXTRA_LAT, store.lat) + ","
                + getIntent().getDoubleExtra(EXTRA_LNG, store.lng) + "?q=" + Uri.encode(store.name));
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, place));
        } catch (ActivityNotFoundException e) {
            message(Words.get(R.string.no_maps));
        }
    }

    private void order() {
        String address = String.valueOf(view.address.getText()).trim();
        Ui.error(view.addressBox, address.isEmpty() ? Words.get(R.string.error_address) : null);
        if (address.isEmpty() || quote == null || quote.available == 0) return;
        ordered = true;
        prefs().edit().putString(ADDRESS, address).apply();
        Order o = new Order();
        o.storeName = store.name;
        o.address = address;
        o.slot = slot;
        o.fee = store.fee;
        List<BuyItem> bought = new ArrayList<>();
        for (PriceBook.Line l : quote.lines) {
            if (l.packs == 0) continue;
            Order.Line line = new Order.Line();
            line.foodId = l.item.foodId;
            line.name = l.item.name;
            line.packs = l.packs;
            line.qty = l.packs * l.packQty;
            line.unit = unitOf(l.item);
            line.price = l.price;
            o.lines.add(line);
            bought.add(l.item);
        }
        kitchen.saveOrder(o);
        kitchen.removeBuys(bought);
        startActivity(new Intent(this, OrdersActivity.class));
        finish();
    }
}
