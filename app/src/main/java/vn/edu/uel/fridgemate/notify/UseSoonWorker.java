package vn.edu.uel.fridgemate.notify;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.ArrayList;
import java.util.List;

import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.Shelf;

/** Mỗi ngày kiểm tra kho một lần, có món cần dùng sớm thì gửi một thông báo gộp. */
public class UseSoonWorker extends Worker {
    public UseSoonWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context c = getApplicationContext();
        long today = Dates.today();
        if (!Reminders.isEnabled(c) || Reminders.alreadySent(c, today)) return Result.success();
        List<Shelf.Group> soon = KitchenReader.read(c, k -> onlySoon(k.groups()));
        if (soon != null && !soon.isEmpty() && Notifier.showSoon(c, soon, today)) Reminders.markSent(c, today);
        return Result.success();
    }

    public static List<Shelf.Group> onlySoon(List<Shelf.Group> groups) {
        List<Shelf.Group> soon = new ArrayList<>();
        for (Shelf.Group g : groups) if (g.status == Shelf.Status.SOON) soon.add(g);
        return soon;
    }
}
