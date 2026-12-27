package vn.edu.uel.fridgemate.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.databinding.ActivityCookedBinding;
import vn.edu.uel.fridgemate.databinding.RowAmountBinding;
import vn.edu.uel.fridgemate.databinding.ViewLevelsBinding;
import vn.edu.uel.fridgemate.logic.RecipeEngine;
import vn.edu.uel.fridgemate.logic.Stock;
import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.FoodLot;
import vn.edu.uel.fridgemate.model.Recipe;
import vn.edu.uel.fridgemate.notify.Reminders;

/** Sau khi nấu: xác nhận lượng đã dùng, trừ kho, rồi hỏi món có hợp miệng không. */
public class CookedActivity extends BaseActivity {
    /** Trừ luôn theo công thức vì người dùng đã bấm "Đã nấu". */
    public static final String EXTRA_AUTO = "auto";

    private ActivityCookedBinding view;
    private final Map<RecipeEngine.Need, RowAmountBinding> inputs = new LinkedHashMap<>();
    private Recipe recipe;
    private boolean done;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        view = ActivityCookedBinding.inflate(getLayoutInflater());
        setContentView(view.getRoot());
    }

    @Override
    protected void render() {
        if (recipe != null) return;
        if (kitchen.pending() == null) {
            // Đã trả lời ở nơi khác, ví dụ bấm lại thông báo cũ.
            goHome();
            return;
        }
        recipe = kitchen.catalog.recipe(kitchen.pending().recipeId);
        view.heading.setText(recipe.name);
        Ui.show(view.result, false);
        for (RecipeEngine.Need n : kitchen.needs(recipe, kitchen.pending().people)) {
            if (!isStocked(n.food)) continue;
            RowAmountBinding row = RowAmountBinding.inflate(getLayoutInflater(), view.amounts, true);
            row.getRoot().setId(View.generateViewId());
            row.box.setHint(Words.get(R.string.used_hint, n.food.name));
            row.box.setSuffixText(Text.unit(n.unit, n.qty));
            row.input.setText(Text.number(n.qty));
            row.input.setSaveEnabled(false);
            inputs.put(n, row);
        }
        view.intro.setText(inputs.isEmpty() ? Words.get(R.string.cooked_none)
                : Words.count(R.plurals.cooked_edit, kitchen.pending().people));
        view.confirm.setText(Words.get(R.string.deduct));
        view.confirm.setOnClickListener(v -> confirm());
        if (getIntent().getBooleanExtra(EXTRA_AUTO, false)) confirm();
    }

    private boolean isStocked(Food f) {
        for (FoodLot l : kitchen.lots()) if (f.id.equals(l.foodId)) return true;
        return false;
    }

    private void confirm() {
        if (done) {
            goHome();
            return;
        }
        List<Stock.Used> used = new ArrayList<>();
        for (Map.Entry<RecipeEngine.Need, RowAmountBinding> e : inputs.entrySet()) {
            String typed = String.valueOf(e.getValue().input.getText()).trim();
            Double qty = Text.parse(typed);
            boolean unused = typed.isEmpty() || typed.matches("0+([.,]0*)?");
            Ui.error(e.getValue().box, qty == null && !unused ? Words.get(R.string.error_number) : null);
            if (qty == null && !unused) return;
            if (qty != null) used.add(new Stock.Used(e.getKey().food, qty, e.getKey().unit));
        }
        done = true;
        Reminders.cancelCook(this);
        showResult(kitchen.cook(used));
    }

    private void showResult(Stock.Result r) {
        view.title.setText(Words.get(R.string.cooked_done));
        view.intro.setText(r.messages.isEmpty() ? Words.get(R.string.cooked_no_change) : Words.get(R.string.cooked_deducted));
        Ui.show(view.amounts, false);
        Ui.show(view.result, true);
        RowAdapter messages = new RowAdapter();
        List<RowItem> rows = new ArrayList<>();
        for (String m : r.messages) rows.add(RowItem.of(m));
        messages.submit(rows);
        view.messages.setAdapter(messages);
        for (Food f : r.ask) askLevel(f);
        view.like.setOnClickListener(v -> rate(1));
        view.dislike.setOnClickListener(v -> rate(-1));
        view.confirm.setText(Words.get(R.string.finish));
    }

    /** Kho ghi "1 bó" mà công thức ghi "200 g" thì không trừ được, hỏi nhanh còn bao nhiêu. */
    private void askLevel(Food f) {
        TextView title = new TextView(this, null, 0, R.style.H2);
        title.setText(Words.get(R.string.how_much_left, f.name));
        title.setPadding(0, getResources().getDimensionPixelSize(R.dimen.question_gap), 0, 0);
        view.asks.addView(title);
        ViewLevelsBinding levels = ViewLevelsBinding.inflate(getLayoutInflater(), view.asks, true);
        levels.getRoot().setId(View.generateViewId());
        levels.much.setOnClickListener(v -> answer(f, title, levels, null, Words.get(R.string.view_levels_much)));
        levels.little.setOnClickListener(v -> answer(f, title, levels, FoodLot.LOW, Words.get(R.string.view_levels_little)));
        levels.none.setOnClickListener(v -> {
            kitchen.removeLots(lotsOf(f));
            answered(f, title, levels, Words.get(R.string.view_levels_none));
        });
    }

    private List<FoodLot> lotsOf(Food f) {
        List<FoodLot> out = new ArrayList<>();
        for (FoodLot l : kitchen.lots()) if (f.id.equals(l.foodId)) out.add(l);
        return out;
    }

    private void answer(Food f, TextView title, ViewLevelsBinding levels, String level, String text) {
        for (FoodLot l : lotsOf(f)) {
            l.level = level;
            kitchen.saveLot(l);
        }
        answered(f, title, levels, text);
    }

    private void answered(Food f, TextView title, ViewLevelsBinding levels, String text) {
        title.setText(f.name + ": " + Text.lower(text));
        Ui.show(levels.getRoot(), false);
    }

    private void rate(int rating) {
        kitchen.rate(recipe.id, rating);
        Ui.show(view.rateBox, false);
        message(rating > 0 ? Words.get(R.string.rated_up) : Words.get(R.string.rated_down));
    }

    private void goHome() {
        startActivity(new Intent(this, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, R.id.tab_today)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
        finish();
    }
}
