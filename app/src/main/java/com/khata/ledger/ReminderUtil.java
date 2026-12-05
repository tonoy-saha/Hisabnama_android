package com.khata.ledger;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class ReminderUtil {

    public static String getReminderMessage(Context context, String party, double balance) {
        String shopName = null;
        if (DataStore.isInitialized()) {
            shopName = DataStore.get().shopName;
        }
        if (shopName == null || shopName.trim().isEmpty()) {
            shopName = context != null ? context.getString(R.string.app_name) : "Hisabnama";
        }
        return "Dear " + party + ", your due balance at " + shopName + " is ৳" + Util.fmt(balance) + ". Please pay at your earliest convenience. Thank you.";
    }

    public static void callCustomer(Context context, String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            Toast.makeText(context, context != null ? context.getString(R.string.phoneEmpty) : "Phone number is empty.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone.trim()));
            context.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(context, "Could not open dialer: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    public static void sendSms(Context context, String phone, String party, double balance) {
        if (phone == null || phone.trim().isEmpty()) {
            Toast.makeText(context, context != null ? context.getString(R.string.phoneEmpty) : "Phone number is empty.", Toast.LENGTH_SHORT).show();
            return;
        }
        String msg = getReminderMessage(context, party, balance);
        try {
            Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + phone.trim()));
            intent.putExtra("sms_body", msg);
            context.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(context, "Could not open SMS app: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    public static void sendWhatsApp(Context context, String phone, String party, double balance) {
        if (phone == null || phone.trim().isEmpty()) {
            Toast.makeText(context, context != null ? context.getString(R.string.phoneEmpty) : "Phone number is empty.", Toast.LENGTH_SHORT).show();
            return;
        }
        String cleanPhone = phone.replaceAll("[^0-9+]", "");
        if (!cleanPhone.startsWith("+")) {
            if (cleanPhone.startsWith("0")) {
                cleanPhone = "+88" + cleanPhone;
            } else if (cleanPhone.startsWith("880")) {
                cleanPhone = "+" + cleanPhone;
            } else {
                cleanPhone = "+880" + cleanPhone;
            }
        }
        String msg = getReminderMessage(context, party, balance);
        try {
            String url = "https://api.whatsapp.com/send?phone=" + cleanPhone + "&text=" + URLEncoder.encode(msg, StandardCharsets.UTF_8.name());
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            context.startActivity(intent);
        } catch (Exception e) {
            sendSms(context, phone, party, balance);
        }
    }

    public static void showReminderDialog(final Context context, final String party, final double balance) {
        if (balance <= 0) {
            Toast.makeText(context, context != null ? context.getString(R.string.noDueForParty, party) : "No due balance for " + party, Toast.LENGTH_SHORT).show();
            return;
        }

        DataStore ds = DataStore.get();
        final String savedPhone = ds.partyContacts.get(party);

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_reminder, null);
        builder.setView(dialogView);

        final AlertDialog dialog = builder.create();

        TextView tvTitle = dialogView.findViewById(R.id.tvDialogTitle);
        TextView tvSub = dialogView.findViewById(R.id.tvDialogSub);
        final EditText etPhone = dialogView.findViewById(R.id.etPhone);
        LinearLayout btnCall = dialogView.findViewById(R.id.btnCall);
        LinearLayout btnSms = dialogView.findViewById(R.id.btnSms);
        LinearLayout btnWhatsapp = dialogView.findViewById(R.id.btnWhatsapp);

        tvTitle.setText(party);
        tvSub.setText("Due Balance: ৳ " + Util.fmt(balance));
        if (savedPhone != null && !savedPhone.isEmpty()) {
            etPhone.setText(savedPhone);
        }

        final View.OnClickListener phoneSaver = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String ph = etPhone.getText().toString().trim();
                if (!ph.isEmpty()) {
                    DataStore.get().partyContacts.put(party, ph);
                    DataStore.get().save();
                }
            }
        };

        btnCall.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                phoneSaver.onClick(v);
                callCustomer(context, etPhone.getText().toString().trim());
                dialog.dismiss();
            }
        });

        btnSms.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                phoneSaver.onClick(v);
                sendSms(context, etPhone.getText().toString().trim(), party, balance);
                dialog.dismiss();
            }
        });

        btnWhatsapp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                phoneSaver.onClick(v);
                sendWhatsApp(context, etPhone.getText().toString().trim(), party, balance);
                dialog.dismiss();
            }
        });

        dialog.show();
    }

    public static String getOrderMessage(Context context, Order order) {
        String shopName = null;
        if (DataStore.isInitialized()) {
            shopName = DataStore.get().shopName;
        }
        if (shopName == null || shopName.trim().isEmpty()) {
            shopName = context != null ? context.getString(R.string.app_name) : "Hisabnama";
        }
        String detail = order.getCommodity();
        if (order.getQuantity() > 0) {
            detail += " (" + Util.fmt(order.getQuantity()) + " " + Util.unitLabel(context, order.getUnit()) + ")";
        }
        return "Dear " + order.getParty() + ", your order for " + detail + " of ৳" + Util.fmt(order.getAmount()) + " at " + shopName + " is currently " + order.getStatus() + ". Thank you.";
    }

    public static void sendOrderSms(Context context, String phone, Order order) {
        if (phone == null || phone.trim().isEmpty()) {
            Toast.makeText(context, "Phone number is empty", Toast.LENGTH_SHORT).show();
            return;
        }
        String msg = getOrderMessage(context, order);
        try {
            Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + phone.trim()));
            intent.putExtra("sms_body", msg);
            context.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(context, "Could not open SMS app: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    public static void sendOrderWhatsApp(Context context, String phone, Order order) {
        if (phone == null || phone.trim().isEmpty()) {
            Toast.makeText(context, "Phone number is empty", Toast.LENGTH_SHORT).show();
            return;
        }
        String cleanPhone = phone.replaceAll("[^0-9+]", "");
        if (!cleanPhone.startsWith("+")) {
            if (cleanPhone.startsWith("0")) {
                cleanPhone = "+88" + cleanPhone;
            } else if (cleanPhone.startsWith("880")) {
                cleanPhone = "+" + cleanPhone;
            } else {
                cleanPhone = "+880" + cleanPhone;
            }
        }
        String msg = getOrderMessage(context, order);
        try {
            String url = "https://api.whatsapp.com/send?phone=" + cleanPhone + "&text=" + URLEncoder.encode(msg, StandardCharsets.UTF_8.name());
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            context.startActivity(intent);
        } catch (Exception e) {
            sendOrderSms(context, phone, order);
        }
    }

    public static void showOrderContactDialog(final Context context, final Order order) {
        DataStore ds = DataStore.get();
        final String savedPhone = order.getPhone().isEmpty() ? ds.partyContacts.get(order.getParty()) : order.getPhone();

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_reminder, null);
        builder.setView(dialogView);

        final AlertDialog dialog = builder.create();

        TextView tvTitle = dialogView.findViewById(R.id.tvDialogTitle);
        TextView tvSub = dialogView.findViewById(R.id.tvDialogSub);
        final EditText etPhone = dialogView.findViewById(R.id.etPhone);
        LinearLayout btnCall = dialogView.findViewById(R.id.btnCall);
        LinearLayout btnSms = dialogView.findViewById(R.id.btnSms);
        LinearLayout btnWhatsapp = dialogView.findViewById(R.id.btnWhatsapp);

        tvTitle.setText(order.getParty());
        tvSub.setText("Order: " + order.getCommodity() + " (৳ " + Util.fmt(order.getAmount()) + ") - " + order.getStatus());
        if (savedPhone != null && !savedPhone.isEmpty()) {
            etPhone.setText(savedPhone);
        }

        final View.OnClickListener phoneSaver = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String ph = etPhone.getText().toString().trim();
                if (!ph.isEmpty()) {
                    DataStore.get().partyContacts.put(order.getParty(), ph);
                    order.setPhone(ph);
                    DataStore.get().save();
                }
            }
        };

        btnCall.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                phoneSaver.onClick(v);
                callCustomer(context, etPhone.getText().toString().trim());
                dialog.dismiss();
            }
        });

        btnSms.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                phoneSaver.onClick(v);
                sendOrderSms(context, etPhone.getText().toString().trim(), order);
                dialog.dismiss();
            }
        });

        btnWhatsapp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                phoneSaver.onClick(v);
                sendOrderWhatsApp(context, etPhone.getText().toString().trim(), order);
                dialog.dismiss();
            }
        });

        dialog.show();
    }
}
