package vn.edu.uel.fridgemate.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.databinding.ActivityItemBinding;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.RecipeEngine;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.FoodLot;

/** Chi tiết một món: trạng thái, từng lần mua, và nút báo còn nhiều, còn ít, hết. */
public class ItemActivity extends BaseActivity {
    private static final String EXTRA_KEY = "key";

    private ActivityItemBinding view;
    /** Đủ để chọn nhanh, muốn xem hết thì bấm nút bên dưới. */
    private static final int DISHES = 2;
    private final RowAdapter lots = new RowAdapter(), dishes = new RowAdapter();
    private Shelf.Group group;
    /** Đang hỏi có mua lại không sau khi báo hết. */
    private boolean asking;

    static void open(Context c, String key) {
        c.startActivity(new Intent(c, ItemActivity.class).putExtra(EXTRA_KEY, key));
    }

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        view = ActivityItemBinding.inflate(getLayoutInflater());
        setContentView(view.getRoot());
        view.lots.setAdapter(lots);
        view.dishes.setAdapter(dishes);
        view.cook.setOnClickListener(v -> findRecipes());
        view.levels.much.setOnClickListener(v -> stillPlenty());
        view.levels.little.setOnClickListener(v -> runningLow());
        view.levels.none.setOnClickListener(v -> finished());
    }

    @Override
    protected void render() {
        if (asking) return;
        group = kitchen.group(getIntent().getStringExtra(EXTRA_KEY));
        if (group == null) {
            finish();
            return;
        }
        long today = Dates.today();
        view.icon.setImageResource(Ui.icon(this, group.icon));
        view.icon.setImageAlpha(group.isLow() ? 110 : 255);
        view.name.setText(group.name);
        view.amount.setText(Text.capital(Shelf.totalAmount(group.lots)));
        Ui.tag(view.tag, group.status.label(), Ui.color(group.status), Ui.background(group.status));
        view.advice.setText(advice(today));
        Ui.text(view.storage, storage());
        renderDishes(today);
        view.lotsTitle.setText(Words.count(R.plurals.lots_title, group.lots.size()));
        Ui.show(view.lotsHint, group.lots.size() > 1);
        List<RowItem> rows = new ArrayList<>();
        for (FoodLot l : group.lots) {
            String dates = (l.bought == null ? Words.get(R.string.no_purchase_date) : Words.get(R.string.bought_on, Dates.day(l.bought)))
                    + (l.expires == null ? "" : ", " + Words.get(R.string.expires_on, Dates.day(l.expires), Shelf.sourceName(l)))
                    + (l.opened == null ? "" : ", " + Words.get(R.string.opened_on, Dates.day(l.opened)));
            rows.add(RowItem.of(Text.capital(Shelf.totalAmount(List.of(l))) + ", " + Text.lower(Words.list(R.array.places)[l.place]))
                    .subtitle(dates).tag(kitchen.shelf.timeLeft(l, today), kitchen.shelf.status(l, today))
                    .click(() -> edit(l)));
        }
        lots.submit(rows);
    }

    private void renderDishes(long today) {
        List<RowItem> rows = new ArrayList<>();
        if (group.foodId != null && group.status != Shelf.Status.CHECK) {
            List<RecipeEngine.Suggestion> found = kitchen.recipes.using(group.foodId, kitchen.request.people,
                    kitchen.taste(), kitchen.ratings(), kitchen.lots(), today);
            for (RecipeEngine.Suggestion s : found.subList(0, Math.min(DISHES, found.size()))) rows.add(CookFragment.row(this, s));
        }
        Ui.show(view.dishesBox, !rows.isEmpty());
        String name = Text.lower(group.name);
        view.dishesTitle.setText(Words.get(R.string.item_dishes, name));
        view.cook.setText(Words.get(R.string.item_cook, name));
        dishes.submit(rows);
    }

    private String advice(long today) {
        FoodLot worst = group.worst;
        if (group.status == Shelf.Status.CHECK) {
            String why = worst.expires == null ? Words.get(R.string.advice_unknown)
                    : Words.count(R.plurals.advice_over, (int) (today - worst.expires), Shelf.sourceName(worst));
            return why + " " + Words.get(R.string.advice_check);
        }
        if (worst.expires == null) return Words.get(R.string.advice_long);
        String source = Shelf.sourceName(worst);
        return group.status == Shelf.Status.SOON
                ? Words.get(R.string.advice_soon, source, Dates.day(worst.expires))
                : Words.get(R.string.advice_fresh, source, Dates.day(worst.expires));
    }

    /** Số ngày bảo quản thông thường và nguồn của số đó. Trống với món app chưa biết. */
    private String storage() {
        Food f = kitchen.catalog.food(group.foodId);
        int place = group.worst.place;
        if (f == null || f.days[place] == 0) return null;
        String days = Words.count(R.plurals.days, f.days[place]);
        String where = Text.lower(Words.list(R.array.places)[place]);
        int source = sourceName(f.sources[place]);
        return source == 0 ? Words.get(R.string.storage_line_estimate, days, where)
                : Words.get(R.string.storage_line, days, where, Words.get(source));
    }

    /** 0 khi số ngày là nhóm tự ước chừng. */
    private static int sourceName(String source) {
        switch (source) {
            case "foodsafety": return R.string.source_foodsafety;
            case "unl": return R.string.source_unl;
            case "clemson": return R.string.source_clemson;
            case "foodkeeper": return R.string.source_foodkeeper;
            default: return 0;
        }
    }

    private void edit(FoodLot old) {
        LotSheet.show(this, old, lot -> {
            kitchen.saveLot(lot);
            getIntent().putExtra(EXTRA_KEY, kitchen.shelf.key(lot));
        }, () -> kitchen.removeLots(Collections.singletonList(old)));
    }

    private void findRecipes() {
        RecipeEngine.Request q = kitchen.request;
        q.clearExtras();
        q.query = "";
        q.minutes = CookFragment.ANY_TIME;
        q.mustUse.add(group.foodId);
        startActivity(new Intent(this, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, R.id.tab_cook)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
        finish();
    }

    private void stillPlenty() {
        setLevel(null);
        message(Words.get(R.string.noted_much));
    }

    private void runningLow() {
        setLevel(FoodLot.LOW);
        String name = group.name;
        message(Words.get(R.string.noted_low), Words.get(R.string.add_to_list), () -> {
            kitchen.addBuy(name, null, null);
            message(Words.get(R.string.added_to_shop, name));
        });
    }

    private void setLevel(String level) {
        for (FoodLot l : new ArrayList<>(group.lots)) {
            l.level = level;
            kitchen.saveLot(l);
        }
    }

    private void finished() {
        asking = true;
        List<FoodLot> removed = new ArrayList<>(group.lots);
        String name = group.name;
        kitchen.removeLots(removed);
        new MaterialAlertDialogBuilder(this).setTitle(Words.get(R.string.removed_from_kitchen, name))
                .setMessage(Words.get(R.string.buy_again))
                .setPositiveButton(Words.get(R.string.action_add), (d, i) -> kitchen.addBuy(name, null, null))
                .setNegativeButton(Words.get(R.string.no), null)
                .setNeutralButton(Words.get(R.string.undo), (d, i) -> kitchen.saveLots(removed))
                .setOnDismissListener(d -> {
                    asking = false;
                    render();
                }).show();
    }
}
