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
import vn.edu.uel.fridgemate.logic.PriceBook;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Text;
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
        view.priceNote.setText("Tất cả là giá mẫu, tính theo phần bán nguyên nên có thể dư so với lượng cần.");
        Ui.show(view.checkout, store.delivers);
        Ui.show(view.feeRow, store.delivers);
        Ui.show(view.order, store.delivers);
        Ui.show(view.pickup, !store.delivers);
        view.address.setText(prefs().getString(ADDRESS, ""));
        Ui.onText(view.address, s -> Ui.error(view.addressBox, null));
        String[] slots = slots(LocalTime.now());
        slot = slots[0];
        Ui.menu(view.slot, slots, 0, i -> slot = slots[i]);
        view.directions.setOnClickListener(v -> directions());
        view.order.setOnClickListener(v -> order());
    }

    /** Chỉ đưa ra khung giờ còn kịp trong hôm nay. */
    static String[] slots(LocalTime now) {
        List<String> out = new ArrayList<>();
        int[] starts = {8, 11, 16, 18};
        for (int h : starts) if (now.getHour() < h - 1) out.add("Hôm nay, " + h + " đến " + (h + 2) + " giờ");
        for (int h : starts) out.add("Ngày mai, " + h + " đến " + (h + 2) + " giờ");
        return out.toArray(new String[0]);
    }

    private SharedPreferences prefs() {
        return getSharedPreferences("checkout", MODE_PRIVATE);
    }

    @Override
    protected void render() {
        if (store == null || ordered) return;
        List<BuyItem> items = new ArrayList<>();
        for (BuyItem b : kitchen.buys()) if (!b.done) items.add(b);
        quote = new PriceBook(kitchen.catalog).quote(store, items,
                getIntent().getDoubleExtra(EXTRA_LAT, store.lat), getIntent().getDoubleExtra(EXTRA_LNG, store.lng));
        view.meta.setText("Cách " + Text.number(Math.round(quote.km * 10) / 10.0) + " km, có "
                + quote.available + "/" + items.size() + " món trong danh sách");
        List<RowItem> rows = new ArrayList<>();
        for (PriceBook.Line l : quote.lines) {
            RowItem row = RowItem.of(l.item.name).icon(kitchen.catalog.iconFor(l.item.name, 4), l.packs == 0);
            if (l.packs == 0) row.subtitle("Nơi này chưa có giá mẫu cho món hoặc đơn vị này").tag("Không có", R.color.muted, R.color.line);
            else row.subtitle(l.packs + " phần, mỗi phần " + Text.amount(l.packQty, l.item.unit)).tag(Text.money(l.price), Shelf.Status.FRESH);
            rows.add(row);
        }
        lines.submit(rows);
        long fee = store.delivers ? store.fee : 0;
        view.sum.setText(Text.money(quote.sum));
        view.fee.setText(Text.money(fee));
        view.total.setText(Text.money(quote.sum + fee));
        view.order.setEnabled(quote.available > 0);
    }

    private void directions() {
        Uri place = Uri.parse("geo:" + store.lat + "," + store.lng + "?q=" + store.lat + "," + store.lng
                + "(" + Uri.encode(store.name) + ")");
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, place));
        } catch (ActivityNotFoundException e) {
            message("Máy chưa có ứng dụng bản đồ");
        }
    }

    private void order() {
        String address = String.valueOf(view.address.getText()).trim();
        Ui.error(view.addressBox, address.isEmpty() ? "Nhập địa chỉ nhận" : null);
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
            line.unit = kitchen.catalog.food(l.item.foodId).unit;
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
