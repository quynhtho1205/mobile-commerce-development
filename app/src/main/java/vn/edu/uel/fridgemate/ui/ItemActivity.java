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
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.FoodLot;

/** Chi tiết một món: trạng thái, từng lần mua, và nút báo còn nhiều, còn ít, hết. */
public class ItemActivity extends BaseActivity {
    private static final String EXTRA_KEY = "key";

    private ActivityItemBinding view;
    private final RowAdapter lots = new RowAdapter();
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
        Ui.tag(view.tag, group.status.label, Ui.color(group.status), Ui.background(group.status));
        view.advice.setText(advice(today));
        Ui.show(view.cook, group.foodId != null && group.status != Shelf.Status.CHECK);
        view.lotsTitle.setText(group.lots.size() == 1 ? "Lần mua" : group.lots.size() + " lần mua, phần cũ dùng trước");
        List<RowItem> rows = new ArrayList<>();
        for (FoodLot l : group.lots) {
            String dates = (l.bought == null ? "Chưa rõ ngày mua" : "Mua " + Dates.day(l.bought))
                    + (l.expires == null ? "" : ", hạn " + Dates.day(l.expires) + " (" + Shelf.sourceName(l) + ")")
                    + (l.opened == null ? "" : ", mở " + Dates.day(l.opened));
            rows.add(RowItem.of(Text.capital(Shelf.totalAmount(List.of(l))) + ", " + Text.lower(Food.PLACES[l.place]))
                    .subtitle(dates).tag(kitchen.shelf.timeLeft(l, today), kitchen.shelf.status(l, today))
                    .click(() -> edit(l)));
        }
        lots.submit(rows);
    }

    private String advice(long today) {
        FoodLot worst = group.worst;
        if (group.status == Shelf.Status.CHECK) {
            String why = worst.expires == null ? "Chưa rõ mua từ khi nào."
                    : "Đã qua hạn " + Shelf.sourceName(worst) + " " + (today - worst.expires) + " ngày.";
            return why + " Hãy xem màu, mùi và bao bì trước khi dùng, nghi ngờ thì bỏ. App không biết chắc món còn dùng được không.";
        }
        if (worst.expires == null) return "Đồ để được lâu. Thêm hạn trên bao bì nếu bạn muốn được nhắc.";
        String source = Shelf.sourceName(worst);
        return group.status == Shelf.Status.SOON
                ? "Nên nấu sớm, hạn " + source + " là " + Dates.day(worst.expires) + "."
                : "Chưa cần gấp, hạn " + source + " là " + Dates.day(worst.expires) + ".";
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
        message("Đã ghi còn nhiều");
    }

    private void runningLow() {
        setLevel(FoodLot.LOW);
        String name = group.name;
        message("Đã ghi còn ít", "Thêm vào đồ cần mua", () -> {
            kitchen.addBuy(name, null, null);
            message("Đã thêm " + name + " vào Đi chợ");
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
        new MaterialAlertDialogBuilder(this).setTitle("Đã bỏ " + name + " khỏi tủ")
                .setMessage("Thêm vào danh sách mua để mua lại không?")
                .setPositiveButton("Thêm", (d, i) -> kitchen.addBuy(name, null, null))
                .setNegativeButton("Không", null)
                .setNeutralButton("Hoàn tác", (d, i) -> kitchen.saveLots(removed))
                .setOnDismissListener(d -> {
                    asking = false;
                    render();
                }).show();
    }
}
