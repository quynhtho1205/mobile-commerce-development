package vn.edu.uel.fridgemate.ui;

import android.content.Context;
import android.content.Intent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.AppPrefs;
import vn.edu.uel.fridgemate.data.Kitchen;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.model.Order;
import vn.edu.uel.fridgemate.notify.UseSoonWorker;

/** Các tin sau nút chuông: câu hỏi đã nấu chưa, món cần dùng sớm và đơn đặt thử đang chờ. */
final class Notices {
    /** Khóa không phụ thuộc ngôn ngữ, để biết tin nào đã xem. */
    private static class Notice {
        final String key;
        final RowItem row;

        Notice(String key, RowItem row) {
            this.key = key;
            this.row = row;
        }
    }

    private Notices() { }

    private static List<Notice> all(Context c, Kitchen k) {
        List<Notice> out = new ArrayList<>();
        if (k.pending() != null) {
            out.add(new Notice("cook:" + k.pending().recipeId + ":" + k.pending().meal,
                    RowItem.of(Words.get(R.string.ask_cooked, k.catalog.recipe(k.pending().recipeId).name))
                            .subtitle(Words.get(R.string.ask_cooked_text))
                            .click(() -> c.startActivity(new Intent(c, CookedActivity.class)))));
        }
        for (Shelf.Group g : UseSoonWorker.onlySoon(k.groups())) {
            out.add(new Notice("soon:" + g.key + ":" + g.worst.expires, RowItem.of(g.name).icon(g.icon, g.isLow())
                    .subtitle(Words.get(R.string.notice_soon, Shelf.sourceName(g.worst), Dates.day(g.worst.expires)))
                    .click(() -> ItemActivity.open(c, g.key))));
        }
        for (Order o : k.orders()) {
            if (!Order.PLACED.equals(o.status)) continue;
            out.add(new Notice("order:" + o.id, RowItem.of(Words.get(R.string.notice_order, o.storeName))
                    .subtitle(Words.get(R.string.notice_order_text, StoreActivity.slotName(o.slot)))
                    .click(() -> c.startActivity(new Intent(c, OrdersActivity.class)))));
        }
        return out;
    }

    static List<RowItem> rows(Context c, Kitchen k) {
        List<RowItem> out = new ArrayList<>();
        for (Notice n : all(c, k)) out.add(n.row);
        return out;
    }

    static boolean hasNew(Context c, Kitchen k) {
        Set<String> seen = AppPrefs.seenNotices(c);
        for (Notice n : all(c, k)) if (!seen.contains(n.key)) return true;
        return false;
    }

    /** Chỉ nhớ các tin đang có, tin cũ tự biến mất khỏi bộ nhớ. */
    static void markSeen(Context c, Kitchen k) {
        Set<String> keys = new HashSet<>();
        for (Notice n : all(c, k)) keys.add(n.key);
        AppPrefs.setSeenNotices(c, keys);
    }
}
