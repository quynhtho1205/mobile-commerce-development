package vn.edu.uel.fridgemate.notify;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;

import vn.edu.uel.fridgemate.data.Account;
import vn.edu.uel.fridgemate.data.Kitchen;

/** Giúp luồng nền đọc dữ liệu bếp, vốn chỉ được đụng tới ở luồng giao diện. */
final class KitchenReader {
    private KitchenReader() { }

    /** @return null khi chưa đăng nhập hoặc dữ liệu chưa sẵn sàng */
    static <T> T read(Context context, Function<Kitchen, T> reader) {
        if (Account.uid(context) == null && !Account.isGuest(context)) return null;
        Kitchen kitchen = Kitchen.get(context);
        if (!kitchen.awaitReady()) return null;
        FutureTask<T> task = new FutureTask<>(() -> kitchen.isReady() ? reader.apply(kitchen) : null);
        new Handler(Looper.getMainLooper()).post(task);
        try {
            return task.get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (ExecutionException | TimeoutException e) {
            return null;
        }
    }
}
