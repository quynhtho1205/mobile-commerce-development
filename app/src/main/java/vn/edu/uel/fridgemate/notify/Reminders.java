package vn.edu.uel.fridgemate.notify;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.concurrent.TimeUnit;

import vn.edu.uel.fridgemate.model.Recipe;

/** Hẹn giờ các lời nhắc bằng WorkManager. */
public final class Reminders {
    private static final String DAILY = "use_soon_daily", COOK = "after_cooking";
    private static final String ENABLED = "enabled", LAST_DAY = "last_day";
    /** Nhắc lúc 17 giờ, trước giờ nấu bữa tối. */
    private static final LocalTime DAILY_TIME = LocalTime.of(17, 0);

    private Reminders() { }

    public static void scheduleDaily(Context c) {
        if (!isEnabled(c)) return;
        long delay = Duration.between(LocalDateTime.now(), next(LocalDateTime.now(), DAILY_TIME)).toMinutes();
        WorkManager.getInstance(c).enqueueUniquePeriodicWork(DAILY, ExistingPeriodicWorkPolicy.KEEP,
                new PeriodicWorkRequest.Builder(UseSoonWorker.class, 24, TimeUnit.HOURS)
                        .setInitialDelay(delay, TimeUnit.MINUTES).build());
    }

    public static boolean isEnabled(Context c) {
        return prefs(c).getBoolean(ENABLED, true);
    }

    public static void setEnabled(Context c, boolean on) {
        prefs(c).edit().putBoolean(ENABLED, on).apply();
        if (on) scheduleDaily(c);
        else WorkManager.getInstance(c).cancelUniqueWork(DAILY);
    }

    static boolean alreadySent(Context c, long today) {
        return prefs(c).getLong(LAST_DAY, -1) == today;
    }

    static void markSent(Context c, long today) {
        prefs(c).edit().putLong(LAST_DAY, today).apply();
    }

    public static void scheduleCook(Context c, String meal) {
        LocalDateTime now = LocalDateTime.now();
        long delay = Duration.between(now, askTime(meal, now)).toMinutes();
        WorkManager.getInstance(c).enqueueUniqueWork(COOK, ExistingWorkPolicy.REPLACE,
                new OneTimeWorkRequest.Builder(AfterCookingWorker.class)
                        .setInitialDelay(delay, TimeUnit.MINUTES).build());
    }

    public static void cancelCook(Context c) {
        WorkManager.getInstance(c).cancelUniqueWork(COOK);
        Notifier.cancelCook(c);
    }

    /** Sau giờ ăn dự kiến. Nếu giờ đó đã qua hoặc quá sát thì hỏi sau một tiếng rưỡi. */
    static LocalDateTime askTime(String meal, LocalDateTime now) {
        LocalTime after = Recipe.BREAKFAST.equals(meal) ? LocalTime.of(9, 0)
                : Recipe.LUNCH.equals(meal) ? LocalTime.of(13, 30) : LocalTime.of(20, 0);
        LocalDateTime at = now.toLocalDate().atTime(after);
        return at.isAfter(now.plusMinutes(30)) ? at : now.plusMinutes(90);
    }

    static LocalDateTime next(LocalDateTime now, LocalTime time) {
        LocalDateTime at = now.toLocalDate().atTime(time);
        return at.isAfter(now) ? at : at.plusDays(1);
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("reminders", Context.MODE_PRIVATE);
    }
}
