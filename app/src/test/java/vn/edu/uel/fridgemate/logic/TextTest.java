package vn.edu.uel.fridgemate.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

@RunWith(RobolectricTestRunner.class)
public class TextTest {
    @Test
    public void comparesNamesWithoutAccents() {
        assertEquals("dau hu", Text.plain("  Đậu   HŨ "));
        // Chữ có dấu gõ kiểu tổ hợp vẫn là cùng một tên.
        assertEquals(Text.lower("cà chua"), Text.lower("ca\u0300 chua"));
    }

    @Test
    public void formatsAmountsAndMoney() {
        assertEquals("1,5 kg", Text.amount(1500.0, "g"));
        assertEquals("900 ml", Text.amount(900.0, "ml"));
        assertEquals("2 quả", Text.amount(2.0, "quả"));
        assertEquals("chưa rõ lượng", Text.amount(null, "g"));
        assertEquals("1.234.500\u00a0đ", Text.money(1_234_500));
    }

    @Test
    public void rejectsBadNumbers() {
        assertEquals(1.5, Text.parse("1,5"), 0);
        for (String bad : new String[]{"", "0", "-2", "abc", "NaN", "1e99"}) assertNull(bad, Text.parse(bad));
    }
}
