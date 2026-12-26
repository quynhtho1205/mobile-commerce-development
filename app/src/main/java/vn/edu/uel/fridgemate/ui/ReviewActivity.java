package vn.edu.uel.fridgemate.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Draft;
import vn.edu.uel.fridgemate.databinding.ActivityReviewBinding;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.model.BuyItem;
import vn.edu.uel.fridgemate.model.Food;
import vn.edu.uel.fridgemate.model.FoodLot;
import vn.edu.uel.fridgemate.model.Order;

/** Xem và sửa danh sách món trước khi cất vào kho. */
public class ReviewActivity extends BaseActivity {
    private ActivityReviewBinding view;
    private final RowAdapter list = new RowAdapter();
    /** Các món người dùng đã tự sửa ngày, câu trả lời chung không đè lên nữa. */
    private final Set<String> datesEdited = new HashSet<>();
    private Draft draft;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        view = ActivityReviewBinding.inflate(getLayoutInflater());
        setContentView(view.getRoot());
        draft = kitchen.draft;
        if (draft == null) {
            // Android đã đóng app khi đang ở nền, danh sách tạm không còn.
            finish();
            return;
        }
        boolean fridge = draft.source == Draft.Source.FRIDGE;
        view.title.setText(draft.source == Draft.Source.MANUAL ? "Thêm món" : "Xem lại trước khi cất");
        view.list.setAdapter(list);
        Ui.show(view.sampleNote, draft.sample);
        Ui.show(view.whenBox, fridge);
        view.add.setText(draft.source == Draft.Source.MANUAL ? "Thêm món nữa" : "Thêm món còn sót");
        view.add.setOnClickListener(v -> addLot());
        view.save.setOnClickListener(v -> save());
        if (fridge) {
            when("Hôm nay", 0);
            when("Khoảng 3 ngày trước", 3);
            Ui.chip(view.when, "Không nhớ", draft.boughtUnknown, on -> {
                if (on) boughtAll(null);
            });
        }
        if (state == null && draft.source == Draft.Source.MANUAL && draft.lots.isEmpty()) addLot();
    }

    private void when(String label, int daysAgo) {
        Ui.chip(view.when, label, Objects.equals(draft.boughtDaysAgo, daysAgo), on -> {
            if (on) boughtAll(daysAgo);
        });
    }

    private void boughtAll(Integer daysAgo) {
        draft.boughtDaysAgo = daysAgo;
        draft.boughtUnknown = daysAgo == null;
        for (FoodLot l : draft.lots) {
            if (datesEdited.contains(l.id)) continue;
            l.bought = defaultBought();
            kitchen.shelf.estimate(l);
        }
        render();
    }

    private Long defaultBought() {
        if (draft.source != Draft.Source.FRIDGE) return Dates.today();
        return draft.boughtDaysAgo == null ? null : Long.valueOf(Dates.today() - draft.boughtDaysAgo);
    }

    private void addLot() {
        LotSheet.show(this, kitchen.newLot("", defaultBought()), lot -> {
            draft.lots.add(lot);
            datesEdited.add(lot.id);
            render();
        }, null);
    }

    private void edit(FoodLot old) {
        LotSheet.show(this, old, lot -> {
            draft.lots.set(draft.lots.indexOf(old), lot);
            if (!Objects.equals(old.bought, lot.bought) || !old.expirySource.equals(lot.expirySource)) datesEdited.add(lot.id);
            render();
        }, () -> {
            draft.lots.remove(old);
            render();
        });
    }

    @Override
    protected void render() {
        if (draft == null) return;
        List<RowItem> rows = new ArrayList<>();
        boolean unanswered = isUnanswered(), missingQty = false;
        for (FoodLot l : draft.lots) {
            missingQty |= l.qty == null;
            Shelf.Group same = kitchen.group(kitchen.shelf.key(l));
            RowItem row = RowItem.of(l.name).icon(kitchen.catalog.iconFor(l.name, l.category), false)
                    .subtitle(Text.capital(Text.amount(l.qty, l.unit)) + ", " + Text.lower(Food.PLACES[l.place])
                            + (l.expires == null ? "" : "\nHạn " + Dates.day(l.expires) + " (" + Shelf.sourceName(l) + ")"))
                    .click(() -> edit(l));
            if (same != null) {
                row.note("Trong tủ đang có " + Shelf.totalAmount(same.lots) + ". Món này được ghi thành lần mua riêng.");
            }
            if (!unanswered || datesEdited.contains(l.id)) {
                row.tag(kitchen.shelf.timeLeft(l, Dates.today()), kitchen.shelf.status(l, Dates.today()));
            }
            rows.add(row);
        }
        list.submit(rows);
        Ui.text(view.note, draft.lots.isEmpty() ? "Chưa có món nào để cất."
                : missingQty ? "Bấm vào từng món để thêm số lượng nếu bạn biết. Để trống vẫn lưu được." : "Bấm vào món để sửa.");
        view.save.setEnabled(!draft.lots.isEmpty());
        view.save.setText(draft.lots.isEmpty() ? "Lưu vào tủ" : "Lưu " + draft.lots.size() + " món vào tủ");
    }

    private boolean isUnanswered() {
        return draft.source == Draft.Source.FRIDGE && draft.boughtDaysAgo == null && !draft.boughtUnknown;
    }

    private void save() {
        if (isUnanswered()) {
            message("Chọn các món này mua khi nào, không nhớ cũng được");
            view.whenBox.getParent().requestChildFocus(view.whenBox, view.whenBox);
            return;
        }
        kitchen.saveLots(draft.lots);
        for (FoodLot l : draft.lots) kitchen.justStored.add(kitchen.shelf.key(l));
        if (draft.source == Draft.Source.SHOPPING) {
            List<BuyItem> done = new ArrayList<>();
            for (BuyItem b : kitchen.buys()) if (b.done) done.add(b);
            kitchen.removeBuys(done);
        }
        Order order = kitchen.order(draft.orderId);
        if (order != null) {
            order.status = Order.STORED;
            kitchen.saveOrder(order);
        }
        int count = draft.lots.size();
        kitchen.draft = null;
        startActivity(new Intent(this, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, R.id.tab_pantry)
                .putExtra(MainActivity.EXTRA_MESSAGE, "Đã cất " + count + " món vào tủ")
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
        finish();
    }
}
