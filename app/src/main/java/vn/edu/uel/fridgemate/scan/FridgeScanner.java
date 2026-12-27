package vn.edu.uel.fridgemate.scan;

import android.graphics.Bitmap;

import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.firebase.ai.type.GenerativeBackend;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.logic.Words;

/**
 * Nhờ Gemini nhận ra thực phẩm trong ảnh, gọi qua Firebase AI Logic nên app không chứa khóa API.
 * Chỉ hỏi tên món, không hỏi số lượng hay hạn dùng vì ảnh không cho biết chắc.
 */
public final class FridgeScanner {
    public interface Callback {
        void onNames(List<String> names);

        void onError(Throwable error);
    }

    /** Tên mô hình theo tài liệu Firebase tháng 12/2026. Đổi ở đây khi Google thay mô hình. */
    private static final String MODEL = "gemini-4-hydrogen";

    private static final String PROMPT = "Đây là ảnh chụp bên trong tủ lạnh hoặc tủ bếp của một gia đình Việt Nam. "
            + "Liệt kê các loại thực phẩm bạn nhìn thấy rõ. Dùng tên %s ngắn gọn, thông dụng, "
            + "ví dụ %s. Mỗi loại chỉ ghi một lần. "
            + "Bỏ qua món không chắc, không đoán số lượng, không ghi thương hiệu. "
            + "Chỉ trả về một mảng JSON các chuỗi, không thêm chữ nào khác. Không thấy thực phẩm thì trả về [].";

    private FridgeScanner() { }

    public static ListenableFuture<GenerateContentResponse> scan(List<Bitmap> photos, Executor executor, Callback callback) {
        GenerativeModelFutures model = GenerativeModelFutures.from(
                FirebaseAI.getInstance(GenerativeBackend.googleAI()).generativeModel(MODEL));
        Content.Builder content = new Content.Builder();
        for (Bitmap b : photos) content.addImage(b);
        ListenableFuture<GenerateContentResponse> reply = model.generateContent(content.addText(prompt()).build());
        Futures.addCallback(reply, new FutureCallback<GenerateContentResponse>() {
            @Override
            public void onSuccess(GenerateContentResponse result) {
                try {
                    callback.onNames(parse(result.getText()));
                } catch (JSONException e) {
                    callback.onError(e);
                }
            }

            @Override
            public void onFailure(Throwable t) {
                callback.onError(t);
            }
        }, executor);
        return reply;
    }

    /** Hỏi tên theo ngôn ngữ đang chọn để danh sách trả về đọc được ngay. */
    private static String prompt() {
        return Words.english() ? String.format(PROMPT, "tiếng Anh", "\"Chicken\", \"Water spinach\", \"Eggs\"")
                : String.format(PROMPT, "tiếng Việt", "\"Thịt gà\", \"Rau muống\", \"Trứng\"");
    }

    /** Đọc mảng JSON trong câu trả lời, chấp nhận cả khi mô hình bọc thêm chữ hoặc dấu ```. */
    static List<String> parse(String reply) throws JSONException {
        int from = reply == null ? -1 : reply.indexOf('['), to = reply == null ? -1 : reply.lastIndexOf(']');
        if (from < 0 || to < from) throw new JSONException("Câu trả lời không có danh sách");
        JSONArray a = new JSONArray(reply.substring(from, to + 1));
        Map<String, String> names = new LinkedHashMap<>();
        for (int i = 0; i < a.length(); i++) {
            String name = a.optString(i).trim();
            if (!name.isEmpty() && name.length() <= 40) names.putIfAbsent(Text.plain(name), Text.capital(name));
        }
        return new ArrayList<>(names.values());
    }
}
