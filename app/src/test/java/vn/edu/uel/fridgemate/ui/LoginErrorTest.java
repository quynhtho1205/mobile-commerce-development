package vn.edu.uel.fridgemate.ui;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.net.UnknownHostException;
import java.util.concurrent.CancellationException;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/** Lỗi đăng nhập phải nói rõ người dùng cần làm gì. */
@RunWith(RobolectricTestRunner.class)
public class LoginErrorTest {
    @Test
    public void everyErrorHasAPlainExplanation() {
        assertTrue(LoginActivity.explain(new FirebaseNetworkException("x")).startsWith("Máy đang không có mạng"));
        assertTrue(LoginActivity.explain(new FirebaseTooManyRequestsException("x")).contains("đợi vài phút"));
        assertTrue(LoginActivity.explain(new FirebaseAuthInvalidCredentialsException("X", "x")).contains("chưa đúng"));
        assertTrue(LoginActivity.explain(new FirebaseAuthUserCollisionException("X", "x")).contains("đã có tài khoản"));
        assertTrue(LoginActivity.explain(null).startsWith("Mình chưa làm được"));
    }

    @Test
    public void newPasswordsMustBeStrong() {
        for (String good : new String[]{"Abcdef1!", "Bepnha@Tui", "Mậtkhẩu#"}) assertTrue(good, LoginActivity.isStrong(good));
        for (String bad : new String[]{"", "Abc1!", "abcdef1!", "ABCDEF1!", "Abcdefg1", "Abc defg"}) assertFalse(bad, LoginActivity.isStrong(bad));
    }

    @Test
    public void scanErrorsNameTheRealCause() {
        assertTrue(ScanActivity.explain(new RuntimeException("x", new UnknownHostException("h"))).contains("kiểm tra mạng"));
        assertTrue(ScanActivity.explain(new CancellationException()).contains("kiểm tra mạng"));
        assertTrue(ScanActivity.explain(new RuntimeException("Firebase App Check token is invalid.")).contains("mã App Check"));
        assertFalse(ScanActivity.explain(new RuntimeException("model not found")).contains("mạng"));
    }
}
