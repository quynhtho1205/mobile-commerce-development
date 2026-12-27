package vn.edu.uel.fridgemate.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.databinding.ActivityTasteBinding;
import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.Recipe;
import vn.edu.uel.fridgemate.model.Taste;

/** Khai khẩu vị một lần khi mới dùng, sửa lại lúc nào cũng được. */
public class TasteActivity extends BaseActivity {
    static final String EXTRA_FIRST = "first";
    /** Nhóm tự chọn vài món nhiều người hay tránh để bấm nhanh, món khác thì tìm. */
    private static final String[] OFTEN_DISLIKED = {"toi", "hanhtay", "nam", "otchuong", "bixanh", "phomai"};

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
        for (int i = 0; i < Taste.ALLERGIES.length; i++) {
            toggle(view.allergies, Words.list(R.array.allergies)[i], Taste.ALLERGIES[i], taste.allergies);
        }
        for (int i = 0; i < Words.list(R.array.diets).length; i++) {
            int diet = i;
            Ui.chip(view.diet, Words.list(R.array.diets)[i], taste.diet == i, on -> {
                if (on) taste.diet = diet;
            });
        }
        Ui.chip(view.spicy, Words.get(R.string.spicy_ok), taste.spicyOk, on -> taste.spicyOk = on);
        Ui.chip(view.spicy, Words.get(R.string.not_spicy), !taste.spicyOk, on -> taste.spicyOk = !on);
        Set<String> shown = new LinkedHashSet<>(Arrays.asList(OFTEN_DISLIKED));
        shown.addAll(taste.dislikes);
        for (String id : shown) {
            Food f = kitchen.catalog.food(id);
            if (f != null) toggle(view.dislikes, f.name, f.id, taste.dislikes);
        }
        view.dislike.setAdapter(new NameAdapter(this, kitchen.catalog));
        view.dislike.setOnItemClickListener((parent, v, position, id) -> addDislike());
        view.dislike.setOnEditorActionListener((v, action, event) -> {
            addDislike();
            view.dislike.dismissDropDown();
            // Trả về false để máy tự đóng bàn phím.
            return false;
        });
        for (int i = 0; i < Recipe.CUISINES.length; i++) {
            toggle(view.cuisines, Words.list(R.array.cuisines)[i], Recipe.CUISINES[i], taste.cuisines);
        }
        for (int i = 0; i < Taste.TOOLS.length; i++) {
            toggle(view.tools, Words.list(R.array.tools)[i], Taste.TOOLS[i], taste.tools);
        }
    }

    /** Món vừa tìm hiện thành một nút đã chọn, bấm lại để bỏ. */
    private void addDislike() {
        String typed = Text.plain(String.valueOf(view.dislike.getText()));
        if (typed.isEmpty()) return;
        for (Food f : kitchen.catalog.foods()) {
            if (!Text.plain(f.name).equals(typed)) continue;
            view.dislike.setText("", false);
            for (int i = 0; i < view.dislikes.getChildCount(); i++) {
                Chip chip = (Chip) view.dislikes.getChildAt(i);
                if (!f.name.contentEquals(chip.getText())) continue;
                chip.setChecked(true);
                return;
            }
            taste.dislikes.add(f.id);
            toggle(view.dislikes, f.name, f.id, taste.dislikes);
            return;
        }
        message(Words.get(R.string.dislike_unknown));
    }

    private static void toggle(ChipGroup group, String label, String value, Set<String> set) {
        Ui.toggle(group, label, value, set, () -> { });
    }
}
