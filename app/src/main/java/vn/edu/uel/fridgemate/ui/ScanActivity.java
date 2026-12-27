package vn.edu.uel.fridgemate.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.ai.type.QuotaExceededException;
import com.google.firebase.ai.type.RequestTimeoutException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeoutException;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.data.Account;
import vn.edu.uel.fridgemate.data.Draft;
import vn.edu.uel.fridgemate.databinding.ActivityScanBinding;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.ReceiptParser;
import vn.edu.uel.fridgemate.logic.Words;
import vn.edu.uel.fridgemate.model.FoodLot;
import vn.edu.uel.fridgemate.scan.FridgeScanner;
import vn.edu.uel.fridgemate.scan.Photos;
import vn.edu.uel.fridgemate.scan.ReceiptReader;

/** Chụp tủ lạnh hoặc hóa đơn, nhận diện rồi chuyển sang bước xem lại. */
public class ScanActivity extends BaseActivity {
    static final String EXTRA_RECEIPT = "receipt";
    private static final int MAX_PHOTOS = 4;
    private static final long TIMEOUT_MS = 60_000;
    private static final List<String> SAMPLE_FRIDGE =
            Arrays.asList("Thịt gà", "Rau muống", "Cà chua", "Trứng", "Sữa tươi", "Đậu hũ");
    private static final List<String> SAMPLE_RECEIPT =
            Arrays.asList("Thit heo xay 300g 45.000", "Ca rot 500g 12.000", "Trung ga 10 qua x1 35.000", "Sua tuoi 1L 36.000");

    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private ActivityScanBinding view;
    private boolean receipt;
    private ArrayList<Uri> photos = new ArrayList<>();
    private Uri waitingPhoto;
    private ListenableFuture<?> request;
    private boolean working;

    private final ActivityResultLauncher<Uri> camera =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), taken -> {
                if (taken && waitingPhoto != null) addPhotos(List.of(waitingPhoto));
                waitingPhoto = null;
            });
    private final ActivityResultLauncher<PickVisualMediaRequest> gallery =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(MAX_PHOTOS), this::addPhotos);

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        view = ActivityScanBinding.inflate(getLayoutInflater());
        setContentView(view.getRoot());
        receipt = getIntent().getBooleanExtra(EXTRA_RECEIPT, false);
        view.title.setText(receipt ? Words.get(R.string.scan_receipt) : Words.get(R.string.today_empty_scan));
        view.guideIcon.setImageResource(receipt ? R.drawable.ic_receipt : R.drawable.ic_pantry);
        view.hint.setText(receipt
                ? Words.get(R.string.scan_hint_receipt)
                : Words.get(R.string.scan_hint_fridge, MAX_PHOTOS));
        view.privacy.setText(receipt
                ? Words.get(R.string.scan_private_receipt)
                : Words.get(R.string.scan_private_fridge));
        view.camera.setOnClickListener(v -> takePhoto());
        view.gallery.setOnClickListener(v -> gallery.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build()));
        view.recognize.setOnClickListener(v -> recognize());
        view.sample.setOnClickListener(v -> useSample());
        view.manual.setOnClickListener(v -> review(new Draft(Draft.Source.MANUAL)));
        // App bị tắt ngang lần trước thì ảnh chụp còn sót lại, xóa trước khi bắt đầu lượt mới.
        if (state == null) Photos.clear(this);
        if (state != null) {
            waitingPhoto = state.getParcelable("waiting");
            ArrayList<Uri> saved = state.getParcelableArrayList("photos");
            if (saved != null) photos = saved;
        }
        if (!receipt && !Account.firebaseReady(this)) {
            say(Words.get(R.string.scan_no_firebase));
            Ui.show(view.sample, true);
        }
        showPhotos();
    }

    @Override
    protected void onRotate(boolean landscape) {
        Ui.sideBySide(view.columns, landscape);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putParcelable("waiting", waitingPhoto);
        out.putParcelableArrayList("photos", photos);
    }

    @Override
    protected void onDestroy() {
        main.removeCallbacksAndMessages(null);
        if (request != null) request.cancel(true);
        background.shutdownNow();
        if (isFinishing()) Photos.clear(this);
        super.onDestroy();
    }

    @Override
    protected void render() { }

    private void takePhoto() {
        try {
            waitingPhoto = Photos.newPhoto(this);
            camera.launch(waitingPhoto);
        } catch (IOException | ActivityNotFoundException e) {
            waitingPhoto = null;
            say(Words.get(R.string.error_camera));
        }
    }

    private void addPhotos(List<Uri> added) {
        if (added.isEmpty()) return;
        for (Uri u : added) if (photos.size() < MAX_PHOTOS) photos.add(u);
        say(null);
        showPhotos();
    }

    private void showPhotos() {
        boolean any = !photos.isEmpty();
        Ui.show(view.preview, any);
        Ui.show(view.guide, !any);
        Ui.show(view.recognize, any);
        view.recognize.setEnabled(!working && (receipt || Account.firebaseReady(this)));
        view.camera.setText(any ? Words.get(R.string.take_more) : Words.get(R.string.scan_camera));
        // Chưa có ảnh thì chụp là việc chính, có ảnh rồi thì nút chính là Nhận diện.
        view.camera.setBackgroundTintList(ColorStateList.valueOf(any ? Color.TRANSPARENT : getColor(R.color.leaf)));
        view.camera.setTextColor(getColor(any ? R.color.leaf : R.color.on_leaf));
        view.camera.setEnabled(!working && photos.size() < MAX_PHOTOS);
        view.gallery.setEnabled(!working && photos.size() < MAX_PHOTOS);
        Ui.text(view.photoCount, any ? Words.count(R.plurals.photo_count, photos.size()) : null);
        if (!any) return;
        Uri last = photos.get(photos.size() - 1);
        background.execute(() -> {
            try {
                Bitmap b = Photos.load(getApplicationContext(), last);
                main.post(() -> view.preview.setImageBitmap(b));
            } catch (IOException e) {
                main.post(() -> {
                    photos.remove(last);
                    showPhotos();
                    say(Words.get(R.string.error_photo));
                });
            }
        });
    }

    private void recognize() {
        setWorking(true);
        List<Uri> uris = new ArrayList<>(photos);
        background.execute(() -> {
            List<Bitmap> images = new ArrayList<>();
            try {
                for (Uri u : uris) images.add(Photos.load(getApplicationContext(), u));
            } catch (IOException e) {
                main.post(() -> fail(Words.get(R.string.error_some_photo)));
                return;
            }
            main.post(() -> {
                if (receipt) readReceipt(images, 0, new ArrayList<>());
                else scanFridge(images);
            });
        });
    }

    private void scanFridge(List<Bitmap> images) {
        main.postDelayed(() -> {
            if (request != null) request.cancel(true);
        }, TIMEOUT_MS);
        request = FridgeScanner.scan(images, ContextCompat.getMainExecutor(this), new FridgeScanner.Callback() {
            @Override
            public void onNames(List<String> names) {
                if (isDestroyed()) return;
                finishFridge(names, false);
            }

            @Override
            public void onError(Throwable error) {
                if (isDestroyed()) return;
                fail(explain(error));
                Ui.show(view.sample, true);
            }
        });
    }

    /** Nói đúng nguyên nhân, để người dùng không đi kiểm tra mạng khi lỗi nằm ở chỗ khác. */
    static String explain(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            String detail = String.valueOf(t.getMessage()).toLowerCase(Locale.ROOT);
            if (detail.contains("app check") || detail.contains("app attestation")) return Words.get(R.string.error_scan_rejected);
            if (t instanceof QuotaExceededException || detail.contains("overloaded")) return Words.get(R.string.error_scan_busy);
            if (t instanceof RequestTimeoutException || t instanceof CancellationException || t instanceof TimeoutException) {
                return Words.get(R.string.error_scan_slow);
            }
            if (t instanceof IOException) return Words.get(R.string.error_recognise);
        }
        return Words.get(R.string.error_scan_other);
    }

    private void readReceipt(List<Bitmap> images, int index, List<String> lines) {
        if (index == images.size()) {
            finishReceipt(lines, false);
            return;
        }
        ReceiptReader.read(images.get(index), new ReceiptReader.Callback() {
            @Override
            public void onLines(List<String> found) {
                if (isDestroyed()) return;
                lines.addAll(found);
                readReceipt(images, index + 1, lines);
            }

            @Override
            public void onError(Exception error) {
                if (isDestroyed()) return;
                fail(Words.get(R.string.error_receipt));
                Ui.show(view.sample, true);
            }
        });
    }

    private void useSample() {
        if (receipt) finishReceipt(SAMPLE_RECEIPT, true);
        else finishFridge(SAMPLE_FRIDGE, true);
    }

    private void finishFridge(List<String> names, boolean sample) {
        Draft draft = new Draft(Draft.Source.FRIDGE);
        for (String n : names) draft.lots.add(kitchen.newLot(n, null));
        finish(draft, sample, Words.get(R.string.nothing_in_photo));
    }

    private void finishReceipt(List<String> lines, boolean sample) {
        Draft draft = new Draft(Draft.Source.RECEIPT);
        for (FoodLot found : new ReceiptParser(kitchen.catalog).parse(lines)) {
            found.bought = Dates.today();
            kitchen.shelf.estimate(found);
            draft.lots.add(found);
        }
        finish(draft, sample, Words.get(R.string.nothing_on_receipt));
    }

    private void finish(Draft draft, boolean sample, String nothingFound) {
        if (draft.lots.isEmpty()) {
            fail(nothingFound);
            return;
        }
        draft.sample = sample;
        review(draft);
    }

    private void review(Draft draft) {
        kitchen.draft = draft;
        startActivity(new Intent(this, ReviewActivity.class));
        finish();
    }

    private void fail(String text) {
        setWorking(false);
        say(text);
    }

    private void setWorking(boolean on) {
        working = on;
        main.removeCallbacksAndMessages(null);
        Ui.show(view.progress, on);
        view.recognize.setEnabled(!on);
        view.camera.setEnabled(!on && photos.size() < MAX_PHOTOS);
        view.gallery.setEnabled(!on && photos.size() < MAX_PHOTOS);
        view.manual.setEnabled(!on);
        if (on) say(receipt ? Words.get(R.string.reading_receipt) : Words.get(R.string.recognising));
    }

    private void say(String text) {
        Ui.text(view.status, text);
    }
}
