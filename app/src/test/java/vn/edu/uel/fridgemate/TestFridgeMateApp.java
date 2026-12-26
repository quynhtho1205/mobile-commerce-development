package vn.edu.uel.fridgemate;

import androidx.work.testing.WorkManagerTestInitHelper;

/** Robolectric tự dùng lớp này thay cho FridgeMateApp. WorkManager bản test không chạy việc nền thật. */
public class TestFridgeMateApp extends FridgeMateApp {
    @Override
    public void onCreate() {
        WorkManagerTestInitHelper.initializeTestWorkManager(this);
        super.onCreate();
    }
}
