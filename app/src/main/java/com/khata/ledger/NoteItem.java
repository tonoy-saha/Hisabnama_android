package com.khata.ledger;

import java.util.HashMap;
import java.util.Map;

/** Plain text note item (users/{uid}/data/app -> noteEntries). */
public class NoteItem {
    private double id = Util.newId();
    private String date = Util.today();
    private String title = "";
    private String content = "";

    public NoteItem() {
    }

    public NoteItem(String title, String content) {
        this.title = title;
        this.content = content;
    }

    public double getId() {
        return id;
    }

    public void setId(double id) {
        this.id = id;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new HashMap<>();
        m.put("id", id);
        m.put("date", date);
        m.put("title", title);
        m.put("content", content);
        return m;
    }

    public static NoteItem fromMap(Map<String, Object> m) {
        NoteItem n = new NoteItem();
        n.id = Util.num(m.get("id"), Util.newId());
        n.date = Util.date10(m.get("date"));
        n.title = Util.str(m.get("title"));
        n.content = Util.str(m.get("content"));
        return n;
    }
}
