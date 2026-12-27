package vn.edu.uel.fridgemate.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Catalog;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.FoodLot;

/** Ước tính hạn dùng và xếp trạng thái cho đồ trong bếp. */
public final class Shelf {
    /** Thứ tự khai báo cũng là thứ tự hiển thị. */
    public enum Status {
        SOON(R.string.status_soon), CHECK(R.string.status_check), FRESH(R.string.status_fresh);

        private final int label;

        Status(int label) {
            this.label = label;
        }

        public String label() {
            return Words.get(label);
        }
    }

    /** Các lần mua của cùng một món, hiển thị gộp thành một dòng. */
    public static class Group {
        public String key;
        public String name;
        public String icon;
        public String foodId;
        /** Phần cũ nhất đứng trước. */
        public final List<FoodLot> lots = new ArrayList<>();
        /** Lần mua đáng chú ý nhất, quyết định trạng thái của cả nhóm. */
        public FoodLot worst;
        public Status status;

        public boolean isLow() {
            for (FoodLot l : lots) if (!l.isLow()) return false;
            return true;
        }
    }

    public static final Comparator<FoodLot> OLDEST_FIRST =
            Comparator.comparingLong(l -> l.expires == null ? Long.MAX_VALUE : l.expires);

    private static final int[] DEFAULT_DAYS = {2, 4, 7, 180, 5};
    private static final int DEFAULT_FREEZER_DAYS = 90;

    private final Catalog catalog;

    public Shelf(Catalog catalog) {
        this.catalog = catalog;
    }

    /** Số ngày bảo quản thông thường của món ở nơi đang cất. */
    public int shelfDays(FoodLot lot) {
        Food f = catalog.food(lot.foodId);
        if (f != null && f.days[lot.place] > 0) return f.days[lot.place];
        if (lot.place == Food.FREEZER) return DEFAULT_FREEZER_DAYS;
        if (f != null) return f.days[Food.FRIDGE];
        Catalog.Guess g = catalog.guess(lot.name);
        return g != null && g.food == null && g.days > 0 ? g.days : DEFAULT_DAYS[lot.category];
    }

    /** Tính lại hạn từ ngày mua. Không đụng tới hạn trên nhãn hoặc do người dùng nhập. */
    public void estimate(FoodLot lot) {
        if (!FoodLot.ESTIMATED.equals(lot.expirySource)) return;
        lot.expires = lot.bought == null ? null : lot.bought + shelfDays(lot);
    }

    public Status status(FoodLot lot, long today) {
        int days = shelfDays(lot);
        if (lot.expires == null) return days > 30 ? Status.FRESH : Status.CHECK;
        long left = lot.expires - today;
        if (left < 0) return Status.CHECK;
        int warnAt = days <= 4 ? 1 : days <= 10 ? 2 : 3;
        return left <= warnAt ? Status.SOON : Status.FRESH;
    }

    public String timeLeft(FoodLot lot, long today) {
        if (lot.expires == null) return shelfDays(lot) > 30 ? Words.get(R.string.no_expiry) : Words.get(R.string.no_purchase_date);
        long left = lot.expires - today;
        return left < 0 ? Words.count(R.plurals.days_over, (int) -left)
                : left == 0 ? Words.get(R.string.today) : Words.count(R.plurals.days_left, (int) left);
    }

    public static String sourceName(FoodLot lot) {
        return FoodLot.LABEL.equals(lot.expirySource) ? Words.get(R.string.source_label)
                : FoodLot.TYPED.equals(lot.expirySource) ? Words.get(R.string.source_typed) : Words.get(R.string.source_estimated);
    }

    /** Khóa gộp: theo món đã biết, món lạ thì theo tên. */
    public String key(FoodLot lot) {
        return catalog.isStandardName(lot.foodId, lot.name) ? lot.foodId : Text.plain(lot.name);
    }

    public List<Group> groups(List<FoodLot> lots, long today) {
        Map<String, Group> map = new LinkedHashMap<>();
        for (FoodLot l : lots) {
            String k = key(l);
            Group g = map.get(k);
            if (g == null) {
                g = new Group();
                g.key = k;
                map.put(k, g);
            }
            g.lots.add(l);
        }
        List<Group> out = new ArrayList<>(map.values());
        for (Group g : out) {
            g.lots.sort(OLDEST_FIRST);
            for (FoodLot l : g.lots) {
                Status s = status(l, today);
                if (g.worst == null || urgency(s) < urgency(g.status)) {
                    g.worst = l;
                    g.status = s;
                }
            }
            FoodLot first = g.lots.get(0);
            g.name = catalog.label(first.foodId, first.name);
            g.foodId = first.foodId;
            g.icon = catalog.iconFor(first.name, first.category);
        }
        out.sort(Comparator.comparing((Group g) -> g.status)
                .thenComparing(g -> g.worst, OLDEST_FIRST));
        return out;
    }

    /** Một phần cần kiểm tra thì cả nhóm phải báo cần kiểm tra, dù phần khác còn tốt. */
    private static int urgency(Status s) {
        return s == Status.CHECK ? 0 : s == Status.SOON ? 1 : 2;
    }

    /** Mọi phần đều có số lượng và không phần nào sắp hết. */
    public static boolean knowsAmount(List<FoodLot> lots) {
        for (FoodLot l : lots) if (l.qty == null || l.isLow()) return false;
        return true;
    }

    /** Tổng lượng của nhiều lần mua, ví dụ "500 g + 1 gói + còn ít". */
    public static String totalAmount(List<FoodLot> lots) {
        Map<String, Double> sums = new LinkedHashMap<>();
        String unsure = null;
        for (FoodLot l : lots) {
            if (l.isLow()) unsure = Words.get(R.string.amount_low);
            else if (l.qty == null) unsure = unsure == null ? Words.get(R.string.amount_unknown) : unsure;
            else sums.merge(l.unit, l.qty, Double::sum);
        }
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, Double> e : sums.entrySet()) parts.add(Text.amount(e.getValue(), e.getKey()));
        if (unsure != null) parts.add(unsure);
        return String.join(" + ", parts);
    }
}
