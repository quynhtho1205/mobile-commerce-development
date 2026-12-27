package vn.edu.uel.fridgemate.model;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/** Khẩu vị của nhà do người dùng tự khai. */
public class Taste {
    /** Nhãn thực phẩm trong foods.json, cùng thứ tự với tên dị ứng trong R.array.allergies. */
    public static final String[] ALLERGIES = {"shellfish", "fish", "milk", "egg", "soy"};
    public static final int ANY = 0, VEGETARIAN = 1, VEGAN = 2, NO_PORK = 3;
    public static final String[] TOOLS = {"Nồi chiên không dầu", "Lò nướng"};

    public final Set<String> allergies = new LinkedHashSet<>();
    public int diet;
    public boolean spicyOk = true;
    public final Set<String> dislikes = new LinkedHashSet<>();
    public final Set<String> cuisines = new LinkedHashSet<>();
    public final Set<String> tools = new LinkedHashSet<>();
    /** Mã các nơi hay mua, rỗng là xem giá ở mọi nơi. */
    public final Set<String> stores = new LinkedHashSet<>();

    public String toJson() {
        try {
            return new JSONObject().put("allergies", new JSONArray(allergies)).put("diet", diet)
                    .put("spicy", spicyOk).put("dislikes", new JSONArray(dislikes))
                    .put("cuisines", new JSONArray(cuisines)).put("tools", new JSONArray(tools))
                    .put("stores", new JSONArray(stores)).toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    public static Taste fromJson(String json) throws JSONException {
        JSONObject j = new JSONObject(json);
        Taste t = new Taste();
        fill(t.allergies, j.optJSONArray("allergies"));
        t.diet = j.optInt("diet");
        t.spicyOk = j.optBoolean("spicy", true);
        fill(t.dislikes, j.optJSONArray("dislikes"));
        fill(t.cuisines, j.optJSONArray("cuisines"));
        fill(t.tools, j.optJSONArray("tools"));
        fill(t.stores, j.optJSONArray("stores"));
        return t;
    }

    private static void fill(Collection<String> out, JSONArray a) {
        for (int i = 0; a != null && i < a.length(); i++) out.add(a.optString(i));
    }

    public Taste copy() {
        Taste t = new Taste();
        t.allergies.addAll(allergies);
        t.diet = diet;
        t.spicyOk = spicyOk;
        t.dislikes.addAll(dislikes);
        t.cuisines.addAll(cuisines);
        t.tools.addAll(tools);
        t.stores.addAll(stores);
        return t;
    }
}
