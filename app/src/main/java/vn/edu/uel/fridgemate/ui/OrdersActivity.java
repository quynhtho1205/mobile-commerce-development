package vn.edu.uel.fridgemate.ui;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import vn.edu.uel.fridgemate.data.Draft;
import vn.edu.uel.fridgemate.databinding.ActivityOrdersBinding;
import vn.edu.uel.fridgemate.databinding.RowOrderBinding;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.model.FoodLot;
import vn.edu.uel.fridgemate.model.Order;

/** Các đơn đặt thử: nhận hàng để cất vào tủ, hoặc hủy để trả món về danh sách mua. */
public class OrdersActivity extends BaseActivity {
    private ActivityOrdersBinding view;
    private final OrderAdapter list = new OrderAdapter();

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        view = ActivityOrdersBinding.inflate(getLayoutInflater());
        setContentView(view.getRoot());
        view.list.setAdapter(list);
    }

    @Override
    protected void render() {
        list.submit(kitchen.orders());
        Ui.show(view.empty, kitchen.orders().isEmpty());
    }

    private void receive(Order o) {
        Draft draft = new Draft(Draft.Source.ORDER);
        draft.orderId = o.id;
        for (Order.Line l : o.lines) {
            FoodLot lot = kitchen.newLot(l.name, Dates.today());
            lot.qty = l.qty;
            lot.unit = l.unit;
            draft.lots.add(lot);
        }
        kitchen.draft = draft;
        startActivity(new Intent(this, ReviewActivity.class));
    }

    private void cancel(Order o) {
        new MaterialAlertDialogBuilder(this).setTitle("Hủy đơn ở " + o.storeName + "?")
                .setMessage("Các món trong đơn sẽ quay lại danh sách mua.")
                .setPositiveButton("Hủy đơn", (d, i) -> {
                    o.status = Order.CANCELLED;
                    kitchen.saveOrder(o);
                    for (Order.Line l : o.lines) kitchen.addBuy(l.name, l.qty, l.unit);
                })
                .setNegativeButton("Giữ đơn", null).show();
    }

    private class OrderAdapter extends RecyclerView.Adapter<OrderHolder> {
        private List<Order> orders = new ArrayList<>();

        @SuppressLint("NotifyDataSetChanged") // Danh sách ngắn.
        void submit(List<Order> next) {
            orders = new ArrayList<>(next);
            notifyDataSetChanged();
        }

        @Override
        public int getItemCount() {
            return orders.size();
        }

        @NonNull
        @Override
        public OrderHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new OrderHolder(RowOrderBinding.inflate(getLayoutInflater(), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull OrderHolder holder, int position) {
            Order o = orders.get(position);
            RowOrderBinding v = holder.view;
            boolean open = Order.PLACED.equals(o.status);
            String state = open ? "Đã đặt thử" : Order.STORED.equals(o.status) ? "Đã cất vào tủ" : "Đã hủy";
            long day = Instant.ofEpochMilli(o.placed).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay();
            v.store.setText(o.storeName);
            v.total.setText(Text.money(o.total()));
            v.meta.setText(state + " ngày " + Dates.day(day) + ", gồm phí giao " + Text.money(o.fee)
                    + "\nNhận " + Text.lower(o.slot) + " tại " + o.address);
            StringBuilder lines = new StringBuilder();
            for (Order.Line l : o.lines) {
                lines.append(lines.length() == 0 ? "" : "\n").append(l.name).append(", ").append(Text.amount(l.qty, l.unit));
            }
            v.lines.setText(lines);
            Ui.show(v.receive, open);
            Ui.show(v.cancel, open);
            v.receive.setOnClickListener(x -> receive(o));
            v.cancel.setOnClickListener(x -> cancel(o));
        }
    }

    private static class OrderHolder extends RecyclerView.ViewHolder {
        final RowOrderBinding view;

        OrderHolder(RowOrderBinding view) {
            super(view.getRoot());
            this.view = view;
        }
    }
}
