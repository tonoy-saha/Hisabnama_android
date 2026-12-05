package com.khata.ledger;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.view.View;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ShareUtil {

    private static final String AUTHORITY = "com.khata.ledger.fileprovider";

    public static Bitmap getBitmapFromView(View view) {
        if (view.getWidth() <= 0 || view.getHeight() <= 0) {
            view.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
        }
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        view.draw(canvas);
        return bitmap;
    }

    public static void shareImage(Activity activity, View view, String filename) {
        try {
            Bitmap bitmap = getBitmapFromView(view);
            File file = new File(activity.getCacheDir(), filename + ".png");
            FileOutputStream out = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.flush();
            out.close();

            Uri uri = FileProvider.getUriForFile(activity, AUTHORITY, file);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("image/png");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(intent, "Share Receipt"));
        } catch (Exception e) {
            Toast.makeText(activity, "Could not share image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    public static void shareReceiptPdf(Activity activity, Ledger entry) {
        try {
            PdfDocument pdfDoc = new PdfDocument();
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(400, 600, 1).create();
            PdfDocument.Page page = pdfDoc.startPage(pageInfo);
            Canvas canvas = page.getCanvas();

            Paint titlePaint = new Paint();
            titlePaint.setColor(Color.BLACK);
            titlePaint.setTextSize(18f);
            titlePaint.setFakeBoldText(true);

            Paint textPaint = new Paint();
            textPaint.setColor(Color.DKGRAY);
            textPaint.setTextSize(13f);

            Paint boldPaint = new Paint();
            boldPaint.setColor(Color.BLACK);
            boldPaint.setTextSize(13f);
            boldPaint.setFakeBoldText(true);

            String shopName = DataStore.get().shopName;
            if (shopName == null || shopName.trim().isEmpty()) shopName = "Hisabnama";

            int y = 40;
            canvas.drawText(shopName, 20, y, titlePaint);
            y += 24;
            canvas.drawText("Transaction Receipt", 20, y, textPaint);
            y += 10;

            Paint linePaint = new Paint();
            linePaint.setColor(Color.LTGRAY);
            linePaint.setStrokeWidth(1f);
            canvas.drawLine(20, y, 380, y, linePaint);
            y += 26;

            canvas.drawText("Date: " + entry.getDate(), 20, y, textPaint);
            y += 22;
            canvas.drawText("Customer: " + entry.getParty(), 20, y, boldPaint);
            y += 22;
            if (!entry.getPhone().isEmpty()) {
                canvas.drawText("Phone: " + entry.getPhone(), 20, y, textPaint);
                y += 22;
            }
            if (!entry.getCommodity().isEmpty()) {
                canvas.drawText("Commodity: " + entry.getCommodity(), 20, y, textPaint);
                y += 22;
            }
            canvas.drawText("Quantity: " + Util.fmt(entry.getQuantity()) + " " + entry.getUnit(), 20, y, textPaint);
            y += 22;
            canvas.drawText("Rate: ৳ " + Util.fmt(entry.getRate()), 20, y, textPaint);
            y += 22;
            canvas.drawText("Type: " + ("credit".equals(entry.getType()) ? "Credit (Received)" : "Debit (Owed)"), 20, y, textPaint);
            y += 22;
            if (!entry.getNote().isEmpty()) {
                canvas.drawText("Note: " + entry.getNote(), 20, y, textPaint);
                y += 22;
            }

            canvas.drawLine(20, y, 380, y, linePaint);
            y += 26;
            canvas.drawText("Total Amount: ৳ " + Util.fmt(entry.getAmount()), 20, y, titlePaint);

            pdfDoc.finishPage(page);

            File file = new File(activity.getCacheDir(), "Receipt_" + Math.round(entry.getId()) + ".pdf");
            FileOutputStream out = new FileOutputStream(file);
            pdfDoc.writeTo(out);
            out.close();
            pdfDoc.close();

            Uri uri = FileProvider.getUriForFile(activity, AUTHORITY, file);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(intent, "Share PDF Receipt"));
        } catch (Exception e) {
            Toast.makeText(activity, "Could not generate PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    public static void shareStatementPdf(Activity activity, String party, String phone, List<Ledger> entries, double credit, double debit, double net) {
        try {
            PdfDocument pdfDoc = new PdfDocument();
            int pageNum = 1;
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, pageNum).create(); // A4
            PdfDocument.Page page = pdfDoc.startPage(pageInfo);
            Canvas canvas = page.getCanvas();

            Paint titlePaint = new Paint();
            titlePaint.setColor(Color.BLACK);
            titlePaint.setTextSize(20f);
            titlePaint.setFakeBoldText(true);

            Paint subPaint = new Paint();
            subPaint.setColor(Color.DKGRAY);
            subPaint.setTextSize(12f);

            Paint boldPaint = new Paint();
            boldPaint.setColor(Color.BLACK);
            boldPaint.setTextSize(12f);
            boldPaint.setFakeBoldText(true);

            Paint linePaint = new Paint();
            linePaint.setColor(Color.LTGRAY);

            String shopName = DataStore.get().shopName;
            if (shopName == null || shopName.trim().isEmpty()) shopName = "Hisabnama";

            int y = 40;
            canvas.drawText(shopName, 40, y, titlePaint);
            y += 22;
            canvas.drawText("ACCOUNT STATEMENT", 40, y, subPaint);
            y += 14;
            canvas.drawLine(40, y, 555, y, linePaint);
            y += 24;

            canvas.drawText("Customer: " + party, 40, y, boldPaint);
            if (phone != null && !phone.isEmpty()) {
                canvas.drawText("Phone: " + phone, 300, y, subPaint);
            }
            y += 20;

            double due = debit - credit;
            String balText = (due >= 0 ? "Due: ৳" : "Advance: ৳") + Util.fmt(Math.abs(due));
            canvas.drawText("Total Credit: ৳" + Util.fmt(credit) + "   Total Debit: ৳" + Util.fmt(debit) + "   " + balText, 40, y, boldPaint);
            y += 16;
            canvas.drawLine(40, y, 555, y, linePaint);
            y += 24;

            // Table headers
            canvas.drawText("Date", 40, y, boldPaint);
            canvas.drawText("Type", 120, y, boldPaint);
            canvas.drawText("Details", 200, y, boldPaint);
            canvas.drawText("Amount (৳)", 460, y, boldPaint);
            y += 10;
            canvas.drawLine(40, y, 555, y, linePaint);
            y += 20;

            List<Ledger> sortedEntries = new ArrayList<>(entries);
            Collections.sort(sortedEntries, (x, y1) -> {
                int c = x.getDate().compareTo(y1.getDate());
                return c != 0 ? c : Double.compare(x.getId(), y1.getId());
            });

            for (Ledger e : sortedEntries) {
                if (y > 780) {
                    canvas.drawText("Page " + pageNum, 270, 810, subPaint);
                    pdfDoc.finishPage(page);
                    pageNum++;
                    pageInfo = new PdfDocument.PageInfo.Builder(595, 842, pageNum).create();
                    page = pdfDoc.startPage(pageInfo);
                    canvas = page.getCanvas();

                    int headerY = 40;
                    canvas.drawText(shopName + " - ACCOUNT STATEMENT", 40, headerY, boldPaint);
                    canvas.drawText("Customer: " + party, 350, headerY, subPaint);
                    headerY += 14;
                    canvas.drawLine(40, headerY, 555, headerY, linePaint);
                    headerY += 20;

                    canvas.drawText("Date", 40, headerY, boldPaint);
                    canvas.drawText("Type", 120, headerY, boldPaint);
                    canvas.drawText("Details", 200, headerY, boldPaint);
                    canvas.drawText("Amount (৳)", 460, headerY, boldPaint);
                    headerY += 10;
                    canvas.drawLine(40, headerY, 555, headerY, linePaint);
                    y = headerY + 20;
                }

                canvas.drawText(e.getDate(), 40, y, subPaint);
                canvas.drawText("credit".equals(e.getType()) ? "Credit" : "Debit", 120, y, subPaint);
                String det = e.getCommodity();
                if (!e.getNote().isEmpty()) det += (det.isEmpty() ? "" : " - ") + e.getNote();
                if (det.length() > 30) det = det.substring(0, 27) + "...";
                canvas.drawText(det, 200, y, subPaint);
                canvas.drawText(Util.fmt(e.getAmount()), 460, y, subPaint);
                y += 20;
            }

            canvas.drawText("Page " + pageNum, 270, 810, subPaint);
            pdfDoc.finishPage(page);

            File file = new File(activity.getCacheDir(), "Statement_" + party.replaceAll("\\s+", "_") + ".pdf");
            FileOutputStream out = new FileOutputStream(file);
            pdfDoc.writeTo(out);
            out.close();
            pdfDoc.close();

            Uri uri = FileProvider.getUriForFile(activity, AUTHORITY, file);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(intent, "Share Statement PDF"));
        } catch (Exception e) {
            Toast.makeText(activity, "Could not generate statement PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
