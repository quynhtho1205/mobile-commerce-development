package vn.edu.uel.fridgemate.model;

import java.util.List;

/** Một công thức, đọc từ assets/recipes.json. Lượng tính cho một người. */
public class Recipe {
    public static final String[] KINDS = {"Món nước", "Món xào", "Món kho", "Chiên, nướng", "Ăn nhẹ"};
    public static final String[] CUISINES = {"Việt", "Hàn", "Âu"};
    public static final String BREAKFAST = "S", LUNCH = "T", DINNER = "C";

    public static class Part {
        public String foodId;
        public double qty;
        public String unit;
    }

    public String id;
    public String name;
    /** Chuỗi gồm các chữ S, T, C ứng với bữa sáng, trưa, tối. */
    public String meals;
    public int minutes;
    public String kind;
    public String cuisine;
    public int level;
    public boolean spicy;
    public boolean fishSauce;
    /** Dụng cụ đặc biệt cần có, rỗng nếu chỉ cần bếp. */
    public String tool;
    public List<Part> parts;
    public List<String> steps;

    public static String mealName(String meal) {
        return BREAKFAST.equals(meal) ? "sáng" : LUNCH.equals(meal) ? "trưa" : "tối";
    }
}
