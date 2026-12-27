package vn.edu.uel.fridgemate.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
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
            v.setPadding(b.left, b.top, b.right, b.bottom);
            onKeyboard(insets.isVisible(WindowInsetsCompat.Type.ime()));
            return WindowInsetsCompat.CONSUMED;
        });
        View back = root.findViewById(R.id.back);
        if (back != null) back.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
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

    void message(String text) {
        Snackbar.make(findViewById(android.R.id.content), text, Snackbar.LENGTH_LONG).show();
    }

    void message(String text, String action, Runnable onAction) {
        Snackbar.make(findViewById(android.R.id.content), text, Snackbar.LENGTH_LONG)
                .setAction(action, v -> onAction.run()).show();
    }
}
