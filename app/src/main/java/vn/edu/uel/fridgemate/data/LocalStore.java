package vn.edu.uel.fridgemate.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.logic.Words;

/** Lưu trên máy bằng SQLite, dùng khi chưa đăng nhập. Mọi thao tác chạy ở luồng nền. */
public class LocalStore extends SQLiteOpenHelper implements KitchenStore {
    private static final String TAG = "LocalStore";

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private volatile Sink sink;

    public LocalStore(Context context) {
        super(context, "fridgemate.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE lots (id TEXT PRIMARY KEY, food_id TEXT, name TEXT NOT NULL, category INTEGER,"
                + " qty REAL, unit TEXT, level TEXT, place INTEGER, bought INTEGER, expires INTEGER,"
                + " expiry_source TEXT, opened INTEGER)");
        db.execSQL("CREATE TABLE buys (id TEXT PRIMARY KEY, food_id TEXT, name TEXT NOT NULL, qty REAL, unit TEXT,"
                + " done INTEGER, added INTEGER)");
        db.execSQL("CREATE TABLE orders (id TEXT PRIMARY KEY, store TEXT, address TEXT, slot TEXT, fee INTEGER,"
                + " placed INTEGER, status TEXT, lines TEXT)");
        db.execSQL("CREATE TABLE settings (id TEXT PRIMARY KEY, value TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Mới có phiên bản 1 nên chưa cần chuyển đổi.
    }

    @Override
    public void open(Sink sink) {
        this.sink = sink;
        run(() -> {
            for (String table : TABLES) {
                List<Map<String, Object>> rows = read(table);
                if (this.sink == sink) sink.onTable(table, rows, true);
            }
        });
    }

    @Override
    public void put(String table, String id, Map<String, Object> values) {
        ContentValues row = new ContentValues();
        row.put(ID, id);
        for (Map.Entry<String, Object> e : values.entrySet()) {
            Object v = e.getValue();
            if (v == null) row.putNull(e.getKey());
            else if (v instanceof Long) row.put(e.getKey(), (Long) v);
            else if (v instanceof Double) row.put(e.getKey(), (Double) v);
            else row.put(e.getKey(), v.toString());
        }
        run(() -> getWritableDatabase().insertWithOnConflict(table, null, row, SQLiteDatabase.CONFLICT_REPLACE));
    }

    @Override
    public void remove(String table, String id) {
        run(() -> getWritableDatabase().delete(table, ID + " = ?", new String[]{id}));
    }

    /** Xóa sạch dữ liệu trên máy, dùng sau khi đã chuyển hết lên tài khoản. */
    public void clear() {
        run(() -> {
            for (String table : TABLES) getWritableDatabase().delete(table, null, null);
        });
    }

    /** Ngừng báo dữ liệu nhưng vẫn giữ kết nối, vì người dùng có thể đăng xuất rồi quay lại. */
    @Override
    public void close() {
        sink = null;
    }

    private void run(Runnable job) {
        worker.execute(() -> {
            try {
                job.run();
            } catch (SQLException e) {
                Log.e(TAG, "Lỗi SQLite", e);
                Sink s = sink;
                if (s != null) s.onError(Words.get(R.string.error_storage));
            }
        });
    }

    private List<Map<String, Object>> read(String table) {
        List<Map<String, Object>> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(table, null, null, null, null, null, null)) {
            while (c.moveToNext()) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 0; i < c.getColumnCount(); i++) {
                    switch (c.getType(i)) {
                        case Cursor.FIELD_TYPE_INTEGER: row.put(c.getColumnName(i), c.getLong(i)); break;
                        case Cursor.FIELD_TYPE_FLOAT: row.put(c.getColumnName(i), c.getDouble(i)); break;
                        case Cursor.FIELD_TYPE_STRING: row.put(c.getColumnName(i), c.getString(i)); break;
                        default: row.put(c.getColumnName(i), null);
                    }
                }
                out.add(row);
            }
        }
        return out;
    }
}
