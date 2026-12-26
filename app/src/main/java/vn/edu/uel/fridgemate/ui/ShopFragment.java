package vn.edu.uel.fridgemate.ui;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Paint;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.core.os.CancellationSignal;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import vn.edu.uel.fridgemate.data.Draft;
import vn.edu.uel.fridgemate.databinding.DialogAmountBinding;
import vn.edu.uel.fridgemate.databinding.FragmentShopBinding;
import vn.edu.uel.fridgemate.databinding.RowBuyBinding;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.PriceBook;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.model.BuyItem;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.FoodLot;

/** Tab Đi chợ: danh sách mua và so giá ở các nơi bán. */
public class ShopFragment extends BaseFragment {
    /** Xa hơn mức này thì các cửa hàng mẫu không còn ý nghĩa, dùng điểm mặc định. */
    private static final double MAX_KM = 30;

    private FragmentShopBinding view;
    private final BuyAdapter list = new BuyAdapter();
    private final RowAdapter stores = new RowAdapter();
    private boolean storesOpen, nearest;
    private Location location;
    private String locationNote = "";
    private CancellationSignal locating;

    private final ActivityResultLauncher<String> askLocation = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) locate();
                else useDefaultPlace("Bạn chưa cho phép vị trí");
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        view = FragmentShopBinding.inflate(inflater, parent, false);
        view.list.setAdapter(list);
        view.storeList.setAdapter(stores);
        view.newItem.setAdapter(new NameAdapter(requireContext(), kitchen.catalog));
        view.addItem.setOnClickListener(v -> addTyped());
        view.newItem.setOnEditorActionListener((v, action, event) -> {
            addTyped();
            return true;
        });
        view.orders.setOnClickListener(v -> startActivity(new Intent(requireContext(), OrdersActivity.class)));
        view.bought.setOnClickListener(v -> storeBought());
        view.findStores.setOnClickListener(v -> openStores());
        Ui.chip(view.sort, "Rẻ nhất", !nearest, on -> sortBy(!on));
        Ui.chip(view.sort, "Gần nhất", nearest, this::sortBy);
        view.priceNote.setText("Cửa hàng, vị trí và giá đều là giá mẫu, đặt ngày "
                + Dates.full(LocalDate.parse(kitchen.catalog.pricesUpdated()).toEpochDay())
                + ", không phải giá thật của nơi bán nào.");
        return view.getRoot();
    }

    @Override
    public void onDestroyView() {
        if (locating != null) locating.cancel();
        view = null;
        super.onDestroyView();
    }

    private void sortBy(boolean nearest) {
        if (this.nearest == nearest) return;
        this.nearest = nearest;
        renderStores();
    }

    private void addTyped() {
        String name = String.valueOf(view.newItem.getText()).trim();
        if (name.isEmpty()) {
            host().message("Gõ tên món cần mua trước");
            return;
        }
        Shelf.Group have = inStock(name);
        if (have == null) {
            add(name);
            return;
        }
        new MaterialAlertDialogBuilder(requireContext()).setTitle("Trong tủ vẫn còn " + Text.lower(have.name))
                .setMessage("Đang có " + Shelf.totalAmount(have.lots) + ". Bạn vẫn muốn mua thêm?")
                .setPositiveButton("Vẫn thêm", (d, i) -> add(name))
                .setNegativeButton("Thôi", (d, i) -> view.newItem.setText("", false)).show();
    }

    /** Món còn trong tủ, bỏ qua phần sắp hết hoặc cần kiểm tra. */
    private Shelf.Group inStock(String name) {
        FoodLot typed = kitchen.newLot(name, null);
        for (Shelf.Group g : kitchen.groups()) {
            boolean same = typed.foodId != null ? typed.foodId.equals(g.foodId) : g.key.equals(kitchen.shelf.key(typed));
            if (same && !g.isLow() && g.status != Shelf.Status.CHECK) return g;
        }
        return null;
    }

    private void add(String name) {
        boolean added = kitchen.addBuy(name, null, null);
        view.newItem.setText("", false);
        if (!added) host().message(Text.capital(name) + " đã có trong danh sách");
    }

    /** Món đã tick sang bước xem lại rồi mới vào kho. */
    private void storeBought() {
        Draft draft = new Draft(Draft.Source.SHOPPING);
        for (BuyItem b : kitchen.buys()) if (b.done) draft.lots.add(lot(b.name, b.qty, b.unit));
        kitchen.draft = draft;
        startActivity(new Intent(requireContext(), ReviewActivity.class));
    }

    private FoodLot lot(String name, Double qty, String unit) {
        FoodLot l = kitchen.newLot(name, Dates.today());
        l.qty = qty;
        l.unit = unit;
        return l;
    }

    @Override
    protected void render() {
        List<BuyItem> buys = kitchen.buys();
        int done = 0;
        for (BuyItem b : buys) if (b.done) done++;
        list.submit(buys);
        Ui.show(view.empty, buys.isEmpty());
        Ui.show(view.bought, done > 0);
        view.bought.setText("Cất " + done + " món đã mua vào tủ");
        Ui.show(view.storesBox, done < buys.size());
        renderStores();
    }

    private void renderStores() {
        if (view == null) return;
        Ui.show(view.askStores, !storesOpen);
        Ui.show(view.stores, storesOpen);
        if (!storesOpen) return;
        view.locationNote.setText(locationNote);
        List<BuyItem> items = toBuy();
        List<RowItem> rows = new ArrayList<>();
        for (PriceBook.Quote q : new PriceBook(kitchen.catalog).compare(items, lat(), lng(), nearest)) {
            rows.add(RowItem.of(q.store.name)
                    .subtitle(Text.number(Math.round(q.km * 10) / 10.0) + " km, có " + q.available + "/" + items.size() + " món"
                            + (q.store.delivers ? "\nGiao tận nơi, phí " + Text.money(q.store.fee) : "\nMua tại chỗ"))
                    .tag(Text.money(q.sum), Shelf.Status.FRESH)
                    .click(() -> StoreActivity.open(requireContext(), q.store.id, lat(), lng())));
        }
        if (rows.isEmpty()) rows.add(RowItem.of("Chưa có giá mẫu cho các món này"));
        stores.submit(rows);
    }

    private List<BuyItem> toBuy() {
        List<BuyItem> out = new ArrayList<>();
        for (BuyItem b : kitchen.buys()) if (!b.done) out.add(b);
        return out;
    }

    private double lat() {
        return location == null ? kitchen.catalog.centerLat() : location.getLatitude();
    }

    private double lng() {
        return location == null ? kitchen.catalog.centerLng() : location.getLongitude();
    }

    private void openStores() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) locate();
        else askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    @SuppressLint("MissingPermission") // Chỉ gọi sau khi đã được cấp quyền.
    private void locate() {
        LocationManager m = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);
        String provider = Build.VERSION.SDK_INT >= 31 && m.isProviderEnabled(LocationManager.FUSED_PROVIDER)
                ? LocationManager.FUSED_PROVIDER
                : m.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER : null;
        if (provider == null) {
            useDefaultPlace("Điện thoại đang tắt vị trí");
            return;
        }
        useDefaultPlace("Đang tìm vị trí của bạn");
        locating = new CancellationSignal();
        LocationManagerCompat.getCurrentLocation(m, provider, locating,
                ContextCompat.getMainExecutor(requireContext()), this::onLocation);
    }

    private void onLocation(@Nullable Location found) {
        if (view == null) return;
        if (found == null) {
            useDefaultPlace("Chưa lấy được vị trí");
            return;
        }
        double km = PriceBook.distanceKm(found.getLatitude(), found.getLongitude(),
                kitchen.catalog.centerLat(), kitchen.catalog.centerLng());
        if (km > MAX_KM) {
            useDefaultPlace("Bạn đang ở xa các cửa hàng mẫu");
            return;
        }
        location = found;
        locationNote = "Khoảng cách tính từ vị trí gần đúng của bạn.";
        renderStores();
    }

    private void useDefaultPlace(String why) {
        storesOpen = true;
        location = null;
        locationNote = why + ", khoảng cách tạm tính từ " + kitchen.catalog.centerName() + ".";
        renderStores();
    }

    private void editAmount(BuyItem b) {
        DialogAmountBinding v = DialogAmountBinding.inflate(getLayoutInflater());
        String[] unit = {b.unit};
        v.qty.setText(b.qty == null ? "" : Text.number(b.qty));
        Ui.menu(v.unit, Food.UNITS, Ui.indexOf(Food.UNITS, b.unit), i -> unit[0] = Food.UNITS[i]);
        new MaterialAlertDialogBuilder(requireContext()).setTitle("Mua bao nhiêu " + Text.lower(b.name) + "?")
                .setView(v.getRoot())
                .setPositiveButton("Lưu", (d, i) -> {
                    b.qty = Text.parse(String.valueOf(v.qty.getText()));
                    b.unit = unit[0];
                    kitchen.saveBuy(b);
                })
                .setNegativeButton("Hủy", null).show();
    }

    private class BuyAdapter extends RecyclerView.Adapter<BuyHolder> {
        private List<BuyItem> items = new ArrayList<>();

        @SuppressLint("NotifyDataSetChanged") // Danh sách ngắn.
        void submit(List<BuyItem> next) {
            items = new ArrayList<>(next);
            notifyDataSetChanged();
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        @NonNull
        @Override
        public BuyHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new BuyHolder(RowBuyBinding.inflate(getLayoutInflater(), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull BuyHolder holder, int position) {
            BuyItem b = items.get(position);
            RowBuyBinding v = holder.view;
            Food food = kitchen.catalog.food(b.foodId);
            v.icon.setImageResource(Ui.icon(requireContext(), kitchen.catalog.iconFor(b.name, food == null ? 4 : food.category)));
            v.title.setText(b.name);
            v.title.setPaintFlags(b.done ? v.title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                    : v.title.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            Ui.text(v.subtitle, null);
            v.qty.setText(b.qty == null ? "Số lượng" : Text.amount(b.qty, b.unit));
            v.check.setOnCheckedChangeListener(null);
            v.check.setChecked(b.done);
            v.check.setContentDescription("Đã mua " + b.name);
            v.check.setOnCheckedChangeListener((x, on) -> {
                b.done = on;
                kitchen.saveBuy(b);
            });
            v.qty.setOnClickListener(x -> editAmount(b));
            v.remove.setContentDescription("Bỏ " + b.name);
            v.remove.setOnClickListener(x -> {
                kitchen.removeBuys(Collections.singletonList(b));
                host().message("Đã bỏ " + b.name, "Hoàn tác", () -> kitchen.saveBuy(b));
            });
        }
    }

    private static class BuyHolder extends RecyclerView.ViewHolder {
        final RowBuyBinding view;

        BuyHolder(RowBuyBinding view) {
            super(view.getRoot());
            this.view = view;
        }
    }
}
