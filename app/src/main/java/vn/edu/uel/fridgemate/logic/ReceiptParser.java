package vn.edu.uel.fridgemate.logic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import vn.edu.uel.fridgemate.data.Catalog;
import vn.edu.uel.fridgemate.model.FoodLot;

/** Lọc ra các món thực phẩm từ chữ đọc được trên hóa đơn. */
public final class ReceiptParser {
    private static final Pattern WEIGHT =
            Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(kg|gr|gram|g|ml|lít|lit|l)(?![\\p{L}])", Pattern.CASE_INSENSITIVE);
    private static final Pattern COUNT = Pattern.compile("(?:^|\\s)(?:x\\s?(\\d{1,2})|(\\d{1,2})\\s?x)(?=\\s|$)", Pattern.CASE_INSENSITIVE);
    private static final String[] SKIP = {"tong", "tien mat", "tien thua", "thanh toan", "vat", "giam gia", "khuyen mai",
            "hoa don", "thu ngan", "dia chi", "hotline", "dien thoai", "ma so", "cam on", "so luong", "don gia", "the "};

    private final Catalog catalog;

    public ReceiptParser(Catalog catalog) {
        this.catalog = catalog;
    }

    /** Chỉ giữ dòng có món app nhận ra. Người dùng thêm phần còn sót ở bước xem lại. */
    public List<FoodLot> parse(List<String> lines) {
        Map<String, FoodLot> found = new LinkedHashMap<>();
        for (String line : lines) {
            String plain = " " + Text.plain(line) + " ";
            if (shouldSkip(plain)) continue;
            Catalog.Guess g = catalog.guess(line);
            if (g == null || g.food == null) continue;
            FoodLot lot = new FoodLot();
            lot.foodId = g.food.id;
            lot.name = g.food.name;
            lot.category = g.food.category;
            lot.place = g.food.place;
            lot.unit = g.food.unit;
            readAmount(line, lot);
            FoodLot before = found.get(lot.foodId);
            if (before == null) found.put(lot.foodId, lot);
            else if (before.qty != null && lot.qty != null && before.unit.equals(lot.unit)) before.qty += lot.qty;
        }
        return new ArrayList<>(found.values());
    }

    private static boolean shouldSkip(String plain) {
        for (String s : SKIP) if (plain.contains(" " + s)) return true;
        return false;
    }

    /** Hóa đơn ghi rõ thì lấy, không ghi thì để trống chứ không đoán. */
    private static void readAmount(String line, FoodLot lot) {
        Matcher count = COUNT.matcher(line);
        int times = 1;
        boolean counted = count.find();
        if (counted) times = Math.max(1, Integer.parseInt(count.group(1) != null ? count.group(1) : count.group(2)));
        Matcher w = WEIGHT.matcher(line);
        if (w.find()) {
            double n = Double.parseDouble(w.group(1).replace(',', '.'));
            String u = w.group(2).toLowerCase(Locale.ROOT);
            boolean liquid = u.equals("ml") || u.startsWith("l");
            boolean big = u.equals("kg") || u.startsWith("l");
            String unit = liquid ? "ml" : "g";
            if (unit.equals(lot.unit)) {
                lot.qty = Math.round(n * (big ? 1000 : 1) * times * 100) / 100.0;
                return;
            }
        }
        // "10 quả x1" là một vỉ 10 quả, không phải 1 quả.
        Matcher pieces = Pattern.compile("(?<![\\d.,])(\\d{1,3})\\s*" + Pattern.quote(Text.plain(lot.unit)) + "(?![a-z])").matcher(Text.plain(line));
        if (pieces.find()) {
            lot.qty = (double) Integer.parseInt(pieces.group(1)) * times;
            return;
        }
        if (counted && !lot.unit.equals("g") && !lot.unit.equals("ml")) lot.qty = (double) times;
    }
}
