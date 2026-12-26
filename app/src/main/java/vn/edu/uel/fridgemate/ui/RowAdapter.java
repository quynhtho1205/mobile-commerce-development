package vn.edu.uel.fridgemate.ui;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import vn.edu.uel.fridgemate.databinding.RowHeaderBinding;
import vn.edu.uel.fridgemate.databinding.RowItemBinding;

/** Adapter dùng chung cho các danh sách trong app. */
public class RowAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int HEADER = 0, ITEM = 1;

    private List<RowItem> rows = new ArrayList<>();

    @SuppressLint("NotifyDataSetChanged") // Danh sách ngắn và thường đổi cả nội dung lẫn thứ tự.
    public void submit(List<RowItem> next) {
        rows = next;
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).header != null ? HEADER : ITEM;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return type == HEADER ? new HeaderHolder(RowHeaderBinding.inflate(inflater, parent, false))
                : new ItemHolder(RowItemBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        RowItem r = rows.get(position);
        if (holder instanceof HeaderHolder) ((HeaderHolder) holder).view.header.setText(r.header);
        else bind(((ItemHolder) holder).view, r);
    }

    private static void bind(RowItemBinding v, RowItem r) {
        v.icon.setVisibility(r.icon == null ? View.GONE : View.VISIBLE);
        if (r.icon != null) {
            v.icon.setImageResource(Ui.icon(v.icon.getContext(), r.icon));
            v.icon.setImageAlpha(r.faded ? 110 : 255);
        }
        v.title.setText(r.title);
        Ui.text(v.subtitle, r.subtitle);
        Ui.text(v.note, r.note);
        Ui.tag(v.tag, r.tag, r.tagColor, r.tagBackground);
        v.getRoot().setOnClickListener(r.onClick == null ? null : x -> r.onClick.run());
        v.getRoot().setClickable(r.onClick != null);
    }

    private static class HeaderHolder extends RecyclerView.ViewHolder {
        final RowHeaderBinding view;

        HeaderHolder(RowHeaderBinding view) {
            super(view.getRoot());
            this.view = view;
        }
    }

    private static class ItemHolder extends RecyclerView.ViewHolder {
        final RowItemBinding view;

        ItemHolder(RowItemBinding view) {
            super(view.getRoot());
            this.view = view;
        }
    }
}
