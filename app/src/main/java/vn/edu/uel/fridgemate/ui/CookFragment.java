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

import vn.edu.uel.fridgemate.data.Kitchen;
import vn.edu.uel.fridgemate.databinding.FragmentCookBinding;
import vn.edu.uel.fridgemate.databinding.SheetFiltersBinding;
import vn.edu.uel.fridgemate.logic.RecipeEngine;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.Recipe;
import vn.edu.uel.fridgemate.model.Taste;

/** Tab Nấu gì: chọn điều kiện cho bữa ăn rồi xem món gợi ý. */
public class CookFragment extends BaseFragment {
    static final int ANY_TIME = 999;
    private static final int[] MINUTES = {10, 15, 20, 30, 45, 60, ANY_TIME};
    private static final int MAX_PEOPLE = 10;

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
            Ui.chip(view.meals, "Bữa " + Recipe.mealName(meal), meal.equals(q.meal), on -> {
                if (!on) return;
                q.meal = meal;
                renderList();
            });
        }
        String[] minutes = new String[MINUTES.length];
        int selected = 3;
        for (int i = 0; i < MINUTES.length; i++) {
            minutes[i] = minutesName(MINUTES[i]);
            if (MINUTES[i] == q.minutes) selected = i;
        }
        Ui.menu(view.minutes, minutes, selected, i -> {
            q.minutes = MINUTES[i];
            renderList();
        });
        String[] people = new String[MAX_PEOPLE];
        for (int i = 0; i < MAX_PEOPLE; i++) people[i] = (i + 1) + " người";
        Ui.menu(view.people, people, q.people - 1, i -> {
            q.people = i + 1;
            renderList();
        });
        view.search.setText(q.query);
        Ui.onText(view.search, s -> {
            q.query = s;
            renderList();
        });
        view.tasteBox.setOnClickListener(v -> startActivity(new Intent(requireContext(), TasteActivity.class)));
        view.more.setOnClickListener(v -> showFilters());
        view.clear.setOnClickListener(v -> {
            q.clearExtras();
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
        view.tasteText.setText(describe(kitchen, "Chưa khai. Bấm để app tự loại món không hợp."));
        view.people.setText(kitchen.request.people + " người", false);
        view.minutes.setText(minutesName(kitchen.request.minutes), false);
        renderList();
    }

    private static String minutesName(int minutes) {
        return minutes == ANY_TIME ? "Tùy ý" : minutes + " phút";
    }

    private void renderList() {
        if (view == null) return;
        int extra = kitchen.request.extraCount();
        view.more.setText(extra == 0 ? "Thêm điều kiện" : "Thêm điều kiện (" + extra + " đang chọn)");
        List<RowItem> rows = new ArrayList<>();
        for (RecipeEngine.Suggestion s : kitchen.suggest()) rows.add(row(requireContext(), s));
        int hidden = 0;
        for (Recipe r : kitchen.catalog.recipes()) if (!kitchen.recipes.fits(r, kitchen.taste())) hidden++;
        view.count.setText(rows.size() + " món hợp, món dùng đồ sắp hết hạn xếp trước."
                + (hidden == 0 ? "" : " Đã ẩn " + hidden + " món không hợp khẩu vị hoặc thiếu dụng cụ."));
        Ui.show(view.none, rows.isEmpty());
        list.submit(rows);
    }

    static RowItem row(Context c, RecipeEngine.Suggestion s) {
        Food main = s.needs.get(0).food;
        for (RecipeEngine.Need n : s.needs) {
            if (n.soon) {
                main = n.food;
                break;
            }
        }
        RowItem row = RowItem.of(s.recipe.name).icon(main.icon, false)
                .subtitle(s.recipe.minutes + " phút, " + Text.lower(s.recipe.kind) + (s.recipe.spicy ? ", cay" : "")
                        + (s.liking >= 2 ? ", nhà mình thích" : ""))
                .note(s.reason)
                .click(() -> RecipeActivity.open(c, s.recipe.id));
        if (s.missingCount > 0) return row.tag("Thiếu " + s.missingCount, Shelf.Status.CHECK);
        for (RecipeEngine.Need n : s.needs) {
            if (n.have == RecipeEngine.Have.CHECK || n.have == RecipeEngine.Have.UNSURE) return row.tag("Xem lại đồ", Shelf.Status.CHECK);
        }
        return row.tag("Đủ đồ", Shelf.Status.FRESH);
    }

    /** Tóm tắt khẩu vị thành một câu ngắn. */
    static String describe(Kitchen k, String fallback) {
        Taste t = k.taste();
        List<String> parts = new ArrayList<>();
        List<String> allergies = new ArrayList<>();
        for (String[] a : Taste.ALLERGIES) if (t.allergies.contains(a[1])) allergies.add(Text.lower(a[0]));
        if (!allergies.isEmpty()) parts.add("Dị ứng " + String.join(", ", allergies));
        if (t.diet != Taste.ANY) parts.add(Taste.DIETS[t.diet]);
        if (!t.spicyOk) parts.add("Không ăn cay");
        List<String> dislikes = new ArrayList<>();
        for (String id : t.dislikes) if (k.catalog.food(id) != null) dislikes.add(Text.lower(k.catalog.food(id).name));
        if (!dislikes.isEmpty()) parts.add("Không thích " + String.join(", ", dislikes));
        if (!t.cuisines.isEmpty()) parts.add("Thích món " + String.join(", ", t.cuisines));
        if (!t.tools.isEmpty()) parts.add("Có " + Text.lower(String.join(", ", t.tools)));
        return parts.isEmpty() ? fallback : String.join(". ", parts) + ".";
    }

    private void showFilters() {
        RecipeEngine.Request q = kitchen.request;
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        SheetFiltersBinding f = SheetFiltersBinding.inflate(getLayoutInflater());
        Runnable refresh = () -> {
            renderList();
            f.done.setText("Xem " + list.getItemCount() + " món");
        };
        for (Shelf.Group g : kitchen.groups()) {
            Food food = kitchen.catalog.food(g.foodId);
            if (food != null && g.status != Shelf.Status.CHECK) {
                Ui.toggle(f.mustUse, food.name, food.id, q.mustUse, refresh);
            }
        }
        for (String kind : Recipe.KINDS) Ui.toggle(f.kinds, kind, kind, q.kinds, refresh);
        for (String cuisine : Recipe.CUISINES) {
            Ui.chip(f.cuisine, cuisine, cuisine.equals(q.cuisine), on -> {
                if (on) q.cuisine = cuisine;
                else if (cuisine.equals(q.cuisine)) q.cuisine = null;
                refresh.run();
            });
        }
        String[] levels = {"Dễ", "Cầu kỳ hơn"};
        for (int i = 0; i < levels.length; i++) {
            int level = i + 1;
            Ui.chip(f.level, levels[i], q.level == level, on -> {
                if (on) q.level = level;
                else if (q.level == level) q.level = 0;
                refresh.run();
            });
        }
        int[] missing = {0, 1, 99};
        String[] missingNames = {"Chỉ dùng đồ có sẵn", "Thiếu tối đa 1", "Thiếu cũng được"};
        for (int i = 0; i < missing.length; i++) {
            int max = missing[i];
            Ui.chip(f.missing, missingNames[i], q.maxMissing == max, on -> {
                if (!on) return;
                q.maxMissing = max;
                refresh.run();
            });
        }
        f.done.setOnClickListener(v -> dialog.dismiss());
        f.clear.setOnClickListener(v -> {
            q.clearExtras();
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
