package vn.edu.uel.fridgemate.ui;

import android.Manifest;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Collections;
import java.util.List;

import vn.edu.uel.fridgemate.data.AppPrefs;
import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.databinding.ActivityDemoBinding;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.notify.Notifier;
import vn.edu.uel.fridgemate.notify.Reminders;
import vn.edu.uel.fridgemate.notify.UseSoonWorker;

/** Các nút phục vụ thuyết trình, để riêng cho tab Của tôi gọn. */
public class DemoActivity extends BaseActivity {
    private final ActivityResultLauncher<String> askNotify = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> { });

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        ActivityDemoBinding view = ActivityDemoBinding.inflate(getLayoutInflater());
        setContentView(view.getRoot());
        view.testSoon.setOnClickListener(v -> testSoon());
        view.testCook.setOnClickListener(v -> testCook());
        view.sample.setOnClickListener(v -> confirmSample());
    }

    @Override
    protected void render() { }

    /** @return true khi đã được phép gửi ngay */
    private boolean requestNotify() {
        if (Notifier.allowed(this)) return true;
        if (Build.VERSION.SDK_INT >= 33) askNotify.launch(Manifest.permission.POST_NOTIFICATIONS);
        return false;
    }

    private void testSoon() {
        List<Shelf.Group> soon = UseSoonWorker.onlySoon(kitchen.groups());
        if (soon.isEmpty()) message(Words.get(R.string.nothing_soon));
        else if (requestNotify()) Notifier.showSoon(this, soon, Dates.today());
        else message(Words.get(R.string.allow_then_retry));
    }

    private void testCook() {
        if (kitchen.pending() == null) message(Words.get(R.string.cook_first));
        else if (requestNotify()) {
            Notifier.showCook(this, kitchen.catalog.recipe(kitchen.pending().recipeId).name);
        } else message(Words.get(R.string.allow_then_retry));
    }

    private void confirmSample() {
        new MaterialAlertDialogBuilder(this).setTitle(Words.get(R.string.sample_title))
                .setMessage(Words.get(R.string.sample_text))
                .setPositiveButton(Words.get(R.string.replace), (d, i) -> {
                    Reminders.cancelCook(this);
                    kitchen.loadSample();
                    // Dữ liệu mới thì coi như chưa xem tin nào, để chuông có chấm đỏ.
                    AppPrefs.setSeenNotices(this, Collections.emptySet());
                    startActivity(new Intent(this, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, R.id.tab_pantry)
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
                    finish();
                })
                .setNegativeButton(Words.get(R.string.cancel), null).show();
    }
}
