package com.khata.ledger;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.OrderViewHolder> {

    public interface Listener {
        void onEdit(Order order);
        void onDelete(Order order);
        void onStatusChange(Order order);
        void onConvertToLedger(Order order);
    }

    private final List<Order> orders;
    private final Context context;
    private final Listener listener;

    public OrderAdapter(List<Order> orders, Context context, Listener listener) {
        this.orders = orders;
        this.context = context;
        this.listener = listener;
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_order, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        final Order order = orders.get(position);

        holder.mDate.setText(order.getDate());
        holder.mParty.setText(order.getParty());
        holder.mAmount.setText("৳ " + Util.fmt(order.getAmount()));

        String detail = order.getCommodity();
        if (order.getQuantity() > 0) {
            detail += " · " + Util.fmt(order.getQuantity()) + " " + Util.unitLabel(context, order.getUnit());
        }
        holder.mDetail.setText(detail);

        holder.mNote.setText(order.getNote());
        holder.mNote.setVisibility(order.getNote().isEmpty() ? View.GONE : View.VISIBLE);

        String status = order.getStatus();
        holder.mStatus.setText(status);

        int statusColor;
        if (Order.STATUS_DELIVERED.equalsIgnoreCase(status)) {
            statusColor = ContextCompat.getColor(context, R.color.creditBlue);
        } else if (Order.STATUS_CANCELLED.equalsIgnoreCase(status)) {
            statusColor = ContextCompat.getColor(context, R.color.debitRed);
        } else if (Order.STATUS_PROCESSING.equalsIgnoreCase(status)) {
            statusColor = ContextCompat.getColor(context, R.color.brandBlue);
        } else {
            statusColor = ContextCompat.getColor(context, R.color.textPrimary);
        }
        holder.mStatus.setTextColor(statusColor);

        holder.mStatus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onStatusChange(order);
            }
        });
        holder.mConvertToLedger.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onConvertToLedger(order);
            }
        });

        holder.mEdit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onEdit(order);
            }
        });
        holder.mDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onDelete(order);
            }
        });

        final String phone = order.getPhone().isEmpty() ? DataStore.get().partyContacts.get(order.getParty()) : order.getPhone();

        holder.mCall.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (phone == null || phone.trim().isEmpty()) {
                    ReminderUtil.showOrderContactDialog(context, order);
                } else {
                    ReminderUtil.callCustomer(context, phone);
                }
            }
        });

        holder.mSms.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (phone == null || phone.trim().isEmpty()) {
                    ReminderUtil.showOrderContactDialog(context, order);
                } else {
                    ReminderUtil.sendOrderSms(context, phone, order);
                }
            }
        });

        holder.mWhatsapp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (phone == null || phone.trim().isEmpty()) {
                    ReminderUtil.showOrderContactDialog(context, order);
                } else {
                    ReminderUtil.sendOrderWhatsApp(context, phone, order);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return orders == null ? 0 : orders.size();
    }

    public static class OrderViewHolder extends RecyclerView.ViewHolder {
        TextView mDate, mStatus, mParty, mAmount, mDetail, mNote, mConvertToLedger;
        View mCall, mSms, mWhatsapp, mEdit, mDelete;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            mDate = itemView.findViewById(R.id.tvDate);
            mStatus = itemView.findViewById(R.id.tvStatus);
            mParty = itemView.findViewById(R.id.tvParty);
            mAmount = itemView.findViewById(R.id.tvAmount);
            mDetail = itemView.findViewById(R.id.tvDetail);
            mNote = itemView.findViewById(R.id.tvNote);
            mConvertToLedger = itemView.findViewById(R.id.btnConvertToLedger);
            mCall = itemView.findViewById(R.id.btnCall);
            mSms = itemView.findViewById(R.id.btnSms);
            mWhatsapp = itemView.findViewById(R.id.btnWhatsapp);
            mEdit = itemView.findViewById(R.id.btnEdit);
            mDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
