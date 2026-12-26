package vn.edu.uel.fridgemate.model;

import java.util.List;

/** Một loại thực phẩm app đã biết, đọc từ assets/foods.json. */
public class Food {
    public static final String[] CATEGORIES = {"Thịt cá", "Rau củ quả", "Trứng sữa", "Đồ khô", "Khác"};
    public static final String[] PLACES = {"Ngăn mát", "Ngăn đông", "Tủ khô"};
    public static final String[] UNITS = {"g", "ml", "quả", "củ", "miếng", "cây", "bó", "hộp", "gói"};
    public static final int FRIDGE = 0, FREEZER = 1, DRY = 2;

    public String id;
    public String name;
    public int category;
    public String unit;
    public int place;
    /** Số ngày bảo quản theo từng nơi cất, 0 là không có mốc riêng. */
    public int[] days;
    public String icon;
    /** Lượng thường mua một lần. */
    public double pack;
    public List<String> tags;
    public List<String> aliases;
}
