package vn.edu.uel.fridgemate.logic;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.model.Food;

/** Các hàm xử lý chữ, số lượng và tiền. */
public final class Text {
    private Text() { }

    /** Bỏ dấu, viết thường, gộp khoảng trắng để so sánh tên món. */
    public static String plain(String s) {
        return Normalizer.normalize(lower(s), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('đ', 'd');
    }

    public static String lower(String s) {
        return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFC)
                .toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
    }

    public static String capital(String s) {
        String t = s == null ? "" : s.trim();
        return t.isEmpty() ? t : t.substring(0, 1).toUpperCase(Locale.ROOT) + t.substring(1);
    }

    public static String number(double n) {
        return new DecimalFormat("0.##", symbols()).format(n);
    }

    public static String amount(Double qty, String unit) {
        if (qty == null) return Words.get(R.string.amount_unknown);
        if ("g".equals(unit) && qty >= 1000) return number(qty / 1000) + " kg";
        if ("ml".equals(unit) && qty >= 1000) return number(qty / 1000) + " " + Words.get(R.string.litre);
        return number(qty) + " " + unit(unit, qty);
    }

    /** Tên đơn vị để hiển thị. Dữ liệu luôn lưu tên tiếng Việt trong {@link Food#UNITS}. */
    public static String unit(String unit, double qty) {
        int i = Arrays.asList(Food.UNITS).indexOf(unit);
        return i < 0 ? unit : Words.list(qty > 1 ? R.array.units_many : R.array.units)[i];
    }

    public static String money(long dong) {
        return new DecimalFormat("#,##0", symbols()).format(dong) + "\u00a0đ";
    }

    /** Đọc số người dùng gõ, chấp nhận cả dấu phẩy. Trả về null nếu trống hoặc không hợp lệ. */
    public static Double parse(CharSequence s) {
        try {
            double v = Double.parseDouble(s.toString().trim().replace(',', '.'));
            return v > 0 && v < 1_000_000 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static DecimalFormatSymbols symbols() {
        DecimalFormatSymbols s = new DecimalFormatSymbols(Locale.ROOT);
        s.setDecimalSeparator(Words.english() ? '.' : ',');
        s.setGroupingSeparator(Words.english() ? ',' : '.');
        return s;
    }
}
