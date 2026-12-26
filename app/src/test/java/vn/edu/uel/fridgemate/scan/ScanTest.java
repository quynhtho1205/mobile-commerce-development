package vn.edu.uel.fridgemate.scan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.json.JSONException;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.Arrays;

/** Đọc câu trả lời của Gemini và ghép dòng hóa đơn. */
@RunWith(RobolectricTestRunner.class)
public class ScanTest {
    @Test
    public void readsNamesEvenWhenWrappedInMarkdown() throws JSONException {
        assertEquals(Arrays.asList("Thịt gà", "Trứng"),
                FridgeScanner.parse("Đây là kết quả:\n```json\n[\"thịt gà\", \"Trứng\", \"trứng\", \"\"]\n```"));
        assertTrue(FridgeScanner.parse("[]").isEmpty());
    }

    @Test
    public void rejectsRepliesWithoutAList() {
        for (String bad : new String[]{null, "", "Tôi không thấy gì", "[\"hỏng", "]["}) {
            assertThrows(JSONException.class, () -> FridgeScanner.parse(bad));
        }
    }

    @Test
    public void joinsNameAndPriceColumns() {
        assertEquals(Arrays.asList("Trung ga 35.000", "Ca rot 12.000"), ReceiptReader.joinRows(Arrays.asList(
                new ReceiptReader.Piece("35.000", 300, 12, 32), new ReceiptReader.Piece("Trung ga", 10, 10, 30),
                new ReceiptReader.Piece("Ca rot", 10, 40, 60), new ReceiptReader.Piece("12.000", 300, 41, 61))));
    }
}
