package vn.edu.uel.fridgemate.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/** Trạng thái đăng nhập. App vẫn dùng được ở chế độ không tài khoản. */
public final class Account {
    private static final String GUEST = "guest";

    private Account() { }

    /** true khi project đã có google-services.json. */
    public static boolean firebaseReady(Context context) {
        return !FirebaseApp.getApps(context).isEmpty();
    }

    /** Mã người dùng, null khi chưa đăng nhập. */
    public static String uid(Context context) {
        FirebaseUser u = firebaseReady(context) ? FirebaseAuth.getInstance().getCurrentUser() : null;
        return u == null ? null : u.getUid();
    }

    public static String email(Context context) {
        FirebaseUser u = firebaseReady(context) ? FirebaseAuth.getInstance().getCurrentUser() : null;
        return u == null ? null : u.getEmail();
    }

    public static boolean isGuest(Context context) {
        return prefs(context).getBoolean(GUEST, false);
    }

    public static void setGuest(Context context, boolean guest) {
        prefs(context).edit().putBoolean(GUEST, guest).apply();
    }

    public static void signOut(Context context) {
        if (firebaseReady(context)) FirebaseAuth.getInstance().signOut();
        setGuest(context, false);
    }

    /** Xác nhận mật khẩu hiện tại rồi mới đổi, để người cầm nhờ máy không đổi được. */
    public static Task<Void> changePassword(String current, String changed) {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        return u.reauthenticate(EmailAuthProvider.getCredential(u.getEmail(), current))
                .onSuccessTask(done -> u.updatePassword(changed));
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("account", Context.MODE_PRIVATE);
    }
}
