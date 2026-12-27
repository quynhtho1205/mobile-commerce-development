package vn.edu.uel.fridgemate.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

/** Hàng ngang tự chuyển thành cột dọc khi người dùng đặt cỡ chữ lớn, để chữ không bị cắt. */
public class AdaptiveRow extends LinearLayout {
    private static final float LARGE_TEXT = 1.3f;

    public AdaptiveRow(Context context, AttributeSet attrs) {
        super(context, attrs);
        setBaselineAligned(false);
    }

    static boolean isLargeText(Context c) {
        return c.getResources().getConfiguration().fontScale >= LARGE_TEXT;
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        if (!isLargeText(getContext())) return;
        setOrientation(VERTICAL);
        setGravity(Gravity.START);
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            LayoutParams p = (LayoutParams) child.getLayoutParams();
            if (p.weight > 0) p.width = ViewGroup.LayoutParams.MATCH_PARENT;
            p.weight = 0;
            p.setMarginStart(0);
            p.setMarginEnd(0);
            child.setLayoutParams(p);
        }
    }
}
