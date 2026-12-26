package vn.edu.uel.fridgemate.data;

import java.util.List;
import java.util.Map;

/** Nơi lưu dữ liệu bếp. Có hai bản: SQLite trên máy và Firestore theo tài khoản. */
public interface KitchenStore {
    String LOTS = "lots", BUYS = "buys", ORDERS = "orders", SETTINGS = "settings";
    String[] TABLES = {LOTS, BUYS, ORDERS, SETTINGS};
    /** Tên cột khóa chính trong mỗi dòng trả về. */
    String ID = "id";

    interface Sink {
        /**
         * Toàn bộ nội dung hiện tại của một bảng.
         *
         * @param confirmed false khi dữ liệu mới lấy từ bộ nhớ đệm, máy chủ chưa xác nhận
         */
        void onTable(String table, List<Map<String, Object>> rows, boolean confirmed);

        void onError(String message);
    }

    /** Bắt đầu đọc. Sink có thể được gọi nhiều lần và ở luồng bất kỳ. */
    void open(Sink sink);

    void put(String table, String id, Map<String, Object> values);

    void remove(String table, String id);

    void close();
}
