package vn.edu.uel.fridgemate.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.LongConsumer;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.Shelf;

/** Các thao tác giao diện lặp lại ở nhiều màn hình. */
final class Ui {
    private static final Map<String, Integer> ICONS = new HashMap<>();

    private Ui() { }

    /** Hình của món được chọn theo tên trong foods.json. */
    @SuppressLint("DiscouragedApi")
    static int icon(Context c, String name) {
        Integer id = ICONS.get(name);
        if (id == null) {
            id = c.getResources().getIdentifier("food_" + name, "drawable", c.getPackageName());
            if (id == 0) id = R.drawable.food_x;
            ICONS.put(name, id);
        }
        return id;
    }

    @ColorRes
    static int color(Shelf.Status s) {
        return s == Shelf.Status.SOON ? R.color.soon : s == Shelf.Status.CHECK ? R.color.check : R.color.fresh;
    }

    @ColorRes
    static int background(Shelf.Status s) {
        return s == Shelf.Status.SOON ? R.color.soon_soft : s == Shelf.Status.CHECK ? R.color.check_soft : R.color.fresh_soft;
    }

    static void show(View v, boolean visible) {
        v.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    /** Đặt chữ, ẩn hẳn khi không có gì để hiện. */
    static void text(TextView v, CharSequence s) {
        v.setText(s);
        show(v, s != null && s.length() > 0);
    }

    /** Báo lỗi dưới ô nhập, null thì bỏ lỗi và thu lại chỗ trống. */
    static void error(TextInputLayout box, String message) {
        box.setError(message);
        box.setErrorEnabled(message != null);
    }

    static void tag(TextView v, String s, @ColorRes int color, @ColorRes int background) {
        text(v, s);
        v.setTextColor(v.getContext().getColor(color));
        v.setBackgroundTintList(ColorStateList.valueOf(v.getContext().getColor(background)));
    }

    static void chip(ChipGroup group, String label, boolean checked, Consumer<Boolean> onChange) {
        Chip chip = new Chip(group.getContext(), null, com.google.android.material.R.attr.chipStyle);
        chip.setId(View.generateViewId());
        chip.setText(label);
        chip.setTextSize(15);
        chip.setTypeface(ResourcesCompat.getFont(group.getContext(), R.font.be_vietnam_pro));
        chip.setCheckable(true);
        chip.setCheckedIconVisible(false);
        chip.setChipBackgroundColorResource(R.color.chip_background);
        chip.setTextColor(group.getContext().getColorStateList(R.color.chip_text));
        chip.setEnsureMinTouchTargetSize(true);
        group.addView(chip);
        if (checked) group.check(chip.getId());
        chip.setOnCheckedChangeListener((v, on) -> onChange.accept(on));
    }

    /** Chip bật tắt một giá trị trong tập đã chọn. */
    static void toggle(ChipGroup group, String label, String value, Set<String> set, Runnable after) {
        chip(group, label, set.contains(value), on -> {
            if (on) set.add(value);
            else set.remove(value);
            after.run();
        });
    }

    /** Hai phần xếp chồng khi dọc, đứng cạnh nhau khi ngang. Phần có weight thì giãn theo chiều xếp. */
    static void sideBySide(LinearLayout box, boolean on) {
        if ((box.getOrientation() == LinearLayout.HORIZONTAL) == on) return;
        box.setOrientation(on ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        for (int i = 0; i < box.getChildCount(); i++) {
            View child = box.getChildAt(i);
            LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) child.getLayoutParams();
            if (on) child.setTag(R.id.portrait_params, new LinearLayout.LayoutParams(p));
            else p = (LinearLayout.LayoutParams) child.getTag(R.id.portrait_params);
            if (on) {
                p.height = p.weight > 0 ? ViewGroup.LayoutParams.MATCH_PARENT : ViewGroup.LayoutParams.WRAP_CONTENT;
                p.width = 0;
                p.weight = 1;
                p.topMargin = 0;
                if (i > 0) p.setMarginStart(Math.round(20 * box.getResources().getDisplayMetrics().density));
            }
            child.setLayoutParams(p);
        }
    }

    /** Ô chọn một trong nhiều mục. */
    static void menu(MaterialAutoCompleteTextView v, String[] items, int selected, IntConsumer onPick) {
        v.setSimpleItems(items);
        v.setText(items[selected], false);
        v.setOnItemClickListener((parent, view, position, id) -> onPick.accept(position));
    }

    static void onText(EditText v, Consumer<String> listener) {
        v.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) { }

            @Override
            public void afterTextChanged(Editable s) {
                listener.accept(s.toString());
            }
        });
    }

    static void pickDate(FragmentManager fm, String title, Long current, boolean pastOnly,
                         LongConsumer onPick) {
        long day = current == null ? Dates.today() : current;
        CalendarConstraints.Builder limits = new CalendarConstraints.Builder();
        if (pastOnly) limits.setValidator(DateValidatorPointBackward.before(TimeUnit.DAYS.toMillis(Dates.today())));
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(title).setCalendarConstraints(limits.build()).setSelection(TimeUnit.DAYS.toMillis(day)).build();
        picker.addOnPositiveButtonClickListener(ms -> onPick.accept(TimeUnit.MILLISECONDS.toDays(ms)));
        picker.show(fm, "date");
    }

    static int indexOf(String[] items, String value) {
        for (int i = 0; i < items.length; i++) if (items[i].equals(value)) return i;
        return 0;
    }
}
