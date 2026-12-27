package vn.edu.uel.fridgemate.ui;

import android.os.Bundle;

import androidx.annotation.Nullable;

import java.util.List;

import vn.edu.uel.fridgemate.databinding.ActivityNoticesBinding;

/** Danh sách mở ra từ nút chuông ở trang Hôm nay. Mở là coi như đã xem. */
public class NoticesActivity extends BaseActivity {
    private ActivityNoticesBinding view;
    private final RowAdapter list = new RowAdapter();

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        view = ActivityNoticesBinding.inflate(getLayoutInflater());
        setContentView(view.getRoot());
        view.list.setAdapter(list);
    }

    @Override
    protected void render() {
        List<RowItem> rows = Notices.rows(this, kitchen);
        list.submit(rows);
        Ui.show(view.empty, rows.isEmpty());
        Notices.markSeen(this, kitchen);
    }
}
