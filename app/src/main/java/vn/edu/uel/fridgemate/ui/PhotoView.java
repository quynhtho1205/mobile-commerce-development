package vn.edu.uel.fridgemate.ui;

import android.content.Context;
import android.util.AttributeSet;

import androidx.appcompat.widget.AppCompatImageView;

/** Ảnh xem trước chỉ lấp phần chỗ còn trống, không đẩy các nút ra ngoài màn hình. */
public class PhotoView extends AppCompatImageView {
    public PhotoView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onMeasure(int width, int height) {
        if (MeasureSpec.getMode(height) == MeasureSpec.EXACTLY) super.onMeasure(width, height);
        else setMeasuredDimension(MeasureSpec.getSize(width), 0);
    }
}
