package vn.edu.uel.fridgemate.ui;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.databinding.ActivityRecipeBinding;
import vn.edu.uel.fridgemate.logic.RecipeEngine;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.model.PendingCook;
import vn.edu.uel.fridgemate.model.Recipe;
import vn.edu.uel.fridgemate.notify.Notifier;
import vn.edu.uel.fridgemate.notify.Reminders;

/** Công thức, so với đồ đang có, thêm món thiếu vào danh sách mua. */
public class RecipeActivity extends BaseActivity {
    private static final String EXTRA_ID = "id", PEOPLE = "people";
    private static final int MAX_PEOPLE = 10;
    /** Công thức có từng này bước và nguyên liệu trở xuống thì hình và chữ to hơn. */
    private static final int SHORT = 3;

    private ActivityRecipeBinding view;
    private final RowAdapter needs = new RowAdapter();
    private Recipe recipe;
    private int people;

    private final ActivityResultLauncher<String> askNotify = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) message(Words.get(R.string.no_notify_ok));
            });

    static void open(Context c, String recipeId) {
        c.startActivity(new Intent(c, RecipeActivity.class).putExtra(EXTRA_ID, recipeId));
    }

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        view = ActivityRecipeBinding.inflate(getLayoutInflater());
        setContentView(view.getRoot());
        recipe = kitchen.catalog.recipe(getIntent().getStringExtra(EXTRA_ID));
        if (recipe == null) {
            finish();
            return;
        }
        people = state != null ? state.getInt(PEOPLE) : isCooking() ? kitchen.pending().people : kitchen.request.people;
        view.needs.setAdapter(needs);
        view.name.setText(recipe.name);
        view.meta.setText(Words.get(R.string.recipe_meta, recipe.minutes, Text.lower(recipe.kindName()), recipe.cuisineName())
                + (recipe.spicy ? ", " + Words.get(R.string.spicy) : "")
                + (recipe.tool.isEmpty() ? "" : ", " + Words.get(R.string.needs_tool, Text.lower(recipe.toolName()))));
        view.icon.setImageResource(Ui.icon(this, kitchen.catalog.food(recipe.parts.get(0).foodId).icon));
        boolean isShort = recipe.steps.size() <= SHORT && recipe.parts.size() <= SHORT;
        if (isShort) {
            int size = getResources().getDimensionPixelSize(R.dimen.big_dish);
            view.icon.getLayoutParams().width = size;
            view.icon.getLayoutParams().height = size;
        }
        for (int i = 0; i < recipe.steps.size(); i++) {
            TextView t = new TextView(this, null, 0, R.style.Body);
            t.setText((i + 1) + ". " + recipe.steps.get(i));
            if (isShort) t.setTextSize(18);
            t.setPadding(0, 0, 0, getResources().getDimensionPixelSize(R.dimen.step_gap));
            view.steps.addView(t);
        }
        view.less.setOnClickListener(v -> changePeople(-1));
        view.plus.setOnClickListener(v -> changePeople(1));
        view.missing.setOnClickListener(v -> addMissing());
        view.cook.setOnClickListener(v -> cook());
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt(PEOPLE, people);
    }

    @Override
    protected void onRotate(boolean landscape) {
        Ui.sideBySide(view.bottomBar, landscape && view.missing.getVisibility() == View.VISIBLE);
    }

    private boolean isCooking() {
        return kitchen.pending() != null && kitchen.pending().recipeId.equals(recipe.id);
    }

    private void changePeople(int by) {
        people = Math.max(1, Math.min(MAX_PEOPLE, people + by));
        kitchen.request.people = people;
        render();
    }

    @Override
    protected void render() {
        if (recipe == null) return;
        boolean cooking = isCooking();
        if (cooking) people = kitchen.pending().people;
        List<RowItem> rows = new ArrayList<>();
        int missing = 0;
        boolean fits = kitchen.recipes.fits(recipe, kitchen.taste());
        for (RecipeEngine.Need n : kitchen.needs(recipe, people)) {
            if (n.lacking > 0) missing++;
            RowItem row = RowItem.of(n.food.name).icon(n.food.icon, n.have == RecipeEngine.Have.NONE)
                    .subtitle(Words.get(R.string.need_amount, Text.amount(n.qty, n.unit)));
            if (n.have == RecipeEngine.Have.ENOUGH) row.tag(n.soon ? Words.get(R.string.enough_soon) : Words.get(R.string.enough), n.soon ? Shelf.Status.SOON : Shelf.Status.FRESH);
            if (n.have == RecipeEngine.Have.PARTLY) row.tag(Words.get(R.string.lacking, Text.amount(n.lacking, n.unit)), Shelf.Status.CHECK);
            if (n.have == RecipeEngine.Have.NONE) row.tag(Words.get(R.string.not_in_stock), R.color.muted, R.color.line);
            if (n.have == RecipeEngine.Have.UNSURE) row.tag(Words.get(R.string.is_it_enough), Shelf.Status.CHECK);
            if (n.have == RecipeEngine.Have.CHECK) row.tag(Words.get(R.string.status_check), Shelf.Status.CHECK);
            if (kitchen.group(n.food.id) != null) row.click(() -> ItemActivity.open(this, n.food.id));
            rows.add(row);
        }
        needs.submit(rows);
        view.people.setText(Words.count(R.plurals.people, people));
        view.less.setEnabled(!cooking && people > 1);
        view.plus.setEnabled(!cooking && people < MAX_PEOPLE);
        Ui.text(view.reason, fits ? null : Words.get(R.string.does_not_fit));
        view.reason.setTextColor(getColor(R.color.soon));
        Ui.show(view.missing, missing > 0);
        Ui.sideBySide(view.bottomBar, isLandscape() && missing > 0);
        view.missing.setText(Words.count(R.plurals.add_missing, missing));
        view.cook.setText(cooking ? Words.get(R.string.cook_finished) : Words.get(R.string.recipe_cook));
    }

    private void addMissing() {
        int count = 0;
        for (RecipeEngine.Need n : kitchen.needs(recipe, people)) {
            if (n.lacking <= 0) continue;
            kitchen.addBuy(n.food.name, n.lacking, n.unit);
            count++;
        }
        message(Words.count(R.plurals.added_missing, count), Words.get(R.string.open),
                () -> startActivity(new Intent(this, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, R.id.tab_shop)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)));
    }

    private void cook() {
        if (isCooking()) {
            startActivity(new Intent(this, CookedActivity.class));
            finish();
            return;
        }
        if (kitchen.pending() == null) {
            startCooking();
            return;
        }
        String before = kitchen.catalog.recipe(kitchen.pending().recipeId).name;
        new MaterialAlertDialogBuilder(this).setTitle(Words.get(R.string.ask_cooked, before))
                .setMessage(Words.get(R.string.not_deducted))
                .setPositiveButton(Words.get(R.string.cook_answer_done), (d, i) -> startActivity(new Intent(this, CookedActivity.class)))
                .setNegativeButton(Words.get(R.string.switch_dish), (d, i) -> startCooking()).show();
    }

    private void startCooking() {
        kitchen.setPending(new PendingCook(recipe.id, people, kitchen.request.meal));
        Reminders.scheduleCook(this, kitchen.request.meal);
        if (!Notifier.allowed(this) && Build.VERSION.SDK_INT >= 33) {
            askNotify.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
        message(Words.get(R.string.cook_started));
    }
}
