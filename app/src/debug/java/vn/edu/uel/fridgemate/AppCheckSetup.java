package vn.edu.uel.fridgemate;

import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;

/** Bản debug dùng mã gỡ lỗi của App Check, mã in ra Logcat để đăng ký trong Firebase Console. */
final class AppCheckSetup {
    private AppCheckSetup() { }

    static void install() {
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance());
    }
}
