package vn.edu.uel.fridgemate.notify;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.concurrent.Executors;

/** Nhận nút "Chưa nấu" trên thông báo: bỏ lời nhắc, giữ nguyên kho, không cần mở app. */
public class CookAnswerReceiver extends BroadcastReceiver {
    static final String NOT_COOKED = "vn.edu.uel.fridgemate.NOT_COOKED";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!NOT_COOKED.equals(intent.getAction())) return;
        Reminders.cancelCook(context);
        PendingResult result = goAsync();
        Executors.newSingleThreadExecutor().execute(() -> {
            KitchenReader.read(context, k -> {
                k.setPending(null);
                return true;
            });
            result.finish();
        });
    }
}
