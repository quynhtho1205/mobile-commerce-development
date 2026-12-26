package vn.edu.uel.fridgemate.ui;

import android.os.Bundle;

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

    @Override
    public void onStart() {
        super.onStart();
        kitchen.addListener(this);
        if (kitchen.isReady()) render();
    }

    @Override
    public void onStop() {
        kitchen.removeListener(this);
        super.onStop();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        if (!hidden && kitchen.isReady()) render();
    }

    @Override
    public void onKitchenChanged() {
        if (kitchen.isReady() && getView() != null) render();
    }

    protected abstract void render();

    protected MainActivity host() {
        return (MainActivity) requireActivity();
    }
}
