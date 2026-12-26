package vn.edu.uel.fridgemate.data;

import java.util.ArrayList;
import java.util.List;

import vn.edu.uel.fridgemate.model.FoodLot;

/** Các món chờ xem lại trước khi vào kho. Không gì vào kho trước khi người dùng bấm lưu. */
public class Draft {
    public enum Source { FRIDGE, RECEIPT, MANUAL, SHOPPING, ORDER }

    public final Source source;
    public final List<FoodLot> lots = new ArrayList<>();
    /** true khi là kết quả mẫu chứ không phải AI nhận diện. */
    public boolean sample;
    /** Đơn hàng tạo ra danh sách này, chỉ dùng khi source là ORDER. */
    public String orderId;
    /** Lựa chọn chung cho câu "Mua khi nào", null khi chưa trả lời. */
    public Integer boughtDaysAgo;
    public boolean boughtUnknown;

    public Draft(Source source) {
        this.source = source;
    }

    public FoodLot find(String id) {
        for (FoodLot l : lots) if (l.id.equals(id)) return l;
        return null;
    }
}
