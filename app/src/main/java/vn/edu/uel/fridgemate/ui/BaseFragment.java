package vn.edu.uel.fridgemate.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import vn.edu.uel.fridgemate.data.Kitchen;

/** Phần chung của năm tab. */
abstract class BaseFragment extends Fragment implements Kitchen.Listener {
    protected Kitchen kitchen;

    @Override
    public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        kitchen = Kitchen.get(requireContext());
    }

    /** Chưa đọc xong dữ liệu thì giấu nội dung, kẻo các thẻ trống nháy lên lúc mở app. */
    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle state) {
        super.onViewCreated(root, state);
        if (!kitchen.isReady()) root.setVisibility(View.INVISIBLE);
    }

    private void draw() {
        if (!kitchen.isReady() || getView() == null) return;
        if (!isHidden()) getView().setVisibility(View.VISIBLE);
        render();
    }

    @Override
    public void onStart() {
        super.onStart();
        kitchen.addListener(this);
        draw();
    }

    @Override
    public void onStop() {
        kitchen.removeListener(this);
        super.onStop();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        if (!hidden) draw();
    }

    @Override
    public void onKitchenChanged() {
        draw();
    }

    protected abstract void render();

    protected MainActivity host() {
        return (MainActivity) requireActivity();
    }
}
