package vn.edu.uel.fridgemate.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.util.Patterns;
import android.view.View;

import androidx.annotation.NonNull;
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
import vn.edu.uel.fridgemate.logic.Words;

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
        if (!ready) say(Words.get(R.string.login_no_firebase));
        view.agree.setText(agreement());
        view.agree.setMovementMethod(LinkMovementMethod.getInstance());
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

    /** Câu đồng ý với hai tên trang bấm vào đọc được. */
    private CharSequence agreement() {
        String terms = Words.get(R.string.terms), privacy = Words.get(R.string.privacy);
        SpannableString text = new SpannableString(Words.get(R.string.policy_agree, terms, privacy));
        link(text, terms, true);
        link(text, privacy, false);
        return text;
    }

    private void link(SpannableString text, String name, boolean terms) {
        int at = text.toString().indexOf(name);
        text.setSpan(new ClickableSpan() {
            @Override
            public void onClick(@NonNull View v) {
                PolicyActivity.open(LoginActivity.this, terms);
            }
        }, at, at + name.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private String email() {
        String email = String.valueOf(view.email.getText()).trim();
        boolean ok = Patterns.EMAIL_ADDRESS.matcher(email).matches();
        Ui.error(view.emailBox, ok ? null : Words.get(R.string.error_email));
        return ok ? email : null;
    }

    private void submit(boolean register) {
        String email = email(), password = String.valueOf(view.password.getText());
        // Chỉ đòi mật khẩu mạnh lúc tạo tài khoản, để tài khoản cũ vẫn đăng nhập được.
        boolean ok = register ? isStrong(password) : !password.isEmpty();
        Ui.error(view.passwordBox, ok ? null
                : Words.get(register ? R.string.error_password : R.string.error_no_password));
        if (email == null || !ok) {
            // Không có trang đăng ký riêng nên người mới dễ bấm nút khi hai ô còn trống.
            say(register ? Words.get(R.string.register_hint) : null);
            return;
        }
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

    /** Ít nhất 8 ký tự, có chữ hoa, chữ thường và ký tự đặc biệt. */
    static boolean isStrong(String password) {
        boolean upper = false, lower = false, special = false;
        for (char c : password.toCharArray()) {
            upper |= Character.isUpperCase(c);
            lower |= Character.isLowerCase(c);
            special |= !Character.isLetterOrDigit(c) && !Character.isWhitespace(c);
        }
        return password.length() >= 8 && upper && lower && special;
    }

    private void resetPassword() {
        String email = email();
        if (email == null) return;
        busy(true);
        FirebaseAuth.getInstance().sendPasswordResetEmail(email).addOnCompleteListener(this, t -> {
            busy(false);
            say(t.isSuccessful() ? Words.get(R.string.reset_sent)
                    : explain(t.getException()));
        });
    }

    static String explain(Exception e) {
        if (e instanceof FirebaseNetworkException) return Words.get(R.string.error_offline);
        if (e instanceof FirebaseTooManyRequestsException) return Words.get(R.string.error_too_many);
        if (e instanceof FirebaseAuthWeakPasswordException) return Words.get(R.string.error_weak);
        if (e instanceof FirebaseAuthUserCollisionException) return Words.get(R.string.error_exists);
        if (e instanceof FirebaseAuthInvalidUserException || e instanceof FirebaseAuthInvalidCredentialsException) {
            return Words.get(R.string.error_wrong);
        }
        return Words.get(R.string.error_generic);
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
