package vn.edu.uel.fridgemate.ui;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Catalog;
import vn.edu.uel.fridgemate.data.Kitchen;
import vn.edu.uel.fridgemate.databinding.SheetLotBinding;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.FoodLot;

/** Bảng nhập hoặc sửa một lần mua. Sửa trên bản sao, chỉ trả ra khi bấm Xong. */
final class LotSheet {
    private final AppCompatActivity activity;
    private final Kitchen kitchen;
    private final FoodLot lot;
    private final SheetLotBinding view;
    private final BottomSheetDialog dialog;

    /** @param onDelete null khi là món mới, chưa có gì để bỏ */
    static void show(AppCompatActivity activity, FoodLot lot, Consumer<FoodLot> onSave, Runnable onDelete) {
        new LotSheet(activity, lot.copy(), onSave, onDelete);
    }

    private LotSheet(AppCompatActivity activity, FoodLot lot, Consumer<FoodLot> onSave, Runnable onDelete) {
        this.activity = activity;
        this.lot = lot;
        kitchen = Kitchen.get(activity);
        view = SheetLotBinding.inflate(activity.getLayoutInflater());
        dialog = new BottomSheetDialog(activity);

        view.heading.setText(onDelete == null ? Words.get(R.string.main_add) : Words.get(R.string.sheet_lot_heading));
        view.name.setAdapter(new NameAdapter(activity, kitchen.catalog));
        view.name.setText(kitchen.catalog.label(lot.foodId, lot.name), false);
        view.qty.setText(lot.qty == null ? "" : Text.number(lot.qty));
        Ui.onText(view.name, this::nameChanged);
        Ui.onText(view.qty, s -> {
            lot.qty = Text.parse(s);
            lot.level = null;
            Ui.error(view.qtyBox, null);
        });
        view.bought.setOnClickListener(v -> chooseBought());
        view.expires.setOnClickListener(v -> chooseExpiry());
        view.opened.setOnClickListener(v -> chooseOpened());
        view.save.setOnClickListener(v -> {
            if (!isValid()) return;
            lot.name = Text.capital(lot.name);
            onSave.accept(lot);
            dialog.dismiss();
        });
        Ui.show(view.delete, onDelete != null);
        view.delete.setOnClickListener(v -> {
            onDelete.run();
            dialog.dismiss();
        });
        refresh();
        dialog.setContentView(view.getRoot());
        dialog.getBehavior().setSkipCollapsed(true);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.show();
    }

    private boolean isValid() {
        boolean named = !lot.name.trim().isEmpty();
        Ui.error(view.nameBox, named ? null : Words.get(R.string.error_name));
        boolean qtyOk = lot.qty != null || String.valueOf(view.qty.getText()).trim().isEmpty();
        Ui.error(view.qtyBox, qtyOk ? null : Words.get(R.string.error_qty));
        return named && qtyOk;
    }

    /** Hình, nhóm, nơi cất và hạn đổi theo khi tên khớp với món khác. */
    private void nameChanged(String name) {
        Ui.error(view.nameBox, null);
        Catalog.Guess g = kitchen.catalog.guess(name);
        String food = g == null || g.food == null ? null : g.food.id;
        if (Objects.equals(food, lot.foodId) && food != null) lot.name = name;
        else kitchen.rename(lot, name);
        refresh();
    }

    private void refresh() {
        view.icon.setImageResource(Ui.icon(activity, kitchen.catalog.iconFor(lot.name, lot.category)));
        Ui.menu(view.unit, Words.list(R.array.unit_names), Ui.indexOf(Food.UNITS, lot.unit), i -> lot.unit = Food.UNITS[i]);
        Ui.menu(view.place, Words.list(R.array.places), lot.place, i -> {
            lot.place = i;
            estimateAgain();
        });
        Ui.menu(view.category, Words.list(R.array.categories), lot.category, i -> {
            lot.category = i;
            estimateAgain();
        });
        showDates();
    }

    private void estimateAgain() {
        kitchen.shelf.estimate(lot);
        showDates();
    }

    private void showDates() {
        view.bought.setText(Words.get(R.string.bought_line, lot.bought == null ? Words.get(R.string.not_remembered) : Dates.full(lot.bought)));
        view.expires.setText(Words.get(R.string.expires_line, lot.expires == null ? Words.get(R.string.not_set)
                : Dates.full(lot.expires) + " (" + Shelf.sourceName(lot) + ")"));
        view.opened.setText(Words.get(R.string.opened_line, lot.opened == null ? Words.get(R.string.not_noted) : Dates.full(lot.opened)));
    }

    private void choose(String title, String[] items, IntConsumer onPick) {
        new MaterialAlertDialogBuilder(activity).setTitle(title).setItems(items, (d, i) -> onPick.accept(i)).show();
    }

    private void chooseBought() {
        choose(Words.get(R.string.ask_bought), Words.list(R.array.bought_options), i -> {
            if (i == 2) {
                Ui.pickDate(activity.getSupportFragmentManager(), Words.get(R.string.date_bought), lot.bought, true, this::setBought);
            } else setBought(i == 3 ? null : Long.valueOf(Dates.today() - i));
        });
    }

    private void setBought(Long day) {
        lot.bought = day;
        estimateAgain();
    }

    private void chooseExpiry() {
        choose(Words.get(R.string.ask_expiry), Words.list(R.array.expiry_options), i -> {
            if (i == 2) {
                lot.expirySource = FoodLot.ESTIMATED;
                estimateAgain();
                return;
            }
            Ui.pickDate(activity.getSupportFragmentManager(), Words.get(R.string.date_expiry), lot.expires, false, day -> {
                lot.expires = day;
                lot.expirySource = i == 0 ? FoodLot.LABEL : FoodLot.TYPED;
                showDates();
            });
        });
    }

    private void chooseOpened() {
        choose(Words.get(R.string.ask_opened), Words.list(R.array.opened_options), i -> {
            if (i == 1) {
                Ui.pickDate(activity.getSupportFragmentManager(), Words.get(R.string.date_opened), lot.opened, true, day -> {
                    lot.opened = day;
                    showDates();
                });
                return;
            }
            lot.opened = i == 0 ? Long.valueOf(Dates.today()) : null;
            showDates();
        });
    }
}
