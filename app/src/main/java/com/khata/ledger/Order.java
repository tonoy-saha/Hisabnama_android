package com.khata.ledger;

import java.util.HashMap;
import java.util.Map;

/** A customer order entry (users/{uid}/data/app -> orderEntries). */
public class Order {
    public static final String STATUS_RECEIVED = "Order Received";
    public static final String STATUS_PROCESSING = "Processing";
    public static final String STATUS_DELIVERED = "Order Delivered";
    public static final String STATUS_CANCELLED = "Cancelled";

    private double id = Util.newId();
    private String date = "";
    private String party = "";
    private String phone = "";
    private String commodity = "";
    private double quantity = 1;
    private String unit = "piece";
    private double amount = 0;
    private String status = STATUS_RECEIVED;
    private String note = "";

    public Order() {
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

    public String getParty() {
        return party;
    }

    public void setParty(String party) {
        this.party = party;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getCommodity() {
        return commodity;
    }

    public void setCommodity(String commodity) {
        this.commodity = commodity;
    }

    public double getQuantity() {
        return quantity;
    }

    public void setQuantity(double quantity) {
        this.quantity = quantity;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new HashMap<>();
        m.put("id", id);
        m.put("date", date);
        m.put("party", party);
        m.put("phone", phone);
        m.put("commodity", commodity);
        m.put("quantity", quantity);
        m.put("unit", unit);
        m.put("amount", amount);
        m.put("status", status);
        m.put("note", note);
        return m;
    }

    public static Order fromMap(Map<String, Object> m) {
        Order o = new Order();
        o.id = Util.num(m.get("id"), Util.newId());
        o.date = Util.date10(m.get("date"));
        o.party = Util.str(m.get("party"));
        o.phone = Util.str(m.get("phone"));
        o.commodity = Util.str(m.get("commodity"));
        o.quantity = Util.num(m.get("quantity"), 1);
        if (o.quantity <= 0) o.quantity = 1;
        String u = Util.str(m.get("unit"));
        o.unit = u.isEmpty() ? "piece" : u;
        o.amount = Util.num(m.get("amount"), 0);
        String st = Util.str(m.get("status"));
        o.status = st.isEmpty() ? STATUS_RECEIVED : st;
        o.note = Util.str(m.get("note"));
        return o;
    }
}
