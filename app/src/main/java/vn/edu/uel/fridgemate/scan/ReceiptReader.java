package vn.edu.uel.fridgemate.scan;

import android.graphics.Bitmap;
import android.graphics.Rect;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Đọc chữ trên hóa đơn bằng ML Kit. Chạy ngay trên máy nên không cần mạng. */
public final class ReceiptReader {
    public interface Callback {
        void onLines(List<String> lines);

        void onError(Exception error);
    }

    /** Một mảnh chữ và vị trí theo chiều dọc của nó. */
    static class Piece {
        final String text;
        final int left, top, bottom;

        Piece(String text, int left, int top, int bottom) {
            this.text = text;
            this.left = left;
            this.top = top;
            this.bottom = bottom;
        }
    }

    private ReceiptReader() { }

    public static void read(Bitmap photo, Callback callback) {
        TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        recognizer.process(InputImage.fromBitmap(photo, 0))
                .addOnSuccessListener(result -> {
                    List<Piece> pieces = new ArrayList<>();
                    for (Text.TextBlock block : result.getTextBlocks()) {
                        for (Text.Line line : block.getLines()) {
                            Rect r = line.getBoundingBox();
                            if (r != null) pieces.add(new Piece(line.getText(), r.left, r.top, r.bottom));
                        }
                    }
                    callback.onLines(joinRows(pieces));
                })
                .addOnFailureListener(callback::onError)
                .addOnCompleteListener(done -> recognizer.close());
    }

    /** Tên món và giá thường nằm hai cột, ghép các mảnh cùng hàng ngang lại thành một dòng. */
    static List<String> joinRows(List<Piece> pieces) {
        List<Piece> sorted = new ArrayList<>(pieces);
        sorted.sort(Comparator.comparingInt(p -> p.top));
        List<List<Piece>> rows = new ArrayList<>();
        for (Piece p : sorted) {
            List<Piece> last = rows.isEmpty() ? null : rows.get(rows.size() - 1);
            int middle = (p.top + p.bottom) / 2;
            if (last != null && middle < last.get(0).bottom && middle > last.get(0).top) last.add(p);
            else {
                List<Piece> row = new ArrayList<>();
                row.add(p);
                rows.add(row);
            }
        }
        List<String> out = new ArrayList<>();
        for (List<Piece> row : rows) {
            row.sort(Comparator.comparingInt(p -> p.left));
            StringBuilder s = new StringBuilder();
            for (Piece p : row) s.append(s.length() == 0 ? "" : " ").append(p.text);
            out.add(s.toString());
        }
        return out;
    }
}
