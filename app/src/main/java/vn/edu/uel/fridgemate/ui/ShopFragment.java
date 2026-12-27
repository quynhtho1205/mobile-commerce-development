package vn.edu.uel.fridgemate.ui;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Paint;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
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

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Draft;
import vn.edu.uel.fridgemate.databinding.DialogAmountBinding;
import vn.edu.uel.fridgemate.databinding.FragmentShopBinding;
import vn.edu.uel.fridgemate.databinding.RowBuyBinding;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.PriceBook;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.model.BuyItem;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.FoodLot;
import vn.edu.uel.fridgemate.model.Store;
import vn.edu.uel.fridgemate.model.Taste;

/** Tab Đi chợ: danh sách mua và so giá ở các nơi bán. */
public class ShopFragment extends BaseFragment {
    /** Xa hơn mức này thì các cửa hàng mẫu không còn ý nghĩa, dùng điểm mặc định. */
    private static final double MAX_KM = 30;

    private FragmentShopBinding view;
    private final BuyAdapter list = new BuyAdapter();
    private final RowAdapter stores = new RowAdapter();
    private boolean storesOpen, nearest, denied, retrying, couldExplain, inSettings;
    private Location location;
    private String locationNote = "";
    private CancellationSignal locating;

    private final ActivityResultLauncher<String> askLocation = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                boolean again = retrying;
                retrying = false;
                if (granted) {
                    locate();
                    return;
                }
                useDefaultPlace(Words.get(R.string.location_denied));
                denied = true;
                renderStores();
                // Trước và sau khi hỏi đều không được giải thích nghĩa là Android đã thôi hiện hộp hỏi.
                if (again && !couldExplain && !canExplain()) openAppSettings();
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
        view.allowLocation.setOnClickListener(v -> {
            retrying = true;
            openStores();
        });
        // Lưu cùng khẩu vị để lần sau mở lại, hoặc đổi máy, vẫn chỉ thấy nơi mình hay mua.
        Taste taste = kitchen.taste().copy();
        for (Store s : kitchen.catalog.stores()) {
            Ui.toggle(view.usual, s.name, s.id, taste.stores, () -> {
                Taste now = kitchen.taste().copy();
                now.stores.clear();
                now.stores.addAll(taste.stores);
                kitchen.setTaste(now);
            });
        }
        Ui.chip(view.sort, Words.get(R.string.cheapest), !nearest, on -> sortBy(!on));
        Ui.chip(view.sort, Words.get(R.string.nearest), nearest, this::sortBy);
        view.priceNote.setText(Words.get(R.string.price_note, 
                Dates.full(LocalDate.parse(kitchen.catalog.pricesUpdated()).toEpochDay())));
        return view.getRoot();
    }

    @Override
    public void onStart() {
        super.onStart();
        // Vừa ở trang cài đặt về mà đã cho phép thì tìm vị trí luôn.
        if (inSettings && allowed()) locate();
        inSettings = false;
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
            host().message(Words.get(R.string.type_item_first));
            return;
        }
        Shelf.Group have = inStock(name);
        if (have == null) {
            add(name);
            return;
        }
        new MaterialAlertDialogBuilder(requireContext()).setTitle(Words.get(R.string.still_have, Text.lower(have.name)))
                .setMessage(Words.get(R.string.still_have_text, Shelf.totalAmount(have.lots)))
                .setPositiveButton(Words.get(R.string.add_anyway), (d, i) -> add(name))
                .setNegativeButton(Words.get(R.string.never_mind), (d, i) -> view.newItem.setText("", false)).show();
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
        if (!added) host().message(Words.get(R.string.already_listed, Text.capital(name)));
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
        view.bought.setText(Words.count(R.plurals.store_bought, done));
        Ui.show(view.storesBox, done < buys.size());
        renderStores();
    }

    private void renderStores() {
        if (view == null) return;
        Ui.show(view.askStores, !storesOpen);
        Ui.show(view.stores, storesOpen);
        if (!storesOpen) return;
        view.locationNote.setText(locationNote);
        Ui.show(view.allowLocation, denied);
        List<BuyItem> items = toBuy();
        List<RowItem> rows = new ArrayList<>();
        for (PriceBook.Quote q : new PriceBook(kitchen.catalog).compare(items, lat(), lng(), nearest, kitchen.taste().stores)) {
            rows.add(RowItem.of(q.store.name)
                    .subtitle(Words.get(R.string.store_summary, Text.number(Math.round(q.km * 10) / 10.0), q.available, items.size())
                            + ", " + Text.lower(q.store.delivers ? Words.get(R.string.delivers, Text.money(q.store.fee)) : Words.get(R.string.pickup_only)))
                    .tag(Text.money(q.sum), Shelf.Status.FRESH)
                    .click(() -> StoreActivity.open(requireContext(), q.store.id, lat(), lng())));
        }
        if (rows.isEmpty()) rows.add(RowItem.of(Words.get(R.string.no_prices)));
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
        if (allowed()) {
            retrying = false;
            locate();
            return;
        }
        couldExplain = canExplain();
        askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    private boolean allowed() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean canExplain() {
        return shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    private void openAppSettings() {
        inSettings = true;
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", requireContext().getPackageName(), null)));
    }

    @SuppressLint("MissingPermission") // Chỉ gọi sau khi đã được cấp quyền.
    private void locate() {
        LocationManager m = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);
        String provider = Build.VERSION.SDK_INT >= 31 && m.isProviderEnabled(LocationManager.FUSED_PROVIDER)
                ? LocationManager.FUSED_PROVIDER
                : m.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER : null;
        if (provider == null) {
            useDefaultPlace(Words.get(R.string.location_off));
            return;
        }
        useDefaultPlace(Words.get(R.string.locating));
        locating = new CancellationSignal();
        LocationManagerCompat.getCurrentLocation(m, provider, locating,
                ContextCompat.getMainExecutor(requireContext()), this::onLocation);
    }

    private void onLocation(@Nullable Location found) {
        if (view == null) return;
        if (found == null) {
            useDefaultPlace(Words.get(R.string.location_failed));
            return;
        }
        double km = PriceBook.distanceKm(found.getLatitude(), found.getLongitude(),
                kitchen.catalog.centerLat(), kitchen.catalog.centerLng());
        if (km > MAX_KM) {
            useDefaultPlace(Words.get(R.string.location_far));
            return;
        }
        location = found;
        locationNote = Words.get(R.string.location_used);
        renderStores();
    }

    private void useDefaultPlace(String why) {
        storesOpen = true;
        denied = false;
        location = null;
        locationNote = Words.get(R.string.location_default, why, kitchen.catalog.centerName());
        renderStores();
    }

    private String label(BuyItem b) {
        return kitchen.catalog.label(b.foodId, b.name);
    }

    private void editAmount(BuyItem b) {
        DialogAmountBinding v = DialogAmountBinding.inflate(getLayoutInflater());
        String[] unit = {b.unit};
        v.qty.setText(b.qty == null ? "" : Text.number(b.qty));
        Ui.menu(v.unit, Words.list(R.array.unit_names), Ui.indexOf(Food.UNITS, b.unit), i -> unit[0] = Food.UNITS[i]);
        new MaterialAlertDialogBuilder(requireContext()).setTitle(Words.get(R.string.how_much_to_buy, Text.lower(label(b))))
                .setView(v.getRoot())
                .setPositiveButton(Words.get(R.string.save), (d, i) -> {
                    b.qty = Text.parse(String.valueOf(v.qty.getText()));
                    b.unit = unit[0];
                    kitchen.saveBuy(b);
                })
                .setNegativeButton(Words.get(R.string.cancel), null).show();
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
            RowBuyBinding row = RowBuyBinding.inflate(getLayoutInflater(), parent, false);
            // Chữ lớn thì lượng nằm dưới tên món, bỏ lề trong để hai dòng thẳng hàng.
            if (AdaptiveRow.isLargeText(requireContext())) row.qty.setPaddingRelative(0, 0, row.qty.getPaddingEnd(), 0);
            return new BuyHolder(row);
        }

        @Override
        public void onBindViewHolder(@NonNull BuyHolder holder, int position) {
            BuyItem b = items.get(position);
            RowBuyBinding v = holder.view;
            Food food = kitchen.catalog.food(b.foodId);
            v.icon.setImageResource(Ui.icon(requireContext(), kitchen.catalog.iconFor(b.name, food == null ? 4 : food.category)));
            v.title.setText(label(b));
            v.title.setPaintFlags(b.done ? v.title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                    : v.title.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            Ui.text(v.subtitle, null);
            String amount = Text.amount(b.qty, b.unit);
            v.qty.setText(b.qty == null ? Words.get(R.string.field_qty) : amount);
            v.qty.setContentDescription(Words.get(R.string.edit_amount, label(b), amount));
            v.check.setOnCheckedChangeListener(null);
            v.check.setChecked(b.done);
            v.check.setContentDescription(Words.get(R.string.bought_item, label(b)));
            v.check.setOnCheckedChangeListener((x, on) -> {
                b.done = on;
                kitchen.saveBuy(b);
            });
            v.qty.setOnClickListener(x -> editAmount(b));
            v.remove.setContentDescription(Words.get(R.string.remove_item, label(b)));
            v.remove.setOnClickListener(x -> {
                kitchen.removeBuys(Collections.singletonList(b));
                host().message(Words.get(R.string.removed_item, label(b)), Words.get(R.string.undo), () -> kitchen.saveBuy(b));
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
