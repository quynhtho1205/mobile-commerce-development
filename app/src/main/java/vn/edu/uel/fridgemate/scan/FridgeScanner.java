package vn.edu.uel.fridgemate.scan;

import android.graphics.Bitmap;
import android.util.Log;

import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.firebase.ai.type.GenerationConfig;
import com.google.firebase.ai.type.GenerativeBackend;
import com.google.firebase.ai.type.ThinkingConfig;
import com.google.firebase.ai.type.ThinkingLevel;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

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

    /**
     * Tên mô hình theo tài liệu Firebase tháng 12/2026, đều dùng được khi chưa bật thanh toán.
     * Kể tên món không cần suy luận lâu nên hỏi mô hình nhẹ trước. Khi thử, gemini-helium quá 25 giây vẫn chưa trả lời,
     * còn mô hình nhẹ mất dưới 10 giây. Mô hình chính lỗi hoặc chậm thì hỏi mô hình dự phòng.
     */
    private static final String MODEL = "gemini-3.5-flash-lite", BACKUP_MODEL = "gemini-3.8-flash";
    private static final long MAIN_SECONDS = 25;
    private static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "scan-timer");
        t.setDaemon(true);
        return t;
    });

    private static final String PROMPT = "Đây là ảnh chụp bên trong tủ lạnh hoặc tủ bếp của một gia đình Việt Nam. "
            + "Liệt kê các loại thực phẩm bạn nhìn thấy rõ. Dùng tên %s ngắn gọn, thông dụng, "
            + "ví dụ %s. Ghi loại cụ thể khi nhìn ra được, không ghi chung chung như rau, thịt, trái cây. Mỗi loại chỉ ghi một lần. "
            + "Bỏ qua món không chắc, không đoán số lượng, không ghi thương hiệu. "
            + "Chỉ trả về một mảng JSON các chuỗi, không thêm chữ nào khác. Không thấy thực phẩm thì trả về [].";

    private FridgeScanner() { }

    public static ListenableFuture<GenerateContentResponse> scan(List<Bitmap> photos, Executor executor, Callback callback) {
        Content.Builder content = new Content.Builder();
        for (Bitmap b : photos) content.addImage(b);
        Content question = content.addText(prompt()).build();
        ListenableFuture<GenerateContentResponse> reply = Futures.catchingAsync(
                Futures.withTimeout(ask(MODEL, question), MAIN_SECONDS, TimeUnit.SECONDS, TIMER),
                Exception.class, e -> {
                    Log.w("FridgeScanner", MODEL + " không trả lời được, chuyển sang " + BACKUP_MODEL, e);
                    return ask(BACKUP_MODEL, question);
                }, Runnable::run);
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

    private static ListenableFuture<GenerateContentResponse> ask(String model, Content question) {
        GenerationConfig.Builder config = new GenerationConfig.Builder();
        // Mô hình dự phòng không nhận mức MINIMAL nên để mức mặc định của nó.
        if (model.equals(MODEL)) config.setThinkingConfig(new ThinkingConfig.Builder().setThinkingLevel(ThinkingLevel.MINIMAL).build());
        return GenerativeModelFutures.from(FirebaseAI.getInstance(GenerativeBackend.googleAI())
                .generativeModel(model, config.build())).generateContent(question);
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
