package com.khata.ledger;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileWriter;
import java.util.List;

public class CsvExportUtil {

    private static final String AUTHORITY = "com.khata.ledger.fileprovider";

    private static String escape(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    public static void exportLedgerCsv(Activity activity) {
        try {
            List<Ledger> list = DataStore.get().entries;
            StringBuilder sb = new StringBuilder();
            sb.append("Date,Party,Phone,Commodity,Quantity,Unit,Rate,Amount,Type,Note\n");
            for (Ledger e : list) {
                sb.append(escape(e.getDate())).append(",")
                        .append(escape(e.getParty())).append(",")
                        .append(escape(e.getPhone())).append(",")
                        .append(escape(e.getCommodity())).append(",")
                        .append(e.getQuantity()).append(",")
                        .append(escape(e.getUnit())).append(",")
                        .append(e.getRate()).append(",")
                        .append(e.getAmount()).append(",")
                        .append(escape(e.getType())).append(",")
                        .append(escape(e.getNote())).append("\n");
            }

            File file = new File(activity.getCacheDir(), "business_ledger.csv");
            FileWriter writer = new FileWriter(file);
            writer.write(sb.toString());
            writer.flush();
            writer.close();

            shareCsvFile(activity, file, "Business Ledger CSV");
        } catch (Exception e) {
            Toast.makeText(activity, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    public static void exportPersonalCsv(Activity activity) {
        try {
            List<Expense> list = DataStore.get().expenses;
            StringBuilder sb = new StringBuilder();
            sb.append("Date,Category,Type,Amount,Note\n");
            for (Expense e : list) {
                sb.append(escape(e.getDate())).append(",")
                        .append(escape(e.getCategory())).append(",")
                        .append(escape(e.getType())).append(",")
                        .append(e.getAmount()).append(",")
                        .append(escape(e.getNote())).append("\n");
            }

            File file = new File(activity.getCacheDir(), "personal_ledger.csv");
            FileWriter writer = new FileWriter(file);
            writer.write(sb.toString());
            writer.flush();
            writer.close();

            shareCsvFile(activity, file, "Personal Ledger CSV");
        } catch (Exception e) {
            Toast.makeText(activity, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    public static void exportStockCsv(Activity activity) {
        try {
            List<Stock> list = DataStore.get().stock;
            StringBuilder sb = new StringBuilder();
            sb.append("Date,Commodity,BuyPrice,SellPrice,Quantity,Note\n");
            for (Stock s : list) {
                String sell = s.getSellPrice() != null ? String.valueOf(s.getSellPrice()) : "";
                sb.append(escape(s.getDate())).append(",")
                        .append(escape(s.getCommodity())).append(",")
                        .append(s.getBuyPrice()).append(",")
                        .append(sell).append(",")
                        .append(s.getQuantity()).append(",")
                        .append(escape(s.getNote())).append("\n");
            }

            File file = new File(activity.getCacheDir(), "stock_records.csv");
            FileWriter writer = new FileWriter(file);
            writer.write(sb.toString());
            writer.flush();
            writer.close();

            shareCsvFile(activity, file, "Stock Records CSV");
        } catch (Exception e) {
            Toast.makeText(activity, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    public static void exportOrdersCsv(Activity activity) {
        try {
            List<Order> list = DataStore.get().orders;
            StringBuilder sb = new StringBuilder();
            sb.append("Date,Party,Phone,Commodity,Quantity,Unit,Amount,Status,Note\n");
            for (Order o : list) {
                sb.append(escape(o.getDate())).append(",")
                        .append(escape(o.getParty())).append(",")
                        .append(escape(o.getPhone())).append(",")
                        .append(escape(o.getCommodity())).append(",")
                        .append(o.getQuantity()).append(",")
                        .append(escape(o.getUnit())).append(",")
                        .append(o.getAmount()).append(",")
                        .append(escape(o.getStatus())).append(",")
                        .append(escape(o.getNote())).append("\n");
            }

            File file = new File(activity.getCacheDir(), "customer_orders.csv");
            FileWriter writer = new FileWriter(file);
            writer.write(sb.toString());
            writer.flush();
            writer.close();

            shareCsvFile(activity, file, "Customer Orders CSV");
        } catch (Exception e) {
            Toast.makeText(activity, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private static void shareCsvFile(Activity activity, File file, String title) {
        Uri uri = FileProvider.getUriForFile(activity, AUTHORITY, file);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        activity.startActivity(Intent.createChooser(intent, "Export " + title));
    }
}
