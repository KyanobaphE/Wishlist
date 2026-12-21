package app.wishlist.md3;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

final class WishStore {
    static final int SORT_NEWEST = 0;
    static final int SORT_PRICE_DESC = 1;
    static final int SORT_PRICE_ASC = 2;

    private static final String PREFS = "wishlist_store";
    private static final String KEY_ITEMS = "items";
    private static final String KEY_SORT = "sort";
    private static final String KEY_NEXT_ID = "next_id";

    private final SharedPreferences prefs;

    WishStore(Context ctx) {
        prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    List<WishItem> load() {
        List<WishItem> list = new ArrayList<>();
        String raw = prefs.getString(KEY_ITEMS, "[]");
        if (raw == null || raw.isEmpty()) return list;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String name = o.optString("n", "").trim();
                if (name.isEmpty()) continue;
                long id = o.optLong("i", i + 1L);
                long price = Math.max(0L, o.optLong("p", 0L));
                boolean bought = o.optBoolean("b", false);
                long created = o.optLong("t", System.currentTimeMillis());
                list.add(new WishItem(id, name, price, bought, created));
            }
        } catch (Throwable ignored) {
            // Return whatever parsed cleanly
        }
        return list;
    }

    void save(List<WishItem> items) {
        JSONArray arr = new JSONArray();
        try {
            for (WishItem item : items) {
                JSONObject o = new JSONObject();
                o.put("i", item.id);
                o.put("n", item.name);
                o.put("p", item.priceCents);
                o.put("b", item.purchased);
                o.put("t", item.createdAt);
                arr.put(o);
            }
        } catch (Throwable ignored) {
        }
        prefs.edit().putString(KEY_ITEMS, arr.toString()).apply();
    }

    long nextId(List<WishItem> current) {
        long stored = prefs.getLong(KEY_NEXT_ID, 1L);
        long max = stored - 1L;
        for (WishItem item : current) {
            if (item.id > max) max = item.id;
        }
        long id = max + 1L;
        prefs.edit().putLong(KEY_NEXT_ID, id + 1L).apply();
        return id;
    }

    int loadSort() {
        int s = prefs.getInt(KEY_SORT, SORT_NEWEST);
        return (s >= 0 && s <= 2) ? s : SORT_NEWEST;
    }

    void saveSort(int sort) {
        prefs.edit().putInt(KEY_SORT, sort).apply();
    }
}
