package vn.edu.uel.fridgemate.data;

import android.util.Log;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.logic.Words;

/**
 * Lưu trên Firestore tại users/{uid}/{bảng}/{id}.
 * Firestore tự giữ bản đệm trên máy nên mất mạng vẫn đọc và ghi được, có mạng lại thì tự đồng bộ.
 */
public class CloudStore implements KitchenStore {
    private static final String TAG = "CloudStore";

    private final String uid;
    private final List<ListenerRegistration> listeners = new ArrayList<>();
    private Sink sink;

    public CloudStore(String uid) {
        this.uid = uid;
    }

    private CollectionReference table(String name) {
        return FirebaseFirestore.getInstance().collection("users").document(uid).collection(name);
    }

    @Override
    public void open(Sink sink) {
        this.sink = sink;
        for (String name : TABLES) {
            listeners.add(table(name).addSnapshotListener(MetadataChanges.INCLUDE, (snapshot, error) -> {
                if (error != null) {
                    fail(error);
                    return;
                }
                if (snapshot == null) return;
                List<Map<String, Object>> rows = new ArrayList<>();
                for (DocumentSnapshot d : snapshot.getDocuments()) {
                    Map<String, Object> row = new HashMap<>(d.getData());
                    row.put(ID, d.getId());
                    rows.add(row);
                }
                sink.onTable(name, rows, !snapshot.getMetadata().isFromCache());
            }));
        }
    }

    @Override
    public void put(String table, String id, Map<String, Object> values) {
        table(table).document(id).set(values).addOnFailureListener(this::fail);
    }

    @Override
    public void remove(String table, String id) {
        table(table).document(id).delete().addOnFailureListener(this::fail);
    }

    @Override
    public void close() {
        for (ListenerRegistration l : listeners) l.remove();
        listeners.clear();
        sink = null;
    }

    private void fail(Exception e) {
        Log.e(TAG, "Lỗi Firestore", e);
        if (sink != null) sink.onError(Words.get(R.string.error_sync));
    }
}
