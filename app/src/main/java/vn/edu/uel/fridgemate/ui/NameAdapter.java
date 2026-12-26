package vn.edu.uel.fridgemate.ui;

import android.content.Context;
import android.widget.ArrayAdapter;
import android.widget.Filter;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

import vn.edu.uel.fridgemate.data.Catalog;
import vn.edu.uel.fridgemate.logic.Text;
import vn.edu.uel.fridgemate.model.Food;

/** Gợi ý tên món khi gõ, gõ không dấu vẫn tìm ra. */
final class NameAdapter extends ArrayAdapter<String> {
    private final List<String> all = new ArrayList<>();

    NameAdapter(Context context, Catalog catalog) {
        super(context, android.R.layout.simple_list_item_1, new ArrayList<>());
        for (Food f : catalog.foods()) all.add(f.name);
    }

    @NonNull
    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence typed) {
                String query = Text.plain(typed == null ? "" : typed.toString());
                List<String> found = new ArrayList<>();
                for (String name : all) if ((" " + Text.plain(name)).contains(" " + query)) found.add(name);
                FilterResults r = new FilterResults();
                r.values = found;
                r.count = found.size();
                return r;
            }

            @Override
            @SuppressWarnings("unchecked")
            protected void publishResults(CharSequence typed, FilterResults results) {
                clear();
                if (results.values != null) addAll((List<String>) results.values);
                notifyDataSetChanged();
            }
        };
    }
}
