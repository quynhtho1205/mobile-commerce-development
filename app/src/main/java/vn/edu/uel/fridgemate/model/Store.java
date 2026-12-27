package vn.edu.uel.fridgemate.model;

import java.util.Map;

/** Nơi bán kèm bảng giá, đọc từ assets/stores.json. */
public class Store {
    public static class Price {
        /** Lượng trong một phần bán. */
        public double qty;
        /** Giá một phần, tính bằng đồng. */
        public long price;
    }

    public String id;
    /** Tên theo ngôn ngữ đang chọn. */
    public String name;
    public String nameVi, nameEn;
    public double lat;
    public double lng;
    public boolean delivers;
    public long fee;
    public Map<String, Price> prices;
}
