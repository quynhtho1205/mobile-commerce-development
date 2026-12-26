package vn.edu.uel.fridgemate.model;

import java.util.Map;

/** Đọc giá trị từ một dòng dữ liệu, dùng chung cho SQLite và Firestore. */
public final class Row {
    private final Map<String, Object> map;

    public Row(Map<String, Object> map) {
        this.map = map;
    }

    public String text(String key) {
        Object v = map.get(key);
        return v == null ? null : v.toString();
    }

    public Double real(String key) {
        Object v = map.get(key);
        return v instanceof Number ? ((Number) v).doubleValue() : null;
    }

    public Long whole(String key) {
        Object v = map.get(key);
        return v instanceof Number ? ((Number) v).longValue() : null;
    }

    public long whole(String key, long fallback) {
        Long v = whole(key);
        return v == null ? fallback : v;
    }
}
