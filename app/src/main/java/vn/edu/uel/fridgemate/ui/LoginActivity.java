package vn.edu.uel.fridgemate.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;

import androidx.annotation.Nullable;

import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Account;
import vn.edu.uel.fridgemate.databinding.ActivityLoginBinding;

/** Đăng nhập, tạo tài khoản, hoặc dùng thử trên máy. */
public class LoginActivity extends BaseActivity {
    private ActivityLoginBinding view;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        view = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(view.getRoot());
        boolean ready = Account.firebaseReady(this);
        view.signIn.setEnabled(ready);
        view.register.setEnabled(ready);
        view.forgot.setEnabled(ready);
        if (!ready) say("Bản này chưa nối Firebase nên chưa đăng nhập được. Bạn vẫn dùng thử được đầy đủ trên máy.");
        view.signIn.setOnClickListener(v -> submit(false));
        view.register.setOnClickListener(v -> submit(true));
        view.forgot.setOnClickListener(v -> resetPassword());
        view.guest.setOnClickListener(v -> {
            boolean alreadyGuest = Account.isGuest(this);
            Account.setGuest(this, true);
            if (!alreadyGuest) kitchen.signedOut();
            enter();
        });
    }

    @Override
    protected void render() { }

    private String email() {
        String email = String.valueOf(view.email.getText()).trim();
        boolean ok = Patterns.EMAIL_ADDRESS.matcher(email).matches();
        Ui.error(view.emailBox, ok ? null : "Nhập email đúng dạng ten@vidu.com");
        return ok ? email : null;
    }

    private void submit(boolean register) {
        String email = email(), password = String.valueOf(view.password.getText());
        boolean longEnough = password.length() >= 6;
        Ui.error(view.passwordBox, longEnough ? null : "Mật khẩu cần ít nhất 6 ký tự");
        if (email == null || !longEnough) return;
        busy(true);
        FirebaseAuth auth = FirebaseAuth.getInstance();
        Task<AuthResult> task = register ? auth.createUserWithEmailAndPassword(email, password)
                : auth.signInWithEmailAndPassword(email, password);
        task.addOnCompleteListener(this, t -> {
            busy(false);
            if (!t.isSuccessful()) {
                say(explain(t.getException()));
                return;
            }
            Account.setGuest(this, false);
            kitchen.signedIn(Account.uid(this));
            enter();
        });
    }

    private void resetPassword() {
        String email = email();
        if (email == null) return;
        busy(true);
        FirebaseAuth.getInstance().sendPasswordResetEmail(email).addOnCompleteListener(this, t -> {
            busy(false);
            say(t.isSuccessful() ? "Nếu email này có tài khoản, thư đặt lại mật khẩu đã được gửi."
                    : explain(t.getException()));
        });
    }

    static String explain(Exception e) {
        if (e instanceof FirebaseNetworkException) return "Không có mạng. Kiểm tra kết nối rồi thử lại, hoặc dùng thử trên máy.";
        if (e instanceof FirebaseTooManyRequestsException) return "Bạn thử quá nhiều lần. Đợi vài phút rồi thử lại.";
        if (e instanceof FirebaseAuthWeakPasswordException) return "Mật khẩu quá dễ đoán, chọn mật khẩu dài hơn.";
        if (e instanceof FirebaseAuthUserCollisionException) return "Email này đã có tài khoản. Bấm Đăng nhập.";
        if (e instanceof FirebaseAuthInvalidUserException || e instanceof FirebaseAuthInvalidCredentialsException) {
            return "Email hoặc mật khẩu chưa đúng.";
        }
        return "Chưa thực hiện được. Thử lại sau ít phút.";
    }

    private void enter() {
        startActivity(new Intent(this, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, R.id.tab_today)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }

    private void say(String text) {
        Ui.text(view.message, text);
    }

    private void busy(boolean on) {
        Ui.show(view.progress, on);
        if (on) say(null);
        view.signIn.setEnabled(!on);
        view.register.setEnabled(!on);
        view.forgot.setEnabled(!on);
        view.guest.setEnabled(!on);
    }
}
