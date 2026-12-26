package vn.edu.uel.fridgemate;

import android.app.Application;

import vn.edu.uel.fridgemate.data.Account;
import vn.edu.uel.fridgemate.notify.Notifier;
import vn.edu.uel.fridgemate.notify.Reminders;

public class FridgeMateApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        if (Account.firebaseReady(this)) AppCheckSetup.install();
        Notifier.createChannels(this);
        Reminders.scheduleDaily(this);
    }
}
