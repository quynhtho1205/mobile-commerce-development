package vn.edu.uel.fridgemate.ui;

import android.Manifest;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import vn.edu.uel.fridgemate.data.Account;
import vn.edu.uel.fridgemate.databinding.FragmentMeBinding;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.notify.Notifier;
import vn.edu.uel.fridgemate.notify.Reminders;
import vn.edu.uel.fridgemate.notify.UseSoonWorker;

/** Tab Của tôi: tài khoản, khẩu vị, thông báo và các nút phục vụ trình diễn. */
public class MeFragment extends BaseFragment {
    private FragmentMeBinding view;

    private final ActivityResultLauncher<String> askNotify = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (view != null) renderNotify();
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        view = FragmentMeBinding.inflate(inflater, parent, false);
        view.editTaste.setOnClickListener(v -> startActivity(new Intent(requireContext(), TasteActivity.class)));
        view.accountAction.setOnClickListener(v -> {
            if (Account.uid(requireContext()) != null) confirmSignOut();
            else startActivity(new Intent(requireContext(), LoginActivity.class));
        });
        view.testSoon.setOnClickListener(v -> testSoon());
        view.testCook.setOnClickListener(v -> testCook());
        view.sample.setOnClickListener(v -> confirmSample());
        view.notifyNote.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName())));
        view.about.setText("Hạn dùng là số ước tính để nhắc, không thay cho hạn trên bao bì. Công thức do nhóm soạn. "
                + "Cửa hàng, giá và đơn đặt đều là dữ liệu mẫu. Ảnh tủ lạnh chỉ được gửi đi khi bạn bấm Nhận diện.");
        return view.getRoot();
    }

    @Override
    public void onDestroyView() {
        view = null;
        super.onDestroyView();
    }

    @Override
    protected void render() {
        String email = Account.email(requireContext());
        view.account.setText(email == null ? "Đang dùng thử trên máy này" : email);
        view.accountNote.setText(email == null ? "Dữ liệu chưa được sao lưu, gỡ app là mất."
                : "Kho được lưu theo tài khoản. Khi mất mạng bạn vẫn xem và sửa được, có mạng app tự cập nhật.");
        view.accountAction.setText(email == null ? "Đăng nhập hoặc tạo tài khoản" : "Đăng xuất");
        view.taste.setText(CookFragment.describe(kitchen, "Chưa khai gì, app gợi ý mọi món."));
        List<String> liked = new ArrayList<>(), disliked = new ArrayList<>();
        for (Map.Entry<String, Integer> e : kitchen.ratings().entrySet()) {
            if (kitchen.catalog.recipe(e.getKey()) == null) continue;
            (e.getValue() > 0 ? liked : disliked).add(kitchen.catalog.recipe(e.getKey()).name);
        }
        String rated = (liked.isEmpty() ? "" : "Thích: " + String.join(", ", liked) + ".")
                + (liked.isEmpty() || disliked.isEmpty() ? "" : "\n")
                + (disliked.isEmpty() ? "" : "Không hợp: " + String.join(", ", disliked) + ".");
        Ui.show(view.ratedTitle, !rated.isEmpty());
        Ui.text(view.rated, rated);
        renderNotify();
    }

    private void renderNotify() {
        view.notify.setOnCheckedChangeListener(null);
        view.notify.setChecked(Reminders.isEnabled(requireContext()));
        view.notify.setOnCheckedChangeListener((v, on) -> {
            Reminders.setEnabled(requireContext(), on);
            if (on) requestNotify();
            renderNotify();
        });
        boolean blocked = Reminders.isEnabled(requireContext()) && !Notifier.allowed(requireContext());
        Ui.text(view.notifyNote, blocked
                ? "Điện thoại chưa cho phép FridgeMate gửi thông báo. Bấm vào đây để mở cài đặt." : null);
    }

    /** @return true khi đã được phép gửi ngay */
    private boolean requestNotify() {
        if (Notifier.allowed(requireContext())) return true;
        if (Build.VERSION.SDK_INT >= 33) askNotify.launch(Manifest.permission.POST_NOTIFICATIONS);
        return false;
    }

    private void testSoon() {
        List<Shelf.Group> soon = UseSoonWorker.onlySoon(kitchen.groups());
        if (soon.isEmpty()) host().message("Chưa có món nào cần dùng sớm để nhắc");
        else if (requestNotify()) Notifier.showSoon(requireContext(), soon, Dates.today());
        else host().message("Cho phép thông báo rồi bấm lại nhé");
    }

    private void testCook() {
        if (kitchen.pending() == null) host().message("Mở một công thức và bấm Nấu món này trước");
        else if (requestNotify()) {
            Notifier.showCook(requireContext(), kitchen.catalog.recipe(kitchen.pending().recipeId).name);
        } else host().message("Cho phép thông báo rồi bấm lại nhé");
    }

    private void confirmSample() {
        new MaterialAlertDialogBuilder(requireContext()).setTitle("Thay kho bằng dữ liệu mẫu?")
                .setMessage("Đồ trong tủ và danh sách mua hiện tại sẽ bị xóa, không lấy lại được.")
                .setPositiveButton("Thay", (d, i) -> {
                    Reminders.cancelCook(requireContext());
                    kitchen.loadSample();
                    host().openPantry(PantryFragment.ALL);
                })
                .setNegativeButton("Hủy", null).show();
    }

    private void confirmSignOut() {
        new MaterialAlertDialogBuilder(requireContext()).setTitle("Đăng xuất?")
                .setMessage("Kho vẫn được giữ trong tài khoản. Nếu đang mất mạng, hãy đợi có mạng để thay đổi mới kịp lưu.")
                .setPositiveButton("Đăng xuất", (d, i) -> {
                    Reminders.cancelCook(requireContext());
                    kitchen.signedOut();
                    Account.signOut(requireContext());
                    startActivity(new Intent(requireContext(), LoginActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                })
                .setNegativeButton("Ở lại", null).show();
    }
}
