package vn.edu.uel.fridgemate.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;

import java.time.LocalDate;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.databinding.ActivityPolicyBinding;
import vn.edu.uel.fridgemate.databinding.RowPolicyBinding;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.Words;

/** Chính sách quyền riêng tư và Điều khoản sử dụng, mỗi phần một trang. */
public class PolicyActivity extends BaseActivity {
    private static final String EXTRA_TERMS = "terms";
    /** Đổi ngày này mỗi khi sửa nội dung. */
    private static final LocalDate UPDATED = LocalDate.of(2026, 12, 27);

    private ActivityPolicyBinding view;

    static void open(Context c, boolean terms) {
        c.startActivity(new Intent(c, PolicyActivity.class).putExtra(EXTRA_TERMS, terms));
    }

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        view = ActivityPolicyBinding.inflate(getLayoutInflater());
        setContentView(view.getRoot());
        boolean terms = getIntent().getBooleanExtra(EXTRA_TERMS, false);
        Ui.chip(view.pages, Words.get(R.string.privacy_short), !terms, on -> {
            if (on) show(false);
        });
        Ui.chip(view.pages, Words.get(R.string.terms_short), terms, on -> {
            if (on) show(true);
        });
        view.updated.setText(Words.get(R.string.policy_updated, Dates.full(UPDATED.toEpochDay())));
        show(terms);
    }

    @Override
    protected void render() { }

    private void show(boolean terms) {
        String[] titles = Words.list(terms ? R.array.terms_titles : R.array.privacy_titles);
        String[] texts = Words.list(terms ? R.array.terms_texts : R.array.privacy_texts);
        if (!terms) texts[texts.length - 1] += " " + contact();
        view.sections.removeAllViews();
        for (int i = 0; i < titles.length; i++) {
            RowPolicyBinding row = RowPolicyBinding.inflate(getLayoutInflater(), view.sections, true);
            row.title.setText((i + 1) + ". " + titles[i]);
            row.text.setText(texts[i]);
        }
        view.scroll.scrollTo(0, 0);
    }

    private static String contact() {
        String email = Words.get(R.string.contact_email);
        return email.isEmpty() ? Words.get(R.string.policy_no_contact) : Words.get(R.string.policy_contact, email);
    }
}
