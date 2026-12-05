package com.khata.ledger;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Firestore layout with subcollections & SetOptions.merge() for scalability & multi-device sync:
 *   users/{uid}/data/app                    -> partyContacts, shopName, updatedAt, entries[], stockEntries[], expenseEntries[], orderEntries[], noteEntries[], todoEntries[]
 *   users/{uid}/data/app/entries/{id}        -> Ledger document
 *   users/{uid}/data/app/stockEntries/{id}   -> Stock document
 *   users/{uid}/data/app/expenseEntries/{id} -> Expense document
 *   users/{uid}/data/app/orderEntries/{id}   -> Order document
 *   users/{uid}/data/app/noteEntries/{id}    -> NoteItem document
 *   users/{uid}/data/app/todoEntries/{id}    -> TodoItem document
 *   priceHistory/{slug}                      -> commodity, entries[{date, price, weather}]
 *   admins/{uid}                             -> existence = admin
 */
public class DataStore {
    private static DataStore inst;

    public static DataStore get() {
        if (inst == null) inst = new DataStore();
        return inst;
    }

    public static boolean isInitialized() {
        return inst != null;
    }

    public static void reset() { inst = null; }

    public boolean isLoaded() {
        return loaded;
    }

    public final List<Ledger> entries = new ArrayList<>();
    public final List<Stock> stock = new ArrayList<>();
    public final List<Expense> expenses = new ArrayList<>();
    public final List<Order> orders = new ArrayList<>();
    public final List<NoteItem> notes = new ArrayList<>();
    public final List<TodoItem> todos = new ArrayList<>();
    public final Map<String, String> partyContacts = new HashMap<>();
    public String shopName = "";
    public boolean isAdmin = false;
    public Cb<String> onSyncError;

    private final List<String> deletedEntries = new ArrayList<>();
    private final List<String> deletedStock = new ArrayList<>();
    private final List<String> deletedExpenses = new ArrayList<>();
    private final List<String> deletedOrders = new ArrayList<>();
    private final List<String> deletedNotes = new ArrayList<>();
    private final List<String> deletedTodos = new ArrayList<>();

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private String uid;
    private boolean loaded = false;
    private boolean dirty = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable pushRun = new Runnable() {
        @Override public void run() { pushNow(); }
    };

    public static String idKey(double id) {
        long l = (long) id;
        if ((double) l == id) return String.valueOf(l);
        return String.valueOf(id).replace('.', '_');
    }

    public void trackDeleteLedger(double id) { deletedEntries.add(idKey(id)); }
    public void trackDeleteStock(double id) { deletedStock.add(idKey(id)); }
    public void trackDeleteExpense(double id) { deletedExpenses.add(idKey(id)); }
    public void trackDeleteOrder(double id) { deletedOrders.add(idKey(id)); }
    public void trackDeleteNote(double id) { deletedNotes.add(idKey(id)); }
    public void trackDeleteTodo(double id) { deletedTodos.add(idKey(id)); }

    private DocumentReference docRef() {
        return db.collection("users").document(uid).collection("data").document("app");
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> maps(Object o) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (o instanceof List) {
            for (Object x : (List<?>) o) {
                if (x instanceof Map) out.add((Map<String, Object>) x);
            }
        }
        return out;
    }

    public void load(String uid, final Cb<Boolean> cb) {
        this.uid = uid;
        loaded = false;
        docRef().get().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) { cb.on(false); return; }
            DocumentSnapshot s = task.getResult();
            entries.clear();
            stock.clear();
            expenses.clear();
            orders.clear();
            notes.clear();
            todos.clear();
            partyContacts.clear();
            shopName = "";

            Map<Double, Ledger> entryMap = new HashMap<>();
            Map<Double, Stock> stockMap = new HashMap<>();
            Map<Double, Expense> expenseMap = new HashMap<>();
            Map<Double, Order> orderMap = new HashMap<>();
            Map<Double, NoteItem> noteMap = new HashMap<>();
            Map<Double, TodoItem> todoMap = new HashMap<>();

            if (s != null && s.exists()) {
                for (Map<String, Object> m : maps(s.get("entries"))) {
                    Ledger item = Ledger.fromMap(m);
                    entryMap.put(item.getId(), item);
                }
                for (Map<String, Object> m : maps(s.get("stockEntries"))) {
                    Stock item = Stock.fromMap(m);
                    stockMap.put(item.getId(), item);
                }
                for (Map<String, Object> m : maps(s.get("expenseEntries"))) {
                    Expense item = Expense.fromMap(m);
                    expenseMap.put(item.getId(), item);
                }
                for (Map<String, Object> m : maps(s.get("orderEntries"))) {
                    Order item = Order.fromMap(m);
                    orderMap.put(item.getId(), item);
                }
                for (Map<String, Object> m : maps(s.get("noteEntries"))) {
                    NoteItem item = NoteItem.fromMap(m);
                    noteMap.put(item.getId(), item);
                }
                for (Map<String, Object> m : maps(s.get("todoEntries"))) {
                    TodoItem item = TodoItem.fromMap(m);
                    todoMap.put(item.getId(), item);
                }
                Object pc = s.get("partyContacts");
                if (pc instanceof Map) {
                    for (Map.Entry<?, ?> en : ((Map<?, ?>) pc).entrySet()) {
                        partyContacts.put(Util.str(en.getKey()), Util.str(en.getValue()));
                    }
                }
                shopName = Util.str(s.get("shopName"));
            }

            loadSubcollections(entryMap, stockMap, expenseMap, orderMap, noteMap, todoMap, () -> {
                entries.clear();
                entries.addAll(entryMap.values());
                stock.clear();
                stock.addAll(stockMap.values());
                expenses.clear();
                expenses.addAll(expenseMap.values());
                orders.clear();
                orders.addAll(orderMap.values());
                notes.clear();
                notes.addAll(noteMap.values());
                todos.clear();
                todos.addAll(todoMap.values());

                loaded = true;
                cb.on(true);
            });
        });
    }

    private void loadSubcollections(
            Map<Double, Ledger> entryMap,
            Map<Double, Stock> stockMap,
            Map<Double, Expense> expenseMap,
            Map<Double, Order> orderMap,
            Map<Double, NoteItem> noteMap,
            Map<Double, TodoItem> todoMap,
            Runnable onDone) {

        int[] pending = {6};
        Runnable checkDone = () -> {
            pending[0]--;
            if (pending[0] <= 0) {
                onDone.run();
            }
        };

        docRef().collection("entries").get().addOnCompleteListener(t -> {
            if (t.isSuccessful() && t.getResult() != null) {
                for (DocumentSnapshot d : t.getResult().getDocuments()) {
                    if (d.getData() != null) {
                        Ledger item = Ledger.fromMap(d.getData());
                        entryMap.put(item.getId(), item);
                    }
                }
            }
            checkDone.run();
        });

        docRef().collection("stockEntries").get().addOnCompleteListener(t -> {
            if (t.isSuccessful() && t.getResult() != null) {
                for (DocumentSnapshot d : t.getResult().getDocuments()) {
                    if (d.getData() != null) {
                        Stock item = Stock.fromMap(d.getData());
                        stockMap.put(item.getId(), item);
                    }
                }
            }
            checkDone.run();
        });

        docRef().collection("expenseEntries").get().addOnCompleteListener(t -> {
            if (t.isSuccessful() && t.getResult() != null) {
                for (DocumentSnapshot d : t.getResult().getDocuments()) {
                    if (d.getData() != null) {
                        Expense item = Expense.fromMap(d.getData());
                        expenseMap.put(item.getId(), item);
                    }
                }
            }
            checkDone.run();
        });

        docRef().collection("orderEntries").get().addOnCompleteListener(t -> {
            if (t.isSuccessful() && t.getResult() != null) {
                for (DocumentSnapshot d : t.getResult().getDocuments()) {
                    if (d.getData() != null) {
                        Order item = Order.fromMap(d.getData());
                        orderMap.put(item.getId(), item);
                    }
                }
            }
            checkDone.run();
        });

        docRef().collection("noteEntries").get().addOnCompleteListener(t -> {
            if (t.isSuccessful() && t.getResult() != null) {
                for (DocumentSnapshot d : t.getResult().getDocuments()) {
                    if (d.getData() != null) {
                        NoteItem item = NoteItem.fromMap(d.getData());
                        noteMap.put(item.getId(), item);
                    }
                }
            }
            checkDone.run();
        });

        docRef().collection("todoEntries").get().addOnCompleteListener(t -> {
            if (t.isSuccessful() && t.getResult() != null) {
                for (DocumentSnapshot d : t.getResult().getDocuments()) {
                    if (d.getData() != null) {
                        TodoItem item = TodoItem.fromMap(d.getData());
                        todoMap.put(item.getId(), item);
                    }
                }
            }
            checkDone.run();
        });
    }

    /** Debounced save of everything (same behaviour as the web app's pushToCloud). */
    public void save() {
        if (!loaded) return;
        dirty = true;
        handler.removeCallbacks(pushRun);
        handler.postDelayed(pushRun, 600);
    }

    public void flush() {
        if (dirty) {
            handler.removeCallbacks(pushRun);
            pushNow();
        }
    }

    private void pushNow() {
        dirty = false;
        if (!loaded || uid == null) return;
        Map<String, Object> m = new HashMap<>();
        List<Map<String, Object>> a = new ArrayList<>();
        for (Ledger e : entries) a.add(e.toMap());
        List<Map<String, Object>> b = new ArrayList<>();
        for (Stock e : stock) b.add(e.toMap());
        List<Map<String, Object>> c = new ArrayList<>();
        for (Expense e : expenses) c.add(e.toMap());
        List<Map<String, Object>> d = new ArrayList<>();
        for (Order o : orders) d.add(o.toMap());
        List<Map<String, Object>> eNotes = new ArrayList<>();
        for (NoteItem n : notes) eNotes.add(n.toMap());
        List<Map<String, Object>> eTodos = new ArrayList<>();
        for (TodoItem t : todos) eTodos.add(t.toMap());

        m.put("entries", a);
        m.put("stockEntries", b);
        m.put("expenseEntries", c);
        m.put("orderEntries", d);
        m.put("noteEntries", eNotes);
        m.put("todoEntries", eTodos);
        m.put("partyContacts", new HashMap<>(partyContacts));
        m.put("shopName", shopName == null ? "" : shopName);
        m.put("updatedAt", FieldValue.serverTimestamp());

        // Always use SetOptions.merge() so omitted fields are never deleted in main doc
        docRef().set(m, SetOptions.merge()).addOnFailureListener(e -> {
            Log.e("Hisabnama", "Cloud sync failed", e);
            if (onSyncError != null) onSyncError.on("Cloud sync failed: " + e.getMessage());
        });

        // Sync items into subcollections to prevent 1MB single-document limits
        for (Ledger e : entries) {
            docRef().collection("entries").document(idKey(e.getId())).set(e.toMap(), SetOptions.merge());
        }
        for (Stock e : stock) {
            docRef().collection("stockEntries").document(idKey(e.getId())).set(e.toMap(), SetOptions.merge());
        }
        for (Expense e : expenses) {
            docRef().collection("expenseEntries").document(idKey(e.getId())).set(e.toMap(), SetOptions.merge());
        }
        for (Order o : orders) {
            docRef().collection("orderEntries").document(idKey(o.getId())).set(o.toMap(), SetOptions.merge());
        }
        for (NoteItem n : notes) {
            docRef().collection("noteEntries").document(idKey(n.getId())).set(n.toMap(), SetOptions.merge());
        }
        for (TodoItem t : todos) {
            docRef().collection("todoEntries").document(idKey(t.getId())).set(t.toMap(), SetOptions.merge());
        }

        // Delete removed items from subcollections
        for (String id : new ArrayList<>(deletedEntries)) {
            docRef().collection("entries").document(id).delete();
        }
        deletedEntries.clear();

        for (String id : new ArrayList<>(deletedStock)) {
            docRef().collection("stockEntries").document(id).delete();
        }
        deletedStock.clear();

        for (String id : new ArrayList<>(deletedExpenses)) {
            docRef().collection("expenseEntries").document(id).delete();
        }
        deletedExpenses.clear();

        for (String id : new ArrayList<>(deletedOrders)) {
            docRef().collection("orderEntries").document(id).delete();
        }
        deletedOrders.clear();

        for (String id : new ArrayList<>(deletedNotes)) {
            docRef().collection("noteEntries").document(id).delete();
        }
        deletedNotes.clear();

        for (String id : new ArrayList<>(deletedTodos)) {
            docRef().collection("todoEntries").document(id).delete();
        }
        deletedTodos.clear();
    }

    public void checkAdmin(final Cb<Boolean> cb) {
        db.collection("admins").document(uid).get().addOnCompleteListener(t ->
                cb.on(t.isSuccessful() && t.getResult() != null && t.getResult().exists()));
    }

    // ---------------- priceHistory ----------------

    public static class PriceCommodity {
        public String slug, commodity;
        public int count;
    }

    public static String slug(String name) {
        return name.trim().toLowerCase().replaceAll("\\s+", "_");
    }

    private DocumentReference priceDoc(String commodity) {
        return db.collection("priceHistory").document(slug(commodity));
    }

    public void listPriceCommodities(final Cb<List<PriceCommodity>> cb) {
        db.collection("priceHistory").get().addOnCompleteListener(t -> {
            List<PriceCommodity> out = new ArrayList<>();
            if (t.isSuccessful() && t.getResult() != null) {
                for (DocumentSnapshot d : t.getResult().getDocuments()) {
                    PriceCommodity p = new PriceCommodity();
                    p.slug = d.getId();
                    String name = Util.str(d.get("commodity"));
                    p.commodity = name.isEmpty() ? d.getId() : name;
                    p.count = maps(d.get("entries")).size();
                    out.add(p);
                }
            }
            cb.on(out);
        });
    }

    /** Calls back with null if the read failed (so callers never overwrite data by mistake). */
    public void getPriceEntries(String commodity, final Cb<List<PricePoint>> cb) {
        priceDoc(commodity).get().addOnCompleteListener(t -> {
            if (!t.isSuccessful()) { cb.on(null); return; }
            List<PricePoint> out = new ArrayList<>();
            DocumentSnapshot d = t.getResult();
            if (d != null && d.exists()) {
                for (Map<String, Object> m : maps(d.get("entries"))) out.add(PricePoint.fromMap(m));
            }
            cb.on(out);
        });
    }

    public void appendPrice(final String commodity, final List<PricePoint> add, final Cb<Boolean> cb) {
        getPriceEntries(commodity, existing -> {
            if (existing == null) { cb.on(false); return; }
            List<Map<String, Object>> all = new ArrayList<>();
            for (PricePoint p : existing) all.add(p.toMap());
            for (PricePoint p : add) all.add(p.toMap());
            Map<String, Object> m = new HashMap<>();
            m.put("commodity", commodity.trim());
            m.put("entries", all);
            priceDoc(commodity).set(m, SetOptions.merge()).addOnCompleteListener(t -> cb.on(t.isSuccessful()));
        });
    }

    public void replacePrice(String commodity, List<PricePoint> list, final Cb<Boolean> cb) {
        List<Map<String, Object>> all = new ArrayList<>();
        for (PricePoint p : list) all.add(p.toMap());
        Map<String, Object> m = new HashMap<>();
        m.put("commodity", commodity.trim());
        m.put("entries", all);
        priceDoc(commodity).set(m).addOnCompleteListener(t -> cb.on(t.isSuccessful()));
    }
}
