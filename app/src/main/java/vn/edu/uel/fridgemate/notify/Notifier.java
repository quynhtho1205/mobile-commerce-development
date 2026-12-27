package vn.edu.uel.fridgemate.notify;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import java.util.List;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.logic.Shelf;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.ui.CookedActivity;
import vn.edu.uel.fridgemate.ui.MainActivity;

/** Tạo và hiện thông báo. */
public final class Notifier {
    static final int SOON_ID = 1, COOK_ID = 2;
    private static final String SOON = "use_soon", COOK = "after_cooking";

    private Notifier() { }

    public static void createChannels(Context c) {
        NotificationManager m = c.getSystemService(NotificationManager.class);
        m.createNotificationChannel(new NotificationChannel(SOON, Words.get(R.string.channel_soon), NotificationManager.IMPORTANCE_DEFAULT));
        m.createNotificationChannel(new NotificationChannel(COOK, Words.get(R.string.channel_cook), NotificationManager.IMPORTANCE_HIGH));
    }

    public static boolean allowed(Context c) {
        boolean granted = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(c,
                Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        return granted && NotificationManagerCompat.from(c).areNotificationsEnabled();
    }

    /** Gộp mọi món cần dùng sớm vào một thông báo. */
    public static String soonText(List<Shelf.Group> soon, long today) {
        Shelf.Group first = soon.get(0);
        Long bought = first.worst.bought;
        String text = bought != null && today > bought
                ? Words.count(R.plurals.soon_since, (int) (today - bought), first.name)
                : Words.get(R.string.soon_due, first.name);
        return soon.size() == 1 ? text : text + " "
                + Words.count(R.plurals.soon_more, soon.size() - 1);
    }

    public static boolean showSoon(Context c, List<Shelf.Group> soon, long today) {
        String text = soonText(soon, today);
        Intent open = new Intent(c, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, R.id.tab_cook)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return show(c, SOON_ID, new NotificationCompat.Builder(c, SOON)
                .setContentTitle(Words.get(R.string.status_soon))
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(activity(c, 10, open)));
    }

    public static boolean showCook(Context c, String recipeName) {
        Intent done = new Intent(c, CookedActivity.class).putExtra(CookedActivity.EXTRA_AUTO, true);
        Intent edit = new Intent(c, CookedActivity.class);
        PendingIntent no = PendingIntent.getBroadcast(c, 22, new Intent(c, CookAnswerReceiver.class)
                .setAction(CookAnswerReceiver.NOT_COOKED), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return show(c, COOK_ID, new NotificationCompat.Builder(c, COOK)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentTitle(Words.get(R.string.ask_cooked, recipeName))
                .setContentText(Words.get(R.string.ask_cooked_text))
                .setContentIntent(activity(c, 21, edit))
                .addAction(0, Words.get(R.string.cook_answer_done), activity(c, 20, done))
                .addAction(0, Words.get(R.string.cook_answer_edit), activity(c, 21, edit))
                .addAction(0, Words.get(R.string.cook_answer_no), no));
    }

    public static void cancelCook(Context c) {
        NotificationManagerCompat.from(c).cancel(COOK_ID);
    }

    private static PendingIntent activity(Context c, int code, Intent i) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, code, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** @return false khi người dùng chưa cho phép thông báo */
    private static boolean show(Context c, int id, NotificationCompat.Builder b) {
        if (!allowed(c)) return false;
        try {
            NotificationManagerCompat.from(c).notify(id, b.setSmallIcon(R.drawable.ic_notification)
                    .setColor(c.getColor(R.color.leaf)).setAutoCancel(true).build());
            return true;
        } catch (SecurityException e) {
            // Quyền có thể bị thu hồi ngay sau khi kiểm tra.
            return false;
        }
    }
}
