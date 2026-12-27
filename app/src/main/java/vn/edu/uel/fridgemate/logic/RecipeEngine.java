package vn.edu.uel.fridgemate.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Catalog;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.FoodLot;
import vn.edu.uel.fridgemate.model.Recipe;
import vn.edu.uel.fridgemate.model.Taste;

/**
 * Chọn món theo quy tắc:
 * 1. loại món không hợp yêu cầu ăn uống, sai bữa hoặc quá thời gian,
 * 2. ưu tiên món dùng được nhiều đồ cần dùng sớm,
 * 3. rồi tới món thiếu ít nguyên liệu, rồi tới sở thích.
 */
public final class RecipeEngine {
    public static class Request {
        public String meal = Recipe.DINNER;
        public int minutes = 30;
        public int people = 2;
        public String query = "";
        public final Set<String> mustUse = new LinkedHashSet<>();
        public final Set<String> kinds = new LinkedHashSet<>();
        public String cuisine;
        /** 0 là không lọc theo độ khó. */
        public int level;
        public int maxMissing = 99;

        public int extraCount() {
            return mustUse.size() + kinds.size() + (cuisine == null ? 0 : 1)
                    + (level == 0 ? 0 : 1) + (maxMissing < 99 ? 1 : 0);
        }

        public void clearExtras() {
            mustUse.clear();
            kinds.clear();
            cuisine = null;
            level = 0;
            maxMissing = 99;
        }
    }

    public enum Have { ENOUGH, NONE, PARTLY, UNSURE, CHECK }

    public static class Need {
        public Food food;
        public double qty;
        public String unit;
        public Have have;
        /** Lượng còn thiếu, 0 nếu không cần mua. */
        public double lacking;
        public boolean soon;
    }

    public static class Suggestion {
        public Recipe recipe;
        public List<Need> needs;
        public int soonCount;
        public int missingCount;
        public long mostUrgent = Long.MAX_VALUE;
        public int liking;
        public boolean disliked;
        public String reason;
    }

    private final Catalog catalog;
    private final Shelf shelf;

    public RecipeEngine(Catalog catalog, Shelf shelf) {
        this.catalog = catalog;
        this.shelf = shelf;
    }

    /** Món có hợp khẩu vị và dụng cụ của nhà không. */
    public boolean fits(Recipe r, Taste taste) {
        if (taste.allergies.contains("fish") && r.fishSauce) return false;
        if (!taste.spicyOk && r.spicy) return false;
        if (!r.tool.isEmpty() && !taste.tools.contains(r.tool)) return false;
        boolean meatless = !r.fishSauce, noEggMilk = true, noPork = true;
        for (Recipe.Part p : r.parts) {
            Food f = catalog.food(p.foodId);
            if (taste.dislikes.contains(f.id)) return false;
            for (String tag : f.tags) {
                if (taste.allergies.contains(tag)) return false;
                if (tag.equals("meat") || tag.equals("fish") || tag.equals("shellfish")) meatless = false;
                if (tag.equals("egg") || tag.equals("milk")) noEggMilk = false;
                if (tag.equals("pork")) noPork = false;
            }
        }
        switch (taste.diet) {
            case Taste.VEGETARIAN: return meatless;
            case Taste.VEGAN: return meatless && noEggMilk;
            case Taste.NO_PORK: return noPork;
            default: return true;
        }
    }

    /** So lượng công thức cần với đồ đang có. */
    public List<Need> needs(Recipe r, int people, List<FoodLot> lots, long today) {
        List<Need> out = new ArrayList<>();
        for (Recipe.Part p : r.parts) {
            Need n = new Need();
            n.food = catalog.food(p.foodId);
            n.qty = Math.round(p.qty * people * 100) / 100.0;
            n.unit = p.unit;
            int all = 0, good = 0, measured = 0;
            double sum = 0;
            for (FoodLot l : lots) {
                if (!p.foodId.equals(l.foodId)) continue;
                all++;
                Shelf.Status s = shelf.status(l, today);
                if (s == Shelf.Status.CHECK) continue;
                good++;
                if (s == Shelf.Status.SOON) n.soon = true;
                if (l.qty != null && !l.isLow() && l.unit.equals(p.unit)) {
                    measured++;
                    sum += l.qty;
                }
            }
            if (all == 0) n.have = Have.NONE;
            else if (good == 0) n.have = Have.CHECK;
            else if (sum >= n.qty - 0.001) n.have = Have.ENOUGH;
            else if (good > measured) n.have = Have.UNSURE;
            else n.have = Have.PARTLY;
            if (n.have == Have.NONE) n.lacking = n.qty;
            if (n.have == Have.PARTLY) n.lacking = Math.round((n.qty - sum) * 100) / 100.0;
            out.add(n);
        }
        return out;
    }

    public List<Suggestion> suggest(Request q, Taste taste, Map<String, Integer> ratings,
                                    List<FoodLot> lots, long today) {
        List<Suggestion> out = new ArrayList<>();
        String query = Text.plain(q.query);
        for (Recipe r : catalog.recipes()) {
            if (!fits(r, taste) || !r.meals.contains(q.meal) || r.minutes > q.minutes) continue;
            if (!q.kinds.isEmpty() && !q.kinds.contains(r.kind)) continue;
            if (q.cuisine != null && !q.cuisine.equals(r.cuisine)) continue;
            if (q.level != 0 && q.level != r.level) continue;
            if (!usesAll(r, q.mustUse) || !matches(r, query)) continue;
            Suggestion s = new Suggestion();
            s.recipe = r;
            s.needs = needs(r, q.people, lots, today);
            for (Need n : s.needs) {
                if (n.lacking > 0) s.missingCount++;
                if (!n.soon) continue;
                s.soonCount++;
                for (FoodLot l : lots) {
                    if (n.food.id.equals(l.foodId) && shelf.status(l, today) == Shelf.Status.SOON) {
                        s.mostUrgent = Math.min(s.mostUrgent, l.expires - today);
                    }
                }
            }
            if (s.missingCount > q.maxMissing) continue;
            Integer rating = ratings.get(r.id);
            s.disliked = rating != null && rating < 0;
            s.liking = (rating == null ? 0 : rating * 2) + (taste.cuisines.contains(r.cuisine) ? 1 : 0);
            s.reason = reason(s);
            out.add(s);
        }
        out.sort(Comparator.comparing((Suggestion s) -> s.disliked)
                .thenComparing(s -> -s.soonCount)
                .thenComparing(s -> s.missingCount)
                .thenComparing(s -> s.mostUrgent)
                .thenComparing(s -> -s.liking));
        return out;
    }

    private static boolean usesAll(Recipe r, Set<String> foods) {
        int found = 0;
        for (Recipe.Part p : r.parts) if (foods.contains(p.foodId)) found++;
        return found == foods.size();
    }

    private boolean matches(Recipe r, String query) {
        if (query.isEmpty() || Text.plain(r.name).contains(query)) return true;
        for (Recipe.Part p : r.parts) {
            if (Text.plain(catalog.food(p.foodId).name).contains(query)) return true;
        }
        return false;
    }

    private static String reason(Suggestion s) {
        // Món có một phần thì nói là chưa đủ lượng, không gọi là thiếu, kẻo trái với ý "dùng được" ở trước.
        List<String> soon = new ArrayList<>(), partly = new ArrayList<>(), missing = new ArrayList<>();
        boolean check = false;
        for (Need n : s.needs) {
            String name = Text.lower(n.food.name);
            if (n.soon) soon.add(name);
            if (n.have == Have.PARTLY) partly.add(name);
            if (n.have == Have.NONE) missing.add(name);
            if (n.have == Have.CHECK) check = true;
        }
        String start = !soon.isEmpty() ? Words.get(R.string.reason_soon, String.join(", ", soon))
                : missing.size() == s.needs.size() ? Words.get(R.string.reason_fits)
                : Words.get(R.string.reason_stock);
        if (!partly.isEmpty()) start = Words.get(R.string.reason_partly, start, String.join(", ", partly));
        if (!missing.isEmpty()) return Words.get(R.string.reason_missing, start, String.join(", ", missing));
        return check ? Words.get(R.string.reason_check, start) : start + ".";
    }
}
