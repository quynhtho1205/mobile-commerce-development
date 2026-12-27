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
            "hoa don", "thu ngan", "dia chi", "hotline", "dien thoai", "ma so", "cam on", "so luong", "don gia", "the ",
            "bot giat", "sua tam", "sua rua", "sua duong", "dau goi", "pond"};
    /** Dòng ngăn giữa phần tên, địa chỉ siêu thị và danh sách món. */
    private static final String[] HEADER_END = {"phieu tinh tien", "phieu thanh toan", "hoa don ban le", "so hd", "san pham", "mat hang", "ten hang"};
    /** Dòng cân ký nằm dưới tên món, ví dụ "0,688 x 312.000d/Kg". */
    private static final Pattern WEIGHED = Pattern.compile("(\\d+[.,]\\d{3})\\s*x\\s.*/\\s*kg", Pattern.CASE_INSENSITIVE);
    private static final Pattern NEGATIVE = Pattern.compile("\\s-\\s?\\d");

    private final Catalog catalog;

    public ReceiptParser(Catalog catalog) {
        this.catalog = catalog;
    }

    /** Chỉ giữ dòng có món app nhận ra. Người dùng thêm phần còn sót ở bước xem lại. */
    public List<FoodLot> parse(List<String> lines) {
        List<FoodLot> found = new ArrayList<>();
        FoodLot last = null;
        boolean totalSeen = false;
        for (String raw : lines) {
            // Siêu thị hay viết tắt sữa tươi thành S.Tuoi hoặc S-STuoi rồi dính liền tên hãng.
            String line = raw.replaceAll("(?i)(?<![\\p{L}])s[.-]?s?\\.?tuoi", "sua tuoi ");
            if (last != null && last.qty == null) readWeightBelow(line, last);
            last = null;
            String plain = " " + Text.plain(line) + " ";
            totalSeen |= plain.contains(" tong tien") || plain.contains(" tong cong");
            // Địa chỉ như "Trung tam", "Pho" rất giống trứng và phở nên bỏ hết những gì đọc được trước danh sách món.
            if (!totalSeen && has(plain, HEADER_END)) {
                found.clear();
                continue;
            }
            // Giá âm là món trả lại hoặc dòng bớt tiền.
            if (has(plain, SKIP) || NEGATIVE.matcher(line).find()) continue;
            Catalog.Guess g = catalog.guess(line);
            if (g == null || g.food == null && g.name == null) continue;
            FoodLot lot = new FoodLot();
            lot.category = g.category;
            lot.name = g.name;
            if (g.food != null) {
                lot.foodId = g.food.id;
                lot.name = g.food.name;
                lot.place = g.food.place;
                lot.unit = g.food.unit;
            }
            readAmount(line, lot);
            found.add(lot);
            last = lot;
        }
        return merge(found);
    }

    /** Cùng một món in nhiều dòng thì cộng lại. Có dòng không rõ lượng thì tổng cũng để trống, không báo thiếu. */
    private static List<FoodLot> merge(List<FoodLot> found) {
        Map<String, FoodLot> out = new LinkedHashMap<>();
        for (FoodLot lot : found) {
            FoodLot before = out.putIfAbsent(lot.name, lot);
            if (before == null) continue;
            before.qty = before.qty == null || lot.qty == null || !before.unit.equals(lot.unit) ? null : before.qty + lot.qty;
        }
        return new ArrayList<>(out.values());
    }

    private static boolean has(String plain, String[] words) {
        for (String s : words) if (plain.contains(" " + s)) return true;
        return false;
    }

    /** Nhiều siêu thị in số ký ở dòng ngay dưới tên món. */
    private void readWeightBelow(String line, FoodLot lot) {
        if (!"g".equals(lot.unit)) return;
        Catalog.Guess g = catalog.guess(line);
        if (g != null && (g.food != null || g.name != null)) return;
        Matcher m = WEIGHED.matcher(line);
        if (m.find()) lot.qty = (double) Math.round(Double.parseDouble(m.group(1).replace(',', '.')) * 1000);
        else readAmount(line, lot);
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
