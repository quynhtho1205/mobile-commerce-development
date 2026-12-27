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
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Account;
import vn.edu.uel.fridgemate.data.AppPrefs;
import vn.edu.uel.fridgemate.databinding.FragmentMeBinding;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Words;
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
        view.intro.setOnClickListener(v -> startActivity(new Intent(requireContext(), IntroActivity.class)));
        addLanguages();
        addThemes();
        view.about.setText(Words.get(R.string.about));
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
        view.account.setText(email == null ? Words.get(R.string.guest_account) : email);
        view.accountNote.setText(email == null ? Words.get(R.string.guest_note)
                : Words.get(R.string.account_note));
        view.accountAction.setText(email == null ? Words.get(R.string.sign_in_or_up) : Words.get(R.string.sign_out));
        view.taste.setText(CookFragment.describe(kitchen, Words.get(R.string.taste_nothing)));
        List<String> liked = new ArrayList<>(), disliked = new ArrayList<>();
        for (Map.Entry<String, Integer> e : kitchen.ratings().entrySet()) {
            if (kitchen.catalog.recipe(e.getKey()) == null) continue;
            (e.getValue() > 0 ? liked : disliked).add(kitchen.catalog.recipe(e.getKey()).name);
        }
        String rated = (liked.isEmpty() ? "" : Words.get(R.string.rated_liked, String.join(", ", liked)))
                + (liked.isEmpty() || disliked.isEmpty() ? "" : "\n")
                + (disliked.isEmpty() ? "" : Words.get(R.string.rated_disliked, String.join(", ", disliked)));
        Ui.show(view.ratedTitle, !rated.isEmpty());
        Ui.text(view.rated, rated);
        renderNotify();
    }

    private void addLanguages() {
        String now = AppPrefs.language(requireContext());
        language(Words.get(R.string.language_vi), AppPrefs.VIETNAMESE, now);
        language(Words.get(R.string.language_en), AppPrefs.ENGLISH, now);
    }

    private void language(String label, String code, String now) {
        Ui.chip(view.language, label, code.equals(now), on -> {
            if (!on) return;
            kitchen.setLanguage(code);
            // Mở lại từ đầu để không còn chữ của ngôn ngữ cũ trong các ô đã được Android nhớ.
            startActivity(new Intent(requireContext(), MainActivity.class).putExtra(MainActivity.EXTRA_TAB, R.id.tab_me)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        });
    }

    private void addThemes() {
        int now = AppPrefs.nightMode(requireContext());
        int[] names = {R.string.theme_system, R.string.theme_light, R.string.theme_dark};
        int[] modes = {AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.MODE_NIGHT_YES};
        for (int i = 0; i < modes.length; i++) {
            int mode = modes[i];
            Ui.chip(view.theme, Words.get(names[i]), mode == now, on -> {
                if (!on || AppPrefs.nightMode(requireContext()) == mode) return;
                AppPrefs.setNightMode(requireContext(), mode);
                AppCompatDelegate.setDefaultNightMode(mode);
            });
        }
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
                ? Words.get(R.string.notify_blocked) : null);
    }

    /** @return true khi đã được phép gửi ngay */
    private boolean requestNotify() {
        if (Notifier.allowed(requireContext())) return true;
        if (Build.VERSION.SDK_INT >= 33) askNotify.launch(Manifest.permission.POST_NOTIFICATIONS);
        return false;
    }

    private void testSoon() {
        List<Shelf.Group> soon = UseSoonWorker.onlySoon(kitchen.groups());
        if (soon.isEmpty()) host().message(Words.get(R.string.nothing_soon));
        else if (requestNotify()) Notifier.showSoon(requireContext(), soon, Dates.today());
        else host().message(Words.get(R.string.allow_then_retry));
    }

    private void testCook() {
        if (kitchen.pending() == null) host().message(Words.get(R.string.cook_first));
        else if (requestNotify()) {
            Notifier.showCook(requireContext(), kitchen.catalog.recipe(kitchen.pending().recipeId).name);
        } else host().message(Words.get(R.string.allow_then_retry));
    }

    private void confirmSample() {
        new MaterialAlertDialogBuilder(requireContext()).setTitle(Words.get(R.string.sample_title))
                .setMessage(Words.get(R.string.sample_text))
                .setPositiveButton(Words.get(R.string.replace), (d, i) -> {
                    Reminders.cancelCook(requireContext());
                    kitchen.loadSample();
                    host().openPantry(PantryFragment.ALL);
                })
                .setNegativeButton(Words.get(R.string.cancel), null).show();
    }

    private void confirmSignOut() {
        new MaterialAlertDialogBuilder(requireContext()).setTitle(Words.get(R.string.sign_out_title))
                .setMessage(Words.get(R.string.sign_out_text))
                .setPositiveButton(Words.get(R.string.sign_out), (d, i) -> {
                    Reminders.cancelCook(requireContext());
                    kitchen.signedOut();
                    Account.signOut(requireContext());
                    startActivity(new Intent(requireContext(), LoginActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                })
                .setNegativeButton(Words.get(R.string.stay), null).show();
    }
}
