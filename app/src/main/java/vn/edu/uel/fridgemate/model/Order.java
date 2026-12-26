package vn.edu.uel.fridgemate.model;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Đơn đặt mua mô phỏng. Không có thanh toán thật. */
public class Order {
    public static final String PLACED = "placed", STORED = "stored", CANCELLED = "cancelled";

    public static class Line {
        public String foodId;
        public String name;
        public double qty;
        public String unit;
        public int packs;
        public long price;
    }

    public String id = UUID.randomUUID().toString();
    public String storeName = "";
    public String address = "";
    public String slot = "";
    public long fee;
    public long placed = System.currentTimeMillis();
    public String status = PLACED;
    public final List<Line> lines = new ArrayList<>();

    public long total() {
        long sum = fee;
        for (Line l : lines) sum += l.price;
        return sum;
    }

    public Map<String, Object> toMap() {
        JSONArray a = new JSONArray();
        try {
            for (Line l : lines) {
                a.put(new JSONObject().put("food", l.foodId).put("name", l.name).put("qty", l.qty)
                        .put("unit", l.unit).put("packs", l.packs).put("price", l.price));
            }
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        Map<String, Object> m = new HashMap<>();
        m.put("store", storeName);
        m.put("address", address);
        m.put("slot", slot);
        m.put("fee", fee);
        m.put("placed", placed);
        m.put("status", status);
        m.put("lines", a.toString());
        return m;
    }

    public static Order from(String id, Map<String, Object> map) {
        Row r = new Row(map);
        Order o = new Order();
        o.id = id;
        o.storeName = r.text("store");
        o.address = r.text("address");
        o.slot = r.text("slot");
        o.fee = r.whole("fee", 0);
        o.placed = r.whole("placed", 0);
        o.status = r.text("status");
        try {
            JSONArray a = new JSONArray(r.text("lines") == null ? "[]" : r.text("lines"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject j = a.getJSONObject(i);
                Line l = new Line();
                l.foodId = j.optString("food", null);
                l.name = j.getString("name");
                l.qty = j.getDouble("qty");
                l.unit = j.getString("unit");
                l.packs = j.getInt("packs");
                l.price = j.getLong("price");
                o.lines.add(l);
            }
        } catch (JSONException e) {
            o.lines.clear();
        }
        return o;
    }
}
