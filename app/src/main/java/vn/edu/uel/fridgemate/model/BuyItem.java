package vn.edu.uel.fridgemate.model;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Một dòng trong danh sách mua. */
public class BuyItem {
    public String id = UUID.randomUUID().toString();
    public String foodId;
    public String name = "";
    public Double qty;
    public String unit = "g";
    public boolean done;
    /** Thời điểm thêm, dùng để giữ thứ tự danh sách. */
    public long added = System.currentTimeMillis();

    public Map<String, Object> toMap() {
        Map<String, Object> m = new HashMap<>();
        m.put("food_id", foodId);
        m.put("name", name);
        m.put("qty", qty);
        m.put("unit", unit);
        m.put("done", done ? 1L : 0L);
        m.put("added", added);
        return m;
    }

    public static BuyItem from(String id, Map<String, Object> map) {
        Row r = new Row(map);
        BuyItem b = new BuyItem();
        b.id = id;
        b.foodId = r.text("food_id");
        b.name = r.text("name") == null ? "" : r.text("name");
        b.qty = r.real("qty");
        b.unit = r.text("unit") == null ? "g" : r.text("unit");
        b.done = r.whole("done", 0) == 1;
        b.added = r.whole("added", 0);
        return b;
    }
}
