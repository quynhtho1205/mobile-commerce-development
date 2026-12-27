package vn.edu.uel.fridgemate.ui;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.AppPrefs;
import vn.edu.uel.fridgemate.databinding.ActivityIntroBinding;
import vn.edu.uel.fridgemate.databinding.PageIntroBinding;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Words;

/** Ba trang giới thiệu, tự mở một lần khi dùng app lần đầu. Mở lại được từ tab Của tôi. */
public class IntroActivity extends BaseActivity {
    static final int PAGES = 3;
    private static final int[] TITLES = {R.string.intro_1_title, R.string.intro_2_title, R.string.intro_3_title};
    private static final int[] TEXTS = {R.string.intro_1_text, R.string.intro_2_text, R.string.intro_3_text};
    private static final int[][] ICONS = {
            {R.drawable.food_rm, R.drawable.food_ga, R.drawable.food_sua},
            {R.drawable.food_ga, R.drawable.food_bc, R.drawable.food_cr},
            {R.drawable.food_trung, R.drawable.food_ht, R.drawable.food_bm}};

    private ActivityIntroBinding view;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        view = ActivityIntroBinding.inflate(getLayoutInflater());
        setContentView(view.getRoot());
        view.pages.setAdapter(new Pages());
        view.pages.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                showPosition(position);
            }
        });
        showPosition(0);
        view.next.setOnClickListener(v -> {
            int page = view.pages.getCurrentItem();
            if (page == PAGES - 1) finishIntro();
            else view.pages.setCurrentItem(page + 1);
        });
        view.skip.setOnClickListener(v -> finishIntro());
        view.language.setOnClickListener(v -> {
            kitchen.setLanguage(Words.english() ? AppPrefs.VIETNAMESE : AppPrefs.ENGLISH);
            recreate();
        });
        view.language.setText(Words.get(Words.english() ? R.string.language_vi : R.string.language_en));
    }

    @Override
    protected void render() { }

    @Override
    protected void onRotate(boolean landscape) {
        Ui.sideBySide(view.buttons, landscape);
        RecyclerView.Adapter<?> pages = view.pages.getAdapter();
        if (pages != null) pages.notifyItemRangeChanged(0, PAGES);
    }

    private void showPosition(int page) {
        for (int i = 0; i < PAGES; i++) {
            view.dots.getChildAt(i).setBackgroundResource(i == page ? R.drawable.dot_on : R.drawable.dot_off);
        }
        view.dots.setContentDescription(Words.get(R.string.intro_page, page + 1, PAGES));
        boolean last = page == PAGES - 1;
        view.next.setText(Words.get(last ? R.string.intro_start : R.string.intro_next));
        view.skip.setVisibility(last ? View.INVISIBLE : View.VISIBLE);
    }

    private void finishIntro() {
        boolean first = !AppPrefs.introSeen(this);
        AppPrefs.setIntroSeen(this);
        if (first) startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    /** Nhãn trên mỗi món minh họa cho nội dung của trang. */
    private static void tags(PageIntroBinding v, int page) {
        String[] text = {Words.get(R.string.intro_have), Words.get(R.string.intro_have), Words.get(R.string.intro_have)};
        Shelf.Status[] status = {Shelf.Status.FRESH, Shelf.Status.FRESH, Shelf.Status.FRESH};
        if (page == 0) {
            int[] days = {1, 2, 5};
            for (int i = 0; i < days.length; i++) text[i] = Words.count(R.plurals.days_left, days[i]);
            status[0] = status[1] = Shelf.Status.SOON;
        } else if (page == 2) {
            text = new String[]{Words.get(R.string.intro_got), Words.get(R.string.intro_buy), Words.get(R.string.intro_buy)};
            status[1] = status[2] = Shelf.Status.CHECK;
        }
        Ui.tag(v.tag1, text[0], Ui.color(status[0]), Ui.background(status[0]));
        Ui.tag(v.tag2, text[1], Ui.color(status[1]), Ui.background(status[1]));
        Ui.tag(v.tag3, text[2], Ui.color(status[2]), Ui.background(status[2]));
    }

    private static class Pages extends RecyclerView.Adapter<Pages.Page> {
        static class Page extends RecyclerView.ViewHolder {
            final PageIntroBinding view;

            Page(PageIntroBinding view) {
                super(view.getRoot());
                this.view = view;
            }
        }

        @NonNull
        @Override
        public Page onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new Page(PageIntroBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Page holder, int page) {
            PageIntroBinding v = holder.view;
            boolean landscape = v.getRoot().getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
            Ui.sideBySide(v.columns, landscape);
            fit(v, landscape);
            v.title.setText(Words.get(TITLES[page]));
            v.text.setText(Words.get(TEXTS[page]));
            v.icon1.setImageResource(ICONS[page][0]);
            v.icon2.setImageResource(ICONS[page][1]);
            v.icon3.setImageResource(ICONS[page][2]);
            tags(v, page);
        }

        /** Xoay ngang thì chiều cao còn rất ít, nên thu hình và khoảng trống lại để chữ không bị khuất. */
        private static void fit(PageIntroBinding v, boolean landscape) {
            float dp = v.getRoot().getResources().getDisplayMetrics().density;
            v.picture.setPadding(0, Math.round((landscape ? 8 : 40) * dp), 0, 0);
            ((ViewGroup.MarginLayoutParams) v.title.getLayoutParams()).topMargin = Math.round((landscape ? 0 : 36) * dp);
            for (ImageView icon : new ImageView[]{v.icon1, v.icon2, v.icon3}) {
                icon.getLayoutParams().width = icon.getLayoutParams().height = Math.round((landscape ? 64 : 92) * dp);
            }
            v.getRoot().requestLayout();
        }

        @Override
        public int getItemCount() {
            return PAGES;
        }
    }
}
