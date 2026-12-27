package vn.edu.uel.fridgemate.ui;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.snackbar.Snackbar;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Kitchen;
import vn.edu.uel.fridgemate.logic.Words;

/** Phần chung của mọi màn hình: chừa chỗ cho thanh hệ thống và vẽ lại khi dữ liệu bếp đổi. */
abstract class BaseActivity extends AppCompatActivity implements Kitchen.Listener {
    /** Nội dung rộng hơn mức này thì khó đọc, nên khi xoay ngang chừa trống hai bên. */
    private static final int MAX_WIDTH_DP = 640;

    protected Kitchen kitchen;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Words.wrap(base));
    }

    @Override
    protected void onCreate(@Nullable Bundle state) {
        EdgeToEdge.enable(this);
        super.onCreate(state);
        kitchen = Kitchen.get(this);
    }

    @Override
    public void setContentView(View root) {
        super.setContentView(root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets b = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            int side = Math.max(0, (v.getWidth() - b.left - b.right - maxWidth()) / 2);
            // Thanh nút không trải hết bề ngang nữa thì bỏ nền, kẻo thành một mảng lửng giữa màn hình.
            View bar = v.findViewById(R.id.bottom_bar);
            if (bar != null) bar.setBackgroundColor(side > 0 ? Color.TRANSPARENT : getColor(R.color.surface));
            v.setPadding(b.left + side, b.top, b.right + side, b.bottom);
            onKeyboard(insets.isVisible(WindowInsetsCompat.Type.ime()));
            return WindowInsetsCompat.CONSUMED;
        });
        // Xoay máy thì chiều rộng đổi, phải tính lại phần chừa trống sau khi đo xong.
        root.addOnLayoutChangeListener((v, l, t, r, bottom, oldL, oldT, oldR, oldB) -> {
            if (r - l != oldR - oldL) v.post(() -> ViewCompat.requestApplyInsets(v));
        });
        onRotate(isLandscape());
        View back = root.findViewById(R.id.back);
        if (back != null) back.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    /** Màn hình tự giữ nguyên khi xoay, chỉ sắp lại bố cục, nên việc đang làm dở không bị mất. */
    @Override
    public void onConfigurationChanged(@NonNull Configuration now) {
        super.onConfigurationChanged(now);
        onRotate(isLandscape());
    }

    boolean isLandscape() {
        return getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    /** Sắp lại bố cục cho màn hình dọc hoặc ngang. Được gọi lúc mở màn hình và mỗi lần xoay máy. */
    protected void onRotate(boolean landscape) { }

    protected int maxWidth() {
        return Math.round(MAX_WIDTH_DP * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onStart() {
        super.onStart();
        kitchen.addListener(this);
        kitchen.setErrorListener(this::message);
        if (kitchen.isReady()) render();
    }

    @Override
    protected void onStop() {
        kitchen.removeListener(this);
        super.onStop();
    }

    @Override
    public void onKitchenChanged() {
        if (kitchen.isReady()) render();
    }

    /** Bàn phím vừa mở hoặc đóng. */
    protected void onKeyboard(boolean open) { }

    /** Vẽ lại màn hình từ dữ liệu hiện tại. Chỉ được gọi khi dữ liệu đã sẵn sàng. */
    protected abstract void render();

    /** Thanh nằm dưới cùng màn hình. Lời nhắn hiện phía trên để không che nút, null nếu không có. */
    @Nullable
    View bottomBar() {
        return findViewById(R.id.bottom_bar);
    }

    private Snackbar snackbar(String text) {
        return Snackbar.make(findViewById(android.R.id.content), text, Snackbar.LENGTH_LONG).setAnchorView(bottomBar());
    }

    void message(String text) {
        snackbar(text).show();
    }

    void message(String text, String action, Runnable onAction) {
        snackbar(text).setAction(action, v -> onAction.run()).show();
    }
}
