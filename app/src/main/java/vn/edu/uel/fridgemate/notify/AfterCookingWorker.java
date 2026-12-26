package vn.edu.uel.fridgemate.notify;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

/** Sau giờ ăn thì hỏi người dùng đã nấu chưa. Không trả lời thì trang Hôm nay sẽ hỏi lại. */
public class AfterCookingWorker extends Worker {
    public AfterCookingWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context c = getApplicationContext();
        String name = KitchenReader.read(c, k -> k.pending() == null ? null
                : k.catalog.recipe(k.pending().recipeId).name);
        if (name != null) Notifier.showCook(c, name);
        return Result.success();
    }
}
