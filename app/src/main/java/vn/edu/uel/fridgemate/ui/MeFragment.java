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
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Account;
import vn.edu.uel.fridgemate.data.AppPrefs;
import vn.edu.uel.fridgemate.databinding.FragmentMeBinding;
import vn.edu.uel.fridgemate.databinding.RowSettingBinding;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.notify.Notifier;
import vn.edu.uel.fridgemate.notify.Reminders;

/** Tab Của tôi: tài khoản và các dòng cài đặt, mỗi dòng ghi sẵn lựa chọn hiện tại. */
public class MeFragment extends BaseFragment {
    private static final String[] LANGUAGES = {AppPrefs.VIETNAMESE, AppPrefs.ENGLISH};
    private static final int[] LANGUAGE_NAMES = {R.string.language_vi, R.string.language_en};
    private static final int[] THEMES = {AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.MODE_NIGHT_YES};
    private static final int[] THEME_NAMES = {R.string.theme_system, R.string.theme_light, R.string.theme_dark};

    private FragmentMeBinding view;

    private final ActivityResultLauncher<String> askNotify = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (view != null) renderNotify();
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        view = FragmentMeBinding.inflate(inflater, parent, false);
        view.accountAction.setOnClickListener(v -> {
            if (Account.uid(requireContext()) != null) confirmSignOut();
            else startActivity(new Intent(requireContext(), LoginActivity.class));
        });
        view.notifyNote.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName())));
        setting(view.password, R.string.password_title, () -> startActivity(new Intent(requireContext(), PasswordActivity.class)));
        view.password.value.setText(Words.get(R.string.password_row));
        setting(view.taste, R.string.taste_title, () -> startActivity(new Intent(requireContext(), TasteActivity.class)));
        view.rated.title.setText(Words.get(R.string.me_rated_title));
        Ui.show(view.rated.arrow, false);
        setting(view.language, R.string.me_language, this::chooseLanguage);
        setting(view.theme, R.string.me_theme, this::chooseTheme);
        setting(view.intro, R.string.me_intro, () -> startActivity(new Intent(requireContext(), IntroActivity.class)));
        setting(view.demo, R.string.me_text_2, () -> startActivity(new Intent(requireContext(), DemoActivity.class)));
        setting(view.policy, R.string.policy_title, () -> PolicyActivity.open(requireContext(), false));
        view.policy.value.setText(Words.get(R.string.policy_row));
        setting(view.about, R.string.me_text_4, () -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(Words.get(R.string.me_text_4)).setMessage(Words.get(R.string.about))
                .setPositiveButton(Words.get(R.string.finish), null).show());
        view.language.value.setText(Words.get(LANGUAGE_NAMES[languageIndex()]));
        view.theme.value.setText(Words.get(THEME_NAMES[themeIndex()]));
        view.intro.value.setText(Words.get(R.string.me_intro_text));
        view.demo.value.setText(Words.get(R.string.me_demo_text));
        view.about.value.setText(Words.get(R.string.me_about_text));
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
        Ui.show(view.password.getRoot(), email != null);
        view.taste.value.setText(CookFragment.describe(kitchen, Words.get(R.string.taste_nothing)));
        List<String> liked = new ArrayList<>(), disliked = new ArrayList<>();
        for (Map.Entry<String, Integer> e : kitchen.ratings().entrySet()) {
            if (kitchen.catalog.recipe(e.getKey()) == null) continue;
            (e.getValue() > 0 ? liked : disliked).add(kitchen.catalog.recipe(e.getKey()).name);
        }
        String rated = (liked.isEmpty() ? "" : Words.get(R.string.rated_liked, String.join(", ", liked)))
                + (liked.isEmpty() || disliked.isEmpty() ? "" : "\n")
                + (disliked.isEmpty() ? "" : Words.get(R.string.rated_disliked, String.join(", ", disliked)));
        Ui.show(view.rated.getRoot(), !rated.isEmpty());
        view.rated.value.setText(rated);
        renderNotify();
    }

    private static void setting(RowSettingBinding row, int title, Runnable onClick) {
        row.title.setText(Words.get(title));
        row.getRoot().setOnClickListener(v -> onClick.run());
    }

    private int languageIndex() {
        return Arrays.asList(LANGUAGES).indexOf(AppPrefs.language(requireContext()));
    }

    private void chooseLanguage() {
        choose(R.string.me_language, LANGUAGE_NAMES, languageIndex(), i -> {
            kitchen.setLanguage(LANGUAGES[i]);
            // Mở lại từ đầu để không còn chữ của ngôn ngữ cũ trong các ô đã được Android nhớ.
            startActivity(new Intent(requireContext(), MainActivity.class).putExtra(MainActivity.EXTRA_TAB, R.id.tab_me)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        });
    }

    private int themeIndex() {
        int now = AppPrefs.nightMode(requireContext());
        for (int i = 0; i < THEMES.length; i++) if (THEMES[i] == now) return i;
        return 0;
    }

    private void chooseTheme() {
        choose(R.string.me_theme, THEME_NAMES, themeIndex(), i -> {
            AppPrefs.setNightMode(requireContext(), THEMES[i]);
            view.theme.value.setText(Words.get(THEME_NAMES[i]));
            AppCompatDelegate.setDefaultNightMode(THEMES[i]);
        });
    }

    /** Hỏi chọn một mục, chỉ gọi lại khi người dùng đổi sang mục khác. */
    private void choose(int title, int[] names, int now, IntConsumer onPick) {
        String[] items = new String[names.length];
        for (int i = 0; i < names.length; i++) items[i] = Words.get(names[i]);
        new MaterialAlertDialogBuilder(requireContext()).setTitle(Words.get(title))
                .setSingleChoiceItems(items, now, (d, i) -> {
                    d.dismiss();
                    if (i != now) onPick.accept(i);
                }).show();
    }

    private void renderNotify() {
        view.notify.setOnCheckedChangeListener(null);
        view.notify.setChecked(Reminders.isEnabled(requireContext()));
        view.notify.setOnCheckedChangeListener((v, on) -> {
            Reminders.setEnabled(requireContext(), on);
            if (on && !Notifier.allowed(requireContext()) && Build.VERSION.SDK_INT >= 33) {
                askNotify.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
            renderNotify();
        });
        boolean blocked = Reminders.isEnabled(requireContext()) && !Notifier.allowed(requireContext());
        Ui.text(view.notifyNote, blocked
                ? Words.get(R.string.notify_blocked) : null);
    }

    private void confirmSignOut() {
        new MaterialAlertDialogBuilder(requireContext()).setTitle(Words.get(R.string.sign_out_title))
                .setMessage(Words.get(R.string.sign_out_text))
                .setPositiveButton(Words.get(R.string.sign_out), (d, i) -> {
                    Reminders.cancelCook(requireContext());
                    kitchen.signedOut();
                    StoreActivity.forgetAddress(requireContext());
                    Account.signOut(requireContext());
                    startActivity(new Intent(requireContext(), LoginActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                })
                .setNegativeButton(Words.get(R.string.stay), null).show();
    }
}
