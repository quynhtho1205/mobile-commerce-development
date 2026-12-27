package vn.edu.uel.fridgemate.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import vn.edu.uel.fridgemate.data.Catalog;
import vn.edu.uel.fridgemate.model.BuyItem;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.Store;

/** Tính tiền danh sách mua ở từng cửa hàng. */
public final class PriceBook {
    public static class Line {
        public BuyItem item;
        /** Số phần phải mua, 0 nếu nơi này không có giá cho món. */
        public int packs;
        public double packQty;
        public long price;
    }

    public static class Quote {
        public Store store;
        public double km;
        public final List<Line> lines = new ArrayList<>();
        public int available;
        /** Tổng tiền các món có bán, chưa gồm phí giao. */
        public long sum;
    }

    private final Catalog catalog;

    public PriceBook(Catalog catalog) {
        this.catalog = catalog;
    }

    public Quote quote(Store store, List<BuyItem> items, double lat, double lng) {
        Quote q = new Quote();
        q.store = store;
        q.km = distanceKm(lat, lng, store.lat, store.lng);
        for (BuyItem b : items) {
            Line l = new Line();
            l.item = b;
            Food f = catalog.food(b.foodId);
            Store.Price p = f == null ? null : store.prices.get(f.id);
            if (p != null && (b.qty == null || b.unit.equals(f.unit))) {
                l.packs = b.qty == null ? 1 : (int) Math.max(1, Math.ceil(b.qty / p.qty - 0.0001));
                l.packQty = p.qty;
                l.price = l.packs * p.price;
                q.available++;
                q.sum += l.price;
            }
            q.lines.add(l);
        }
        return q;
    }

    /** Xếp theo gần nhất, hoặc theo nơi đủ món nhất rồi tới rẻ nhất. Bỏ nơi không bán món nào. only rỗng là xét mọi nơi. */
    public List<Quote> compare(List<BuyItem> items, double lat, double lng, boolean nearest, Set<String> only) {
        List<Quote> out = new ArrayList<>();
        for (Store s : catalog.stores()) {
            if (!only.isEmpty() && !only.contains(s.id)) continue;
            Quote q = quote(s, items, lat, lng);
            if (q.available > 0) out.add(q);
        }
        out.sort(nearest ? Comparator.comparingDouble((Quote q) -> q.km)
                : Comparator.comparingInt((Quote q) -> -q.available).thenComparingLong(q -> q.sum));
        return out;
    }

    public static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1), dLng = Math.toRadians(lng2 - lng1);
        double a = Math.pow(Math.sin(dLat / 2), 2) + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLng / 2), 2);
        return 6371 * 2 * Math.asin(Math.sqrt(a));
    }
}
