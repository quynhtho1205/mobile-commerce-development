package vn.edu.uel.fridgemate.model;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Một lần mua của một món. Cùng món mua hai lần thì là hai FoodLot. */
public class FoodLot {
    public static final String ESTIMATED = "est", LABEL = "label", TYPED = "user";
    public static final String LOW = "low";

    public String id = UUID.randomUUID().toString();
    /** Mã thực phẩm trong danh mục, null nếu app chưa biết món này. */
    public String foodId;
    public String name = "";
    public int category = 4;
    public Double qty;
    public String unit = "g";
    /** LOW khi người dùng báo còn ít mà không nhập số. */
    public String level;
    public int place;
    public Long bought;
    public Long expires;
    public String expirySource = ESTIMATED;
    public Long opened;

    public boolean isLow() {
        return LOW.equals(level);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new HashMap<>();
        m.put("food_id", foodId);
        m.put("name", name);
        m.put("category", (long) category);
        m.put("qty", qty);
        m.put("unit", unit);
        m.put("level", level);
        m.put("place", (long) place);
        m.put("bought", bought);
        m.put("expires", expires);
        m.put("expiry_source", expirySource);
        m.put("opened", opened);
        return m;
    }

    public static FoodLot from(String id, Map<String, Object> map) {
        Row r = new Row(map);
        FoodLot l = new FoodLot();
        l.id = id;
        l.foodId = r.text("food_id");
        l.name = r.text("name") == null ? "" : r.text("name");
        l.category = (int) Math.min(4, Math.max(0, r.whole("category", 4)));
        l.qty = r.real("qty");
        l.unit = r.text("unit") == null ? "g" : r.text("unit");
        l.level = r.text("level");
        l.place = (int) Math.min(2, Math.max(0, r.whole("place", 0)));
        l.bought = r.whole("bought");
        l.expires = r.whole("expires");
        l.expirySource = r.text("expiry_source") == null ? ESTIMATED : r.text("expiry_source");
        l.opened = r.whole("opened");
        return l;
    }

    public FoodLot copy() {
        return from(id, toMap());
    }
}
