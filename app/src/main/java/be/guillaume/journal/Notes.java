package be.guillaume.journal;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import org.json.JSONException;
import org.json.JSONObject;

/** Base de notes du téléphone : une ligne par dossier. */
final class Notes extends SQLiteOpenHelper {
    Notes(Context context) {
        super(context, "journal.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE notes (id TEXT PRIMARY KEY NOT NULL, json TEXT NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    }

    synchronized String all() throws JSONException {
        JSONObject out = new JSONObject();
        SQLiteDatabase db = getReadableDatabase();
        // Lecture par morceaux : une très longue note dépasserait la fenêtre du curseur (2 Mo).
        try (Cursor c = db.rawQuery("SELECT id, length(json) FROM notes", null)) {
            while (c.moveToNext()) {
                String id = c.getString(0);
                long length = c.getLong(1);
                StringBuilder text = new StringBuilder();
                for (long from = 1; from <= length; from += 200000) {
                    try (Cursor part = db.rawQuery("SELECT substr(json, " + from + ", 200000) FROM notes WHERE id = ?", new String[]{id})) {
                        if (part.moveToFirst()) text.append(part.getString(0));
                    }
                }
                out.put(id, new JSONObject(text.toString()));
            }
        }
        return out.toString();
    }

    synchronized boolean put(String id, String json) {
        ContentValues v = new ContentValues();
        v.put("id", id);
        v.put("json", json);
        return getWritableDatabase().insertWithOnConflict("notes", null, v, SQLiteDatabase.CONFLICT_REPLACE) != -1;
    }

    synchronized boolean remove(String id) {
        getWritableDatabase().delete("notes", "id = ?", new String[]{id});
        return true;
    }
}
