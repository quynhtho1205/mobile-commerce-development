package vn.edu.uel.fridgemate.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;

import com.google.android.material.chip.ChipGroup;

import java.util.Set;

import vn.edu.uel.fridgemate.databinding.ActivityTasteBinding;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.Recipe;
import vn.edu.uel.fridgemate.model.Taste;

/** Khai khẩu vị một lần khi mới dùng, sửa lại lúc nào cũng được. */
public class TasteActivity extends BaseActivity {
    static final String EXTRA_FIRST = "first";

    private ActivityTasteBinding view;
    private Taste taste;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        view = ActivityTasteBinding.inflate(getLayoutInflater());
        setContentView(view.getRoot());
        boolean first = getIntent().getBooleanExtra(EXTRA_FIRST, false);
        Ui.show(view.skip, first);
        view.save.setOnClickListener(v -> {
            if (taste == null) return;
            kitchen.setTaste(taste);
            next(first);
        });
        view.skip.setOnClickListener(v -> {
            if (taste == null) return;
            kitchen.setTaste(new Taste());
            next(first);
        });
    }

    /** Lần đầu thì mời chụp tủ lạnh luôn để khỏi gõ từng món. */
    private void next(boolean first) {
        if (first) startActivity(new Intent(this, ScanActivity.class));
        finish();
    }

    @Override
    protected void render() {
        if (taste != null) return;
        taste = kitchen.taste().copy();
        for (String[] a : Taste.ALLERGIES) toggle(view.allergies, a[0], a[1], taste.allergies);
        for (int i = 0; i < Taste.DIETS.length; i++) {
            int diet = i;
            Ui.chip(view.diet, Taste.DIETS[i], taste.diet == i, on -> {
                if (on) taste.diet = diet;
            });
        }
        Ui.chip(view.spicy, "Ăn được cay", taste.spicyOk, on -> taste.spicyOk = on);
        Ui.chip(view.spicy, "Không ăn cay", !taste.spicyOk, on -> taste.spicyOk = !on);
        for (Food f : kitchen.catalog.foods()) toggle(view.dislikes, f.name, f.id, taste.dislikes);
        for (String c : Recipe.CUISINES) toggle(view.cuisines, c, c, taste.cuisines);
        for (String t : Taste.TOOLS) toggle(view.tools, t, t, taste.tools);
    }

    private static void toggle(ChipGroup group, String label, String value, Set<String> set) {
        Ui.toggle(group, label, value, set, () -> { });
    }
}
