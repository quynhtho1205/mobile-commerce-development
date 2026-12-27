package vn.edu.uel.fridgemate.data;

import android.content.Context;
import android.content.res.AssetManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.Recipe;
import vn.edu.uel.fridgemate.model.Store;

/** Dữ liệu có sẵn trong app: thực phẩm, công thức, cửa hàng. Đọc một lần từ thư mục assets. */
public final class Catalog {
    /** Kết quả đoán món từ tên người dùng gõ hoặc AI trả về. */
    public static class Guess {
        /** null khi app chỉ biết chọn hình chứ chưa có dữ liệu bảo quản. */
        public Food food;
        public String icon;
        public int category;
        /** Tên món khi app nhận ra nhưng chưa có trong danh mục, null nếu chỉ đoán được hình. */
        public String name;
        /** Số ngày giữ trong ngăn mát của món chưa có trong danh mục, 0 nếu chưa rõ. */
        public int days;
    }

    private static class Alias {
        String name;
        Guess guess;
    }

    /** "Sốt táo" là một món sốt, không phải táo. */
    private static final Pattern SAUCE = Pattern.compile("^(sot|xot|mut) .+|.+ (sauce|jam)$");
    private static final Pattern SAUCE_WORD = Pattern.compile("(^| )(sot|xot|mut|sauce|jam)( |$)");

    private static final String[] CATEGORY_ICON = {"heo", "la", "sua", "ym", "x"};
    private static Catalog instance;

    private final Map<String, Food> foods = new LinkedHashMap<>();
    private final Map<String, Recipe> recipes = new LinkedHashMap<>();
    private final List<Store> stores = new ArrayList<>();
    private final List<Alias> aliases = new ArrayList<>();
    private String pricesUpdated;
    private double centerLat, centerLng;
    private String centerName, centerNameEn;

    public static synchronized Catalog get(Context context) {
        if (instance == null) {
            try {
                instance = new Catalog(context.getApplicationContext().getAssets());
            } catch (IOException | JSONException e) {
                throw new IllegalStateException("File dữ liệu trong assets bị lỗi", e);
            }
        }
        return instance;
    }

    private Catalog(AssetManager assets) throws IOException, JSONException {
        readFoods(new JSONObject(read(assets, "foods.json")));
        readRecipes(new JSONArray(read(assets, "recipes.json")));
        readStores(new JSONObject(read(assets, "stores.json")));
        useLanguage();
    }

    /** Đổi tên món, tên nơi bán, tên công thức và cách làm sang ngôn ngữ đang chọn. */
    public void useLanguage() {
        boolean en = Words.english();
        for (Food f : foods.values()) f.name = en ? f.nameEn : f.nameVi;
        for (Store s : stores) s.name = en ? s.nameEn : s.nameVi;
        for (Recipe r : recipes.values()) {
            r.name = en ? r.nameEn : r.nameVi;
            r.steps = en ? r.stepsEn : r.stepsVi;
        }
    }

    /** Tên đã lưu có đúng là tên chuẩn của món đó không, xét cả hai ngôn ngữ và tên vùng miền. */
    public boolean isStandardName(String foodId, String name) {
        Food f = food(foodId);
        if (f == null) return false;
        String typed = Text.plain(name);
        for (String s : f.same) if (typed.equals(Text.plain(s))) return true;
        return typed.equals(Text.plain(f.nameVi)) || typed.equals(Text.plain(f.nameEn));
    }

    /** Tên để hiển thị: tên chuẩn thì theo ngôn ngữ đang chọn, tên người dùng tự đặt thì giữ nguyên. */
    public String label(String foodId, String name) {
        return isStandardName(foodId, name) ? food(foodId).name : name;
    }

    public Collection<Food> foods() {
        return foods.values();
    }

    public Food food(String id) {
        return id == null ? null : foods.get(id);
    }

    public Collection<Recipe> recipes() {
        return recipes.values();
    }

    public Recipe recipe(String id) {
        return id == null ? null : recipes.get(id);
    }

    public List<Store> stores() {
        return stores;
    }

    public String pricesUpdated() {
        return pricesUpdated;
    }

    public double centerLat() {
        return centerLat;
    }

    public double centerLng() {
        return centerLng;
    }

    public String centerName() {
        return Words.english() ? centerNameEn : centerName;
    }

    /**
     * Đoán món theo tên. Tên dài nhất khớp thì thắng, nên "trứng gà" ra trứng chứ không ra gà.
     * Trả về null khi không nhận ra.
     */
    public Guess guess(String name) {
        String typed = " " + Text.lower(name).replaceAll("[^\\p{L}\\p{N} ]", " ").replaceAll("\\s+", " ").trim() + " ";
        boolean noAccents = Text.plain(typed).equals(typed.trim());
        boolean sauce = SAUCE.matcher(Text.plain(typed)).matches();
        Alias best = null;
        int bestAt = 0;
        for (Alias a : aliases) {
            if (sauce && !SAUCE_WORD.matcher(Text.plain(a.name)).find()) continue;
            String alias = noAccents ? Text.plain(a.name) : a.name;
            int at = typed.indexOf(" " + alias + " ");
            if (at < 0) continue;
            if (best == null || alias.length() > best.name.length()
                    || alias.length() == best.name.length() && at < bestAt) {
                best = a;
                bestAt = at;
            }
        }
        return best == null ? null : best.guess;
    }

    /** Tên hình của một món, dùng hình chung của nhóm khi app chưa biết món đó. */
    public String iconFor(String name, int category) {
        Guess g = guess(name);
        return g != null ? g.icon : CATEGORY_ICON[category];
    }

    private void readFoods(JSONObject root) throws JSONException {
        JSONArray a = root.getJSONArray("foods");
        for (int i = 0; i < a.length(); i++) {
            JSONObject j = a.getJSONObject(i);
            Food f = new Food();
            f.id = j.getString("id");
            f.nameVi = j.getString("name");
            f.nameEn = j.getString("nameEn");
            f.sources = strings(j.getJSONArray("source")).toArray(new String[0]);
            f.category = j.getInt("category");
            f.unit = j.getString("unit");
            f.place = j.getInt("place");
            JSONArray d = j.getJSONArray("days");
            f.days = new int[]{d.getInt(0), d.getInt(1), d.getInt(2)};
            f.icon = j.getString("icon");
            f.pack = j.getDouble("pack");
            f.tags = strings(j.getJSONArray("tags"));
            f.aliases = strings(j.getJSONArray("aliases"));
            f.same = j.has("same") ? strings(j.getJSONArray("same")) : new ArrayList<>();
            foods.put(f.id, f);
            Guess g = new Guess();
            g.food = f;
            g.icon = f.icon;
            g.category = f.category;
            addAlias(f.nameVi, g);
            addAlias(f.nameEn, g);
            for (String s : f.aliases) addAlias(s, g);
        }
        JSONArray icons = root.getJSONArray("iconAliases");
        for (int i = 0; i < icons.length(); i++) {
            JSONObject j = icons.getJSONObject(i);
            Guess g = new Guess();
            g.icon = j.getString("icon");
            g.category = j.getInt("category");
            g.days = j.optInt("days");
            if (j.has("name")) g.name = j.getString(Words.english() ? "nameEn" : "name");
            for (String s : strings(j.getJSONArray("names"))) addAlias(s, g);
        }
    }

    private void addAlias(String name, Guess g) {
        Alias a = new Alias();
        a.name = Text.lower(name);
        a.guess = g;
        aliases.add(a);
    }

    private void readRecipes(JSONArray a) throws JSONException {
        for (int i = 0; i < a.length(); i++) {
            JSONObject j = a.getJSONObject(i);
            Recipe r = new Recipe();
            r.id = j.getString("id");
            r.nameVi = j.getString("name");
            r.nameEn = j.getString("nameEn");
            r.meals = j.getString("meals");
            r.minutes = j.getInt("minutes");
            r.kind = j.getString("kind");
            r.cuisine = j.getString("cuisine");
            r.level = j.getInt("level");
            r.spicy = j.getBoolean("spicy");
            r.fishSauce = j.getBoolean("fishSauce");
            r.soySauce = j.getBoolean("soySauce");
            r.tool = j.getString("tool");
            r.stepsVi = strings(j.getJSONArray("steps"));
            r.stepsEn = strings(j.getJSONArray("stepsEn"));
            r.parts = new ArrayList<>();
            JSONArray parts = j.getJSONArray("ingredients");
            for (int k = 0; k < parts.length(); k++) {
                Recipe.Part p = new Recipe.Part();
                p.foodId = parts.getJSONObject(k).getString("food");
                p.qty = parts.getJSONObject(k).getDouble("qty");
                p.unit = parts.getJSONObject(k).getString("unit");
                if (!foods.containsKey(p.foodId)) throw new JSONException("Không có món " + p.foodId);
                r.parts.add(p);
            }
            recipes.put(r.id, r);
        }
    }

    private void readStores(JSONObject root) throws JSONException {
        pricesUpdated = root.getString("updated");
        JSONObject center = root.getJSONObject("center");
        centerName = center.getString("name");
        centerNameEn = center.getString("nameEn");
        centerLat = center.getDouble("lat");
        centerLng = center.getDouble("lng");
        JSONArray a = root.getJSONArray("stores");
        for (int i = 0; i < a.length(); i++) {
            JSONObject j = a.getJSONObject(i);
            Store s = new Store();
            s.id = j.getString("id");
            s.nameVi = j.getString("name");
            s.nameEn = j.getString("nameEn");
            s.lat = j.getDouble("lat");
            s.lng = j.getDouble("lng");
            s.delivers = j.getBoolean("delivers");
            s.fee = j.getLong("fee");
            s.prices = new HashMap<>();
            JSONObject prices = j.getJSONObject("prices");
            for (Iterator<String> it = prices.keys(); it.hasNext(); ) {
                String food = it.next();
                Store.Price p = new Store.Price();
                p.qty = prices.getJSONObject(food).getDouble("qty");
                p.price = prices.getJSONObject(food).getLong("price");
                s.prices.put(food, p);
            }
            stores.add(s);
        }
    }

    private static List<String> strings(JSONArray a) throws JSONException {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) out.add(a.getString(i));
        return out;
    }

    private static String read(AssetManager assets, String file) throws IOException {
        try (InputStream in = assets.open(file)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
