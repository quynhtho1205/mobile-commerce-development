package vn.edu.uel.fridgemate.ui;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.List;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.databinding.FragmentPantryBinding;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.FoodLot;

/** Tab Tủ bếp: hình ba ngăn tủ và danh sách lọc được. */
public class PantryFragment extends BaseFragment {
    /** Vị trí của chip lọc: 0 là tất cả, 1 đến 3 là nơi cất, 4 là cần kiểm tra. */
    static final int ALL = 0, CHECK = 4;
    private static final int COLUMNS = 6;

    private FragmentPantryBinding view;
    private final RowAdapter list = new RowAdapter();
    private int filter = ALL;
    private int category = -1;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        view = FragmentPantryBinding.inflate(inflater, parent, false);
        view.list.setAdapter(list);
        String[] filters = Words.list(R.array.pantry_filters);
        for (int i = 0; i < filters.length; i++) {
            int f = i;
            Ui.chip(view.places, filters[i], i == filter, on -> {
                if (!on) return;
                filter = f;
                renderList();
            });
        }
        String[] names = Words.list(R.array.categories);
        String[] categories = new String[names.length + 1];
        categories[0] = Words.get(R.string.all_categories);
        System.arraycopy(names, 0, categories, 1, names.length);
        Ui.menu(view.category, categories, category + 1, i -> {
            category = i - 1;
            renderList();
        });
        Ui.onText(view.search, s -> renderList());
        return view.getRoot();
    }

    @Override
    public void onDestroyView() {
        view = null;
        super.onDestroyView();
    }

    void filterBy(int position) {
        view.search.setText("");
        category = -1;
        view.category.setText(Words.get(R.string.all_categories), false);
        ((Chip) view.places.getChildAt(position)).setChecked(true);
    }

    @Override
    protected void render() {
        if (isHidden()) return;
        List<Shelf.Group> groups = kitchen.groups();
        Ui.show(view.empty, groups.isEmpty());
        view.fridge.removeAllViews();
        addSection(groups, Food.FRIDGE, R.color.fridge, R.color.shelf);
        addSection(groups, Food.FREEZER, R.color.freezer, R.color.shelf);
        addSection(groups, Food.DRY, R.color.dry, R.color.shelf_dry);
        kitchen.justStored.clear();
        renderList();
    }

    private void addSection(List<Shelf.Group> groups, int place, int background, int shelfColor) {
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(requireContext().getColor(background));
        box.setPadding(dp(8), dp(8), dp(8), dp(8));
        box.setClipChildren(false);
        TextView name = new TextView(requireContext(), null, 0, R.style.Small);
        name.setText(Words.list(R.array.places)[place]);
        name.setPadding(dp(4), 0, 0, dp(2));
        box.addView(name);

        GridLayout grid = null;
        int count = 0;
        for (Shelf.Group g : groups) {
            if (!isIn(g, place)) continue;
            if (count++ % COLUMNS == 0) {
                if (grid != null) box.addView(line(shelfColor));
                grid = new GridLayout(requireContext());
                grid.setColumnCount(COLUMNS);
                box.addView(grid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));
            }
            grid.addView(food(g), cell());
        }
        if (grid == null) box.addView(new View(requireContext()), new LinearLayout.LayoutParams(1, dp(28)));
        else for (; count % COLUMNS != 0; count++) grid.addView(new View(requireContext()), cell());
        box.addView(line(shelfColor));
        view.fridge.addView(box);
    }

    private View food(Shelf.Group g) {
        ImageView v = new ImageView(requireContext());
        v.setImageResource(Ui.icon(requireContext(), g.icon));
        v.setImageAlpha(g.isLow() ? 110 : 255);
        v.setPadding(dp(3), dp(6), dp(3), 0);
        v.setContentDescription(g.name + ", " + Text.lower(g.status.label()));
        v.setOnClickListener(x -> ItemActivity.open(requireContext(), g.key));
        if (kitchen.justStored.contains(g.key)) {
            Animation drop = AnimationUtils.loadAnimation(requireContext(), R.anim.drop);
            v.startAnimation(drop);
        }
        return v;
    }

    private GridLayout.LayoutParams cell() {
        GridLayout.LayoutParams p = new GridLayout.LayoutParams(GridLayout.spec(0),
                GridLayout.spec(GridLayout.UNDEFINED, 1f));
        p.width = 0;
        p.height = dp(52);
        p.setGravity(Gravity.FILL_HORIZONTAL);
        return p;
    }

    private View line(int color) {
        View v = new View(requireContext());
        v.setBackgroundColor(requireContext().getColor(color));
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(4)));
        return v;
    }

    private int dp(int n) {
        return Math.round(n * getResources().getDisplayMetrics().density);
    }

    private static boolean isIn(Shelf.Group g, int place) {
        for (FoodLot l : g.lots) if (l.place == place) return true;
        return false;
    }

    private void renderList() {
        if (view == null) return;
        String query = Text.plain(String.valueOf(view.search.getText()));
        List<RowItem> rows = new ArrayList<>();
        List<Shelf.Group> groups = kitchen.groups();
        Shelf.Status last = null;
        for (Shelf.Group g : groups) {
            if (!matches(g, query)) continue;
            if (g.status != last) rows.add(RowItem.header(g.status.label()));
            last = g.status;
            String lots = g.lots.size() > 1 ? ", " + Words.count(R.plurals.lots, g.lots.size()) : "";
            boolean estimated = g.worst.expires != null && FoodLot.ESTIMATED.equals(g.worst.expirySource);
            rows.add(RowItem.of(g.name).icon(g.icon, g.isLow())
                    .subtitle(Text.capital(Shelf.totalAmount(g.lots)) + lots + (estimated ? "\n" + Words.get(R.string.estimated_date) : ""))
                    .tag(kitchen.shelf.timeLeft(g.worst, Dates.today()), g.status)
                    .click(() -> ItemActivity.open(requireContext(), g.key)));
        }
        list.submit(rows);
        Ui.show(view.noMatch, rows.isEmpty() && !groups.isEmpty());
    }

    private boolean matches(Shelf.Group g, String query) {
        if (category >= 0 && g.lots.get(0).category != category) return false;
        if (!Text.plain(g.name).contains(query)) return false;
        if (filter == ALL) return true;
        if (filter == CHECK) return g.status == Shelf.Status.CHECK;
        return isIn(g, filter - 1);
    }
}
