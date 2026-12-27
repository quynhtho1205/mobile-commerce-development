package vn.edu.uel.fridgemate.model;

import java.util.Arrays;
import java.util.List;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.logic.Words;

/** Một công thức, đọc từ assets/recipes.json. Lượng tính cho một người. */
public class Recipe {
    public static final String[] KINDS = {"Món nước", "Món xào", "Món kho", "Chiên, nướng", "Ăn nhẹ"};
    public static final String[] CUISINES = {"Việt", "Hàn", "Nhật", "Thái", "Âu"};
    public static final String BREAKFAST = "S", LUNCH = "T", DINNER = "C";

    public static class Part {
        public String foodId;
        public double qty;
        public String unit;
    }

    public String id;
    /** Tên và cách làm theo ngôn ngữ đang chọn. */
    public String name;
    public String nameVi, nameEn;
    /** Chuỗi gồm các chữ S, T, C ứng với bữa sáng, trưa, tối. */
    public String meals;
    public int minutes;
    public String kind;
    public String cuisine;
    public int level;
    public boolean spicy;
    public boolean fishSauce;
    public boolean soySauce;
    /** Dụng cụ đặc biệt cần có, rỗng nếu chỉ cần bếp. */
    public String tool;
    public List<Part> parts;
    public List<String> steps;
    public List<String> stepsVi, stepsEn;

    /** Vị trí của bữa trong các danh sách tên bữa. */
    public static int mealIndex(String meal) {
        return BREAKFAST.equals(meal) ? 0 : LUNCH.equals(meal) ? 1 : 2;
    }

    public String kindName() {
        return Words.list(R.array.kinds)[Arrays.asList(KINDS).indexOf(kind)];
    }

    public String cuisineName() {
        return Words.list(R.array.cuisines)[Arrays.asList(CUISINES).indexOf(cuisine)];
    }

    /** Tên dụng cụ đặc biệt, rỗng nếu không cần. */
    public String toolName() {
        return tool.isEmpty() ? "" : Words.list(R.array.tools)[Arrays.asList(Taste.TOOLS).indexOf(tool)];
    }
}
