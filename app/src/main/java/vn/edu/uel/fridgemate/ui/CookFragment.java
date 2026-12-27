package vn.edu.uel.fridgemate.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Kitchen;
import vn.edu.uel.fridgemate.databinding.FragmentCookBinding;
import vn.edu.uel.fridgemate.databinding.SheetFiltersBinding;
import vn.edu.uel.fridgemate.logic.RecipeEngine;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.Recipe;
import vn.edu.uel.fridgemate.model.Taste;

/** Tab Nấu gì: chọn điều kiện cho bữa ăn rồi xem món gợi ý. */
public class CookFragment extends BaseFragment {
    static final int ANY_TIME = 999;
    private static final int[] MINUTES = {10, 15, 20, 30, 45, 60, ANY_TIME};
    private static final int MAX_PEOPLE = 10, ANY_MISSING = 99;

    private FragmentCookBinding view;
    private final RowAdapter list = new RowAdapter();

    @Override
    public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        if (state == null) kitchen.request.meal = TodayFragment.nextMeal(LocalTime.now());
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        view = FragmentCookBinding.inflate(inflater, parent, false);
        view.list.setAdapter(list);
        RecipeEngine.Request q = kitchen.request;
        for (String meal : new String[]{Recipe.BREAKFAST, Recipe.LUNCH, Recipe.DINNER}) {
            Ui.chip(view.meals, Words.list(R.array.meal_chips)[Recipe.mealIndex(meal)], meal.equals(q.meal), on -> {
                if (!on) return;
                q.meal = meal;
                renderList();
            });
        }
        showCuisines();
        view.search.setText(q.query);
        Ui.onText(view.search, s -> {
            q.query = s;
            renderList();
        });
        view.more.setOnClickListener(v -> showFilters());
        view.clear.setOnClickListener(v -> {
            q.clearExtras();
            showCuisines();
            view.search.setText("");
            renderList();
        });
        return view.getRoot();
    }

    @Override
    public void onDestroyView() {
        view = null;
        super.onDestroyView();
    }

    @Override
    protected void render() {
        if (view == null) return;
        // Trang chi tiết món đặt lại điều kiện rồi mở tab này, nên ô tìm phải theo cho khớp.
        if (!kitchen.request.query.contentEquals(String.valueOf(view.search.getText()))) view.search.setText(kitchen.request.query);
        showCuisines();
        renderList();
    }

    /** Hàng nút chọn món Việt, Hàn, Nhật... Trang khác có thể đặt lại điều kiện nên dựng lại cho khớp. */
    private void showCuisines() {
        RecipeEngine.Request q = kitchen.request;
        view.cuisines.removeAllViews();
        Ui.chip(view.cuisines, Words.get(R.string.any_cuisine), q.cuisine == null, on -> {
            if (on) pickCuisine(null);
        });
        for (int i = 0; i < Recipe.CUISINES.length; i++) {
            String cuisine = Recipe.CUISINES[i];
            Ui.chip(view.cuisines, Words.list(R.array.cuisines)[i], cuisine.equals(q.cuisine), on -> {
                if (on) pickCuisine(cuisine);
            });
        }
    }

    private void pickCuisine(String cuisine) {
        kitchen.request.cuisine = cuisine;
        renderList();
    }

    private static String minutesName(int minutes) {
        return minutes == ANY_TIME ? Words.get(R.string.any_time) : Words.get(R.string.minutes, minutes);
    }

    private void renderList() {
        if (view == null) return;
        int extra = kitchen.request.extraCount();
        view.more.setText(extra == 0 ? Words.get(R.string.cook_more) : Words.get(R.string.cook_more_count, extra));
        List<RowItem> rows = new ArrayList<>();
        for (RecipeEngine.Suggestion s : kitchen.suggest()) rows.add(row(requireContext(), s));
        String found = Words.count(R.plurals.dishes_found, rows.size());
        String people = Words.count(R.plurals.people, kitchen.request.people);
        view.count.setText(kitchen.request.minutes == ANY_TIME ? Words.get(R.string.found_any_time, found, people)
                : Words.get(R.string.found_in_time, found, people, minutesName(kitchen.request.minutes)));
        Ui.show(view.none, rows.isEmpty());
        list.submit(rows);
    }

    /** Một món trong danh sách, chỉ một dòng chữ xám: thời gian và lý do đáng nấu nhất. */
    static RowItem row(Context c, RecipeEngine.Suggestion s) {
        List<String> soon = new ArrayList<>();
        for (RecipeEngine.Need n : s.needs) if (n.soon) soon.add(Text.lower(n.food.name));
        String minutes = Words.get(R.string.minutes, s.recipe.minutes) + (s.recipe.spicy ? ", " + Words.get(R.string.spicy) : "");
        RowItem row = RowItem.of(s.recipe.name).icon(mainFood(s).icon, false)
                .subtitle(!soon.isEmpty() ? Words.get(R.string.row_soon, minutes, String.join(", ", soon.subList(0, Math.min(2, soon.size()))))
                        : minutes + ", " + (s.liking >= 2 ? Words.get(R.string.liked) : Text.lower(s.recipe.kindName())))
                .click(() -> RecipeActivity.open(c, s.recipe.id));
        if (s.missingCount > 0) return row.tag(Words.get(R.string.missing_count, s.missingCount), Shelf.Status.CHECK);
        for (RecipeEngine.Need n : s.needs) {
            if (n.have == RecipeEngine.Have.CHECK || n.have == RecipeEngine.Have.UNSURE) return row.tag(Words.get(R.string.check_stock), Shelf.Status.CHECK);
        }
        return row.tag(Words.get(R.string.have_all), Shelf.Status.FRESH);
    }

    /** Nguyên liệu lấy làm hình cho món: đồ cần dùng sớm trước, không có thì nguyên liệu đầu tiên. */
    static Food mainFood(RecipeEngine.Suggestion s) {
        for (RecipeEngine.Need n : s.needs) if (n.soon) return n.food;
        return s.needs.get(0).food;
    }

    /** Tóm tắt khẩu vị thành một câu ngắn. */
    static String describe(Kitchen k, String fallback) {
        Taste t = k.taste();
        List<String> parts = new ArrayList<>();
        List<String> allergies = new ArrayList<>();
        for (int i = 0; i < Taste.ALLERGIES.length; i++) {
            if (t.allergies.contains(Taste.ALLERGIES[i])) allergies.add(Text.lower(Words.list(R.array.allergies)[i]));
        }
        if (!allergies.isEmpty()) parts.add(Words.get(R.string.taste_allergic, String.join(", ", allergies)));
        if (t.diet != Taste.ANY) parts.add(Words.list(R.array.diets)[t.diet]);
        if (!t.spicyOk) parts.add(Words.get(R.string.not_spicy));
        List<String> dislikes = new ArrayList<>();
        for (String id : t.dislikes) if (k.catalog.food(id) != null) dislikes.add(Text.lower(k.catalog.food(id).name));
        if (!dislikes.isEmpty()) parts.add(Words.get(R.string.taste_dislikes, String.join(", ", dislikes)));
        if (!t.cuisines.isEmpty()) parts.add(Words.get(R.string.taste_likes, names(t.cuisines, Recipe.CUISINES, R.array.cuisines)));
        if (!t.tools.isEmpty()) parts.add(Words.get(R.string.taste_has, Text.lower(names(t.tools, Taste.TOOLS, R.array.tools))));
        return parts.isEmpty() ? fallback : String.join(". ", parts) + ".";
    }

    /** Đổi các giá trị đã lưu sang tên hiển thị theo ngôn ngữ đang chọn. */
    private static String names(Set<String> chosen, String[] values, int labels) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < values.length; i++) if (chosen.contains(values[i])) out.add(Words.list(labels)[i]);
        return String.join(", ", out);
    }

    private void showFilters() {
        RecipeEngine.Request q = kitchen.request;
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        SheetFiltersBinding f = SheetFiltersBinding.inflate(getLayoutInflater());
        Runnable refresh = () -> {
            renderList();
            f.done.setText(Words.count(R.plurals.show_dishes, list.getItemCount()));
        };
        String[] minutes = new String[MINUTES.length];
        int selected = 3;
        for (int i = 0; i < MINUTES.length; i++) {
            minutes[i] = minutesName(MINUTES[i]);
            if (MINUTES[i] == q.minutes) selected = i;
        }
        Ui.menu(f.minutes, minutes, selected, i -> {
            q.minutes = MINUTES[i];
            refresh.run();
        });
        String[] people = new String[MAX_PEOPLE];
        for (int i = 0; i < MAX_PEOPLE; i++) people[i] = Words.count(R.plurals.people, i + 1);
        Ui.menu(f.people, people, q.people - 1, i -> {
            q.people = i + 1;
            refresh.run();
        });
        int hidden = 0;
        for (Recipe r : kitchen.catalog.recipes()) if (!kitchen.recipes.fits(r, kitchen.taste())) hidden++;
        f.tasteText.setText(describe(kitchen, Words.get(R.string.taste_nothing))
                + (hidden == 0 ? "" : " " + Words.count(R.plurals.dishes_hidden, hidden)));
        f.tasteBox.setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(requireContext(), TasteActivity.class));
        });
        for (Shelf.Group g : kitchen.groups()) {
            Food food = kitchen.catalog.food(g.foodId);
            if (food != null && g.status != Shelf.Status.CHECK) {
                Ui.toggle(f.mustUse, food.name, food.id, q.mustUse, refresh);
            }
        }
        for (int i = 0; i < Recipe.KINDS.length; i++) {
            Ui.toggle(f.kinds, Words.list(R.array.kinds)[i], Recipe.KINDS[i], q.kinds, refresh);
        }
        String[] levels = Words.list(R.array.levels);
        for (int i = 0; i < levels.length; i++) {
            int level = i + 1;
            Ui.chip(f.level, levels[i], q.level == level, on -> {
                if (on) q.level = level;
                else if (q.level == level) q.level = 0;
                refresh.run();
            });
        }
        int[] missing = {0, 1, ANY_MISSING};
        String[] missingNames = Words.list(R.array.missing_options);
        for (int i = 0; i < missing.length; i++) {
            int max = missing[i];
            Ui.chip(f.missing, missingNames[i], q.maxMissing == max, on -> {
                if (!on) return;
                q.maxMissing = max;
                refresh.run();
            });
        }
        boolean usesMore = !q.kinds.isEmpty() || q.level > 0 || q.maxMissing < ANY_MISSING;
        Ui.show(f.moreBox, usesMore);
        Ui.show(f.more, !usesMore);
        f.more.setOnClickListener(v -> {
            Ui.show(f.moreBox, true);
            Ui.show(f.more, false);
        });
        f.done.setOnClickListener(v -> dialog.dismiss());
        f.clear.setOnClickListener(v -> {
            q.clearExtras();
            showCuisines();
            renderList();
            dialog.dismiss();
        });
        refresh.run();
        dialog.setContentView(f.getRoot());
        dialog.getBehavior().setSkipCollapsed(true);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.show();
    }
}
