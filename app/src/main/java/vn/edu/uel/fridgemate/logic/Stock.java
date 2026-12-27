package vn.edu.uel.fridgemate.logic;

import java.util.ArrayList;
import java.util.List;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.FoodLot;

/** Trừ kho sau khi nấu, dùng phần cũ trước. */
public final class Stock {
    public static class Used {
        public Food food;
        public double qty;
        public String unit;

        public Used(Food food, double qty, String unit) {
            this.food = food;
            this.qty = qty;
            this.unit = unit;
        }
    }

    public static class Result {
        public final List<FoodLot> changed = new ArrayList<>();
        public final List<FoodLot> finished = new ArrayList<>();
        public final List<String> messages = new ArrayList<>();
        /** Món không trừ hết được vì lệch đơn vị hoặc chưa rõ lượng, cần hỏi còn nhiều hay ít. */
        public final List<Food> ask = new ArrayList<>();
    }

    private Stock() { }

    public static Result use(List<FoodLot> lots, List<Used> used) {
        Result out = new Result();
        for (Used u : used) {
            if (u.qty <= 0) continue;
            List<FoodLot> mine = new ArrayList<>();
            for (FoodLot l : lots) if (u.food.id.equals(l.foodId)) mine.add(l);
            if (mine.isEmpty()) continue;
            mine.sort(Shelf.OLDEST_FIRST);
            double rest = u.qty;
            boolean unsure = false;
            List<FoodLot> remaining = new ArrayList<>();
            for (FoodLot l : mine) {
                if (l.qty == null || l.isLow() || !l.unit.equals(u.unit)) {
                    unsure = true;
                    remaining.add(l);
                    continue;
                }
                double take = Math.min(l.qty, rest);
                if (take > 0) {
                    rest -= take;
                    l.qty = Math.round((l.qty - take) * 100) / 100.0;
                    if (l.qty > 0) out.changed.add(l);
                    else out.finished.add(l);
                }
                if (l.qty > 0) remaining.add(l);
            }
            if (rest > 0.001 && unsure) out.ask.add(u.food);
            if (rest < u.qty) {
                out.messages.add(remaining.isEmpty()
                        ? Words.get(R.string.used_all, u.food.name, Text.amount(u.qty - rest, u.unit))
                        : Words.get(R.string.used_some, u.food.name, Text.amount(u.qty - rest, u.unit), Shelf.totalAmount(remaining)));
            }
        }
        return out;
    }
}
