package vn.edu.uel.fridgemate.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.databinding.FragmentTodayBinding;
import vn.edu.uel.fridgemate.databinding.ViewSoonBinding;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.RecipeEngine;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.model.BuyItem;
import vn.edu.uel.fridgemate.model.Recipe;
import vn.edu.uel.fridgemate.notify.Reminders;

/** Tab Hôm nay: món cần dùng sớm, câu hỏi sau khi nấu, gợi ý và việc cần để ý. */
public class TodayFragment extends BaseFragment {
    private FragmentTodayBinding view;
    private final RowAdapter rest = new RowAdapter();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        view = FragmentTodayBinding.inflate(inflater, parent, false);
        view.rest.setAdapter(rest);
        view.bell.setOnClickListener(v -> startActivity(new Intent(requireContext(), NoticesActivity.class)));
        view.moreDishes.setOnClickListener(v -> host().openTab(R.id.tab_cook));
        view.emptyScan.setOnClickListener(v -> host().scan(false));
        view.emptyManual.setOnClickListener(v -> host().addByHand());
        view.cooked.setOnClickListener(v -> startActivity(new Intent(requireContext(), CookedActivity.class)
                .putExtra(CookedActivity.EXTRA_AUTO, true)));
        view.editUsed.setOnClickListener(v -> startActivity(new Intent(requireContext(), CookedActivity.class)));
        view.notCooked.setOnClickListener(v -> {
            kitchen.setPending(null);
            Reminders.cancelCook(requireContext());
            host().message(Words.get(R.string.stock_kept));
        });
        return view.getRoot();
    }

    @Override
    public void onDestroyView() {
        view = null;
        super.onDestroyView();
    }

    /** Bữa sắp tới tính theo giờ hiện tại. */
    static String nextMeal(LocalTime now) {
        return now.getHour() < 9 ? Recipe.BREAKFAST : now.getHour() < 13 ? Recipe.LUNCH : Recipe.DINNER;
    }

    @Override
    protected void render() {
        List<Shelf.Group> groups = kitchen.groups(), soon = new ArrayList<>();
        List<String> check = new ArrayList<>(), low = new ArrayList<>();
        for (Shelf.Group g : groups) {
            if (g.status == Shelf.Status.SOON) soon.add(g);
            if (g.status == Shelf.Status.CHECK) check.add(g.name);
            if (g.isLow()) low.add(g.name);
        }
        boolean empty = groups.isEmpty();
        view.date.setText(Words.get(R.string.today_date, Dates.full(Dates.today())));
        view.headline.setText(empty ? Words.get(R.string.kitchen_empty)
                : soon.isEmpty() ? Words.get(R.string.nothing_urgent) : Words.count(R.plurals.soon_count, soon.size()));
        Ui.show(view.empty, empty);
        boolean news = Notices.hasNew(requireContext(), kitchen);
        Ui.show(view.bellDot, news);
        view.bell.setContentDescription(Words.get(news ? R.string.notices_new : R.string.notices_title));
        renderSoon(soon);
        renderPending();
        renderSuggestion(empty);
        renderRest(check, low);
    }

    private void renderSoon(List<Shelf.Group> soon) {
        Ui.show(view.soonShelf, !soon.isEmpty());
        view.soonRow.removeAllViews();
        int columns = AdaptiveRow.isLargeText(requireContext()) ? 2 : 3;
        for (Shelf.Group g : soon.subList(0, Math.min(columns, soon.size()))) {
            ViewSoonBinding v = ViewSoonBinding.inflate(getLayoutInflater(), view.soonRow, false);
            ((LinearLayout.LayoutParams) v.getRoot().getLayoutParams()).weight = 1;
            v.left.setText(kitchen.shelf.timeLeft(g.worst, Dates.today()));
            v.name.setText(g.name);
            v.icon.setImageResource(Ui.icon(requireContext(), g.icon));
            v.getRoot().setOnClickListener(x -> ItemActivity.open(requireContext(), g.key));
            view.soonRow.addView(v.getRoot());
        }
    }

    private void renderPending() {
        Ui.show(view.pending, kitchen.pending() != null);
        if (kitchen.pending() != null) {
            view.pendingTitle.setText(Words.get(R.string.ask_cooked,
                    kitchen.catalog.recipe(kitchen.pending().recipeId).name));
        }
    }

    /** Một món hợp nhất cho bữa tới. Đang hỏi món vừa nấu thì chưa gợi ý thêm để màn hình khỏi rối. */
    private void renderSuggestion(boolean empty) {
        RecipeEngine.Request q = new RecipeEngine.Request();
        q.meal = nextMeal(LocalTime.now());
        q.minutes = 60;
        q.people = kitchen.request.people;
        List<RecipeEngine.Suggestion> found = kitchen.recipes.suggest(q, kitchen.taste(), kitchen.ratings(),
                kitchen.lots(), Dates.today());
        boolean show = !empty && kitchen.pending() == null && !found.isEmpty();
        Ui.show(view.suggestTitle, show);
        Ui.show(view.suggestion, show);
        if (!show) return;
        RecipeEngine.Suggestion best = found.get(0);
        view.suggestTitle.setText(Words.get(R.string.cook_for, Words.list(R.array.meals)[Recipe.mealIndex(q.meal)]));
        view.dishIcon.setImageResource(Ui.icon(requireContext(), CookFragment.mainFood(best).icon));
        view.dish.setText(best.recipe.name);
        view.dishMinutes.setText(Words.get(R.string.minutes, best.recipe.minutes)
                + (best.recipe.spicy ? ", " + Words.get(R.string.spicy) : ""));
        view.dishReason.setText(best.reason);
        view.openDish.setOnClickListener(v -> RecipeActivity.open(requireContext(), best.recipe.id));
    }

    private void renderRest(List<String> check, List<String> low) {
        List<RowItem> rows = new ArrayList<>();
        if (!check.isEmpty()) {
            rows.add(RowItem.of(Words.count(R.plurals.check_count, check.size())).subtitle(String.join(", ", check))
                    .tag(Words.get(R.string.view), Shelf.Status.CHECK).click(() -> host().openPantry(PantryFragment.CHECK)));
        }
        if (!low.isEmpty()) {
            rows.add(RowItem.of(Words.count(R.plurals.low_count, low.size())).subtitle(String.join(", ", low))
                    .click(() -> host().openTab(R.id.tab_pantry)));
        }
        List<String> buys = new ArrayList<>();
        for (BuyItem b : kitchen.buys()) if (!b.done) buys.add(kitchen.catalog.label(b.foodId, b.name));
        if (!buys.isEmpty()) {
            rows.add(RowItem.of(Words.count(R.plurals.buy_count, buys.size())).subtitle(String.join(", ", buys))
                    .tag(Words.get(R.string.open), Shelf.Status.FRESH).click(() -> host().openTab(R.id.tab_shop)));
        }
        Ui.show(view.restTitle, !rows.isEmpty());
        rest.submit(rows);
    }
}
