package com.khata.ledger;

import java.util.HashMap;
import java.util.Map;

/** To-Do checklist item (users/{uid}/data/app -> todoEntries). */
public class TodoItem {
    private double id = Util.newId();
    private String text = "";
    private boolean done = false;

    public TodoItem() {
    }

    public TodoItem(String text) {
        this.text = text;
    }

    public double getId() {
        return id;
    }

    public void setId(double id) {
        this.id = id;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public boolean isDone() {
        return done;
    }

    public void setDone(boolean done) {
        this.done = done;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new HashMap<>();
        m.put("id", id);
        m.put("text", text);
        m.put("done", done);
        return m;
    }

    public static TodoItem fromMap(Map<String, Object> m) {
        TodoItem t = new TodoItem();
        t.id = Util.num(m.get("id"), Util.newId());
        t.text = Util.str(m.get("text"));
        Object d = m.get("done");
        if (d instanceof Boolean) {
            t.done = (Boolean) d;
        } else if (d instanceof String) {
            t.done = Boolean.parseBoolean((String) d);
        }
        return t;
    }
}
