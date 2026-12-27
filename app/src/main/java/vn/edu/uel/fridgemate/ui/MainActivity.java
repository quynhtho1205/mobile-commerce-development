package vn.edu.uel.fridgemate.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.navigation.NavigationBarView;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Account;
import vn.edu.uel.fridgemate.data.AppPrefs;
import vn.edu.uel.fridgemate.data.Draft;
import vn.edu.uel.fridgemate.databinding.ActivityMainBinding;
import vn.edu.uel.fridgemate.logic.Words;

/** Màn hình chính chứa năm tab. */
public class MainActivity extends BaseActivity {
    public static final String EXTRA_TAB = "tab";
    static final String EXTRA_MESSAGE = "message";
    private static final int[] TABS = {R.id.tab_today, R.id.tab_pantry, R.id.tab_cook, R.id.tab_shop, R.id.tab_me};

    private ActivityMainBinding view;
    private boolean askedTaste, keyboardOpen;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        if (!AppPrefs.introSeen(this)) {
            startActivity(new Intent(this, IntroActivity.class));
            finish();
            return;
        }
        if (Account.uid(this) == null && !Account.isGuest(this)) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        view = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(view.getRoot());
        for (NavigationBarView bar : new NavigationBarView[]{view.nav, view.rail}) {
            bar.setOnItemSelectedListener(item -> {
                showTab(item.getItemId());
                return true;
            });
        }
        view.add.setOnClickListener(v -> chooseHowToAdd());
        if (state == null) {
            bar().setSelectedItemId(getIntent().getIntExtra(EXTRA_TAB, R.id.tab_today));
            greet(getIntent());
        }
    }

    @Override
    protected void onRestoreInstanceState(Bundle state) {
        super.onRestoreInstanceState(state);
        if (view != null) showTab(bar().getSelectedItemId());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        int tab = intent.getIntExtra(EXTRA_TAB, 0);
        // Vừa cất món xong thì bỏ bộ lọc cũ, kẻo món mới không hiện ra.
        if (tab == R.id.tab_pantry) openPantry(PantryFragment.ALL);
        else if (tab != 0) openTab(tab);
        greet(intent);
    }

    private void greet(Intent intent) {
        String text = intent.getStringExtra(EXTRA_MESSAGE);
        if (text != null) message(text);
    }

    @Override
    protected void render() {
        if (view == null || askedTaste || !kitchen.needsTaste()) return;
        askedTaste = true;
        startActivity(new Intent(this, TasteActivity.class).putExtra(TasteActivity.EXTRA_FIRST, true));
    }

    /** Màn hình ngang thấp nên năm tab chuyển sang cột bên trái. */
    private NavigationBarView bar() {
        return isLandscape() ? view.rail : view.nav;
    }

    @Override
    protected void onRotate(boolean landscape) {
        if (view == null) return;
        int tab = (landscape ? view.nav : view.rail).getSelectedItemId();
        Ui.show(view.rail, landscape);
        Ui.show(view.nav, !landscape && !keyboardOpen);
        if (bar().getSelectedItemId() != tab) bar().getMenu().findItem(tab).setChecked(true);
        ViewGroup.MarginLayoutParams p = (ViewGroup.MarginLayoutParams) view.add.getLayoutParams();
        p.bottomMargin = Math.round((landscape ? 16 : 96) * getResources().getDisplayMetrics().density);
        view.add.setLayoutParams(p);
    }

    /** Cột tab đã chiếm một phần chiều ngang nên không chừa trống thêm. */
    @Override
    protected int maxWidth() {
        return Integer.MAX_VALUE / 4;
    }

    void openTab(int tab) {
        bar().setSelectedItemId(tab);
    }

    void openPantry(int filter) {
        openTab(R.id.tab_pantry);
        getSupportFragmentManager().executePendingTransactions();
        Fragment f = getSupportFragmentManager().findFragmentByTag(String.valueOf(R.id.tab_pantry));
        if (f instanceof PantryFragment) ((PantryFragment) f).filterBy(filter);
    }

    private void showTab(int tab) {
        FragmentTransaction t = getSupportFragmentManager().beginTransaction();
        for (int id : TABS) {
            Fragment f = getSupportFragmentManager().findFragmentByTag(String.valueOf(id));
            if (id == tab) {
                if (f == null) t.add(R.id.content, create(id), String.valueOf(id));
                else t.show(f);
            } else if (f != null) t.hide(f);
        }
        t.commit();
        showAdd(tab);
    }

    /** Khi gõ tìm món, nút Thêm món và thanh năm tab che mất kết quả nên ẩn đi tới lúc đóng bàn phím. */
    @Override
    protected void onKeyboard(boolean open) {
        if (keyboardOpen == open) return;
        keyboardOpen = open;
        Ui.show(view.nav, !open && !isLandscape());
        Fragment pantry = getSupportFragmentManager().findFragmentByTag(String.valueOf(R.id.tab_pantry));
        if (pantry instanceof PantryFragment) ((PantryFragment) pantry).onKeyboard(open);
        showAdd(bar().getSelectedItemId());
    }

    @Override
    View bottomBar() {
        if (view.add.getVisibility() == View.VISIBLE) return view.add;
        return view.nav.getVisibility() == View.VISIBLE ? view.nav : null;
    }

    private void showAdd(int tab) {
        Ui.show(view.add, !keyboardOpen && (tab == R.id.tab_today || tab == R.id.tab_pantry));
    }

    /** Đang cuộn hoặc chữ lớn thì nút Thêm món thu lại còn dấu cộng để đỡ che nội dung. */
    void shrinkAdd(boolean small) {
        if (small || AdaptiveRow.isLargeText(this)) view.add.shrink();
        else view.add.extend();
    }

    private static Fragment create(int tab) {
        if (tab == R.id.tab_pantry) return new PantryFragment();
        if (tab == R.id.tab_cook) return new CookFragment();
        if (tab == R.id.tab_shop) return new ShopFragment();
        if (tab == R.id.tab_me) return new MeFragment();
        return new TodayFragment();
    }

    private void chooseHowToAdd() {
        String[] ways = Words.list(R.array.add_ways);
        new MaterialAlertDialogBuilder(this).setTitle(Words.get(R.string.add_title))
                .setItems(ways, (d, i) -> {
                    if (i == 2) addByHand();
                    else scan(i == 1);
                }).show();
    }

    void scan(boolean receipt) {
        startActivity(new Intent(this, ScanActivity.class).putExtra(ScanActivity.EXTRA_RECEIPT, receipt));
    }

    void addByHand() {
        kitchen.draft = new Draft(Draft.Source.MANUAL);
        startActivity(new Intent(this, ReviewActivity.class));
    }
}
