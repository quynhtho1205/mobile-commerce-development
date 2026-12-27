package vn.edu.uel.fridgemate.ui;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Account;
import vn.edu.uel.fridgemate.databinding.ActivityPasswordBinding;
import vn.edu.uel.fridgemate.logic.Words;

/** Đổi mật khẩu của tài khoản đang đăng nhập. */
public class PasswordActivity extends BaseActivity {
    private ActivityPasswordBinding view;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        view = ActivityPasswordBinding.inflate(getLayoutInflater());
        setContentView(view.getRoot());
        view.save.setOnClickListener(v -> submit());
    }

    @Override
    protected void render() { }

    private void submit() {
        String current = String.valueOf(view.current.getText()), changed = String.valueOf(view.changed.getText());
        boolean hasCurrent = !current.isEmpty(), strong = LoginActivity.isStrong(changed);
        boolean different = !changed.equals(current), same = changed.contentEquals(String.valueOf(view.again.getText()));
        Ui.error(view.currentBox, hasCurrent ? null : Words.get(R.string.error_no_password));
        Ui.error(view.changedBox, !strong ? Words.get(R.string.error_password)
                : different ? null : Words.get(R.string.error_password_same));
        Ui.error(view.againBox, same ? null : Words.get(R.string.error_password_again));
        if (!hasCurrent || !strong || !different || !same) return;
        busy(true);
        Account.changePassword(current, changed).addOnCompleteListener(this, t -> {
            busy(false);
            if (t.isSuccessful()) {
                Toast.makeText(this, Words.get(R.string.password_changed), Toast.LENGTH_LONG).show();
                finish();
            } else explain(t.getException());
        });
    }

    private void explain(Exception e) {
        // Mật khẩu yếu cũng là một loại lỗi thông tin đăng nhập nên phải loại ra trước.
        if (e instanceof FirebaseAuthInvalidCredentialsException && !(e instanceof FirebaseAuthWeakPasswordException)) {
            Ui.error(view.currentBox, Words.get(R.string.error_password_current));
        } else Ui.text(view.message, LoginActivity.explain(e));
    }

    private void busy(boolean on) {
        Ui.show(view.progress, on);
        if (on) Ui.text(view.message, null);
        view.save.setEnabled(!on);
    }
}
