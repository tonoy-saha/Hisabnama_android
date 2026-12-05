package com.khata.ledger;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class OrdersFragment extends Fragment {
    private static final String ALL_STATUS = "__all_status__";

    private String statusFilter = ALL_STATUS;
    private String search = "";
    private boolean building = false;

    private final List<Order> shown = new ArrayList<>();
    private final List<String> statusItems = new ArrayList<>();

    private EditText etSearch;
    private Spinner spStatusFilter;
    private LinearLayout orderSummaryCard, summaryRows;
    private RecyclerView rvOrders;
    private TextView tvEmptyOrders;
    private Button btnAddOrder, btnExportCsv, btnClearAll;
    private OrderAdapter orderAdapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_orders, container, false);
        etSearch = view.findViewById(R.id.etSearch);
        spStatusFilter = view.findViewById(R.id.spStatusFilter);
        orderSummaryCard = view.findViewById(R.id.orderSummaryCard);
        summaryRows = view.findViewById(R.id.summaryRows);
        rvOrders = view.findViewById(R.id.rvOrders);
        tvEmptyOrders = view.findViewById(R.id.tvEmptyOrders);
        btnAddOrder = view.findViewById(R.id.btnAddOrder);
        btnExportCsv = view.findViewById(R.id.btnExportCsv);
        btnClearAll = view.findViewById(R.id.btnClearAll);

        orderAdapter = new OrderAdapter(shown, getContext(), new OrderAdapter.Listener() {
            @Override
            public void onEdit(Order order) {
                Intent intent = new Intent(getContext(), OrderEntryActivity.class);
                intent.putExtra(OrderEntryActivity.EXTRA_ID, order.getId());
                startActivity(intent);
            }

            @Override
            public void onDelete(Order order) {
                deleteOrder(order);
            }

            @Override
            public void onStatusChange(Order order) {
                showStatusDialog(order);
            }

            @Override
            public void onConvertToLedger(Order order) {
                convertToLedger(order);
            }
        });

        rvOrders.setAdapter(orderAdapter);
        rvOrders.setLayoutManager(new LinearLayoutManager(getContext()));

        Util.watch(etSearch, () -> {
            String s = etSearch.getText().toString();
            if (!building && !s.equals(search)) {
                search = s;
                refresh();
            }
        });

        Util.onSelect(spStatusFilter, pos -> {
            if (building || pos >= statusItems.size()) return;
            String v = pos == 0 ? ALL_STATUS : statusItems.get(pos);
            if (!v.equals(statusFilter)) {
                statusFilter = v;
                refresh();
            }
        });

        btnAddOrder.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(getContext(), OrderEntryActivity.class));
            }
        });
        btnExportCsv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                CsvExportUtil.exportOrdersCsv(requireActivity());
            }
        });

        btnClearAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(requireContext())
                        .setMessage(R.string.confirmClearOrders)
                        .setPositiveButton(R.string.yes, (d, w) -> {
                            DataStore.get().orders.clear();
                            DataStore.get().save();
                            refreshAll();
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            }
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshAll();
    }

    private void refreshAll() {
        building = true;
        statusItems.clear();
        statusItems.add(getString(R.string.allOrders));
        statusItems.add(Order.STATUS_RECEIVED);
        statusItems.add(Order.STATUS_PROCESSING);
        statusItems.add(Order.STATUS_DELIVERED);
        statusItems.add(Order.STATUS_CANCELLED);

        Util.setItems(requireContext(), spStatusFilter, statusItems);
        int si = statusItems.indexOf(statusFilter);
        if (si < 0) statusFilter = ALL_STATUS;
        spStatusFilter.setSelection(Math.max(si, 0), false);
        etSearch.setText(search);
        building = false;

        refresh();
    }

    private void refresh() {
        DataStore ds = DataStore.get();
        String term = search.toLowerCase(Locale.ROOT);

        shown.clear();
        int countReceived = 0;
        int countDelivered = 0;
        double totalAmount = 0;

        for (Order o : ds.orders) {
            if (!ALL_STATUS.equals(statusFilter) && !o.getStatus().equalsIgnoreCase(statusFilter)) continue;
            if (!term.isEmpty() && !(o.getParty().toLowerCase(Locale.ROOT).contains(term)
                    || o.getCommodity().toLowerCase(Locale.ROOT).contains(term)
                    || o.getNote().toLowerCase(Locale.ROOT).contains(term)
                    || o.getStatus().toLowerCase(Locale.ROOT).contains(term))) continue;

            shown.add(o);
            totalAmount += o.getAmount();
            if (Order.STATUS_RECEIVED.equalsIgnoreCase(o.getStatus()) || Order.STATUS_PROCESSING.equalsIgnoreCase(o.getStatus())) {
                countReceived++;
            } else if (Order.STATUS_DELIVERED.equalsIgnoreCase(o.getStatus())) {
                countDelivered++;
            }
        }

        Collections.sort(shown, (x, y) -> y.getDate().compareTo(x.getDate()));
        orderAdapter.notifyDataSetChanged();

        rvOrders.setVisibility(shown.isEmpty() ? View.GONE : View.VISIBLE);
        tvEmptyOrders.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);

        if (summaryRows != null && orderSummaryCard != null) {
            if (shown.isEmpty()) {
                orderSummaryCard.setVisibility(View.GONE);
            } else {
                summaryRows.removeAllViews();
                LayoutInflater inflater = LayoutInflater.from(getContext());
                int blue = ContextCompat.getColor(requireContext(), R.color.creditBlue);
                int ink = ContextCompat.getColor(requireContext(), R.color.textPrimary);

                Util.addKv(inflater, summaryRows, "Total Orders", String.valueOf(shown.size()), ink);
                Util.addKv(inflater, summaryRows, "Pending / In-Progress", String.valueOf(countReceived), ink);
                Util.addKv(inflater, summaryRows, "Delivered Orders", String.valueOf(countDelivered), blue);
                Util.addKv(inflater, summaryRows, "Total Orders Value", "৳ " + Util.fmt(totalAmount), blue);
                orderSummaryCard.setVisibility(View.VISIBLE);
            }
        }
    }

    private void showStatusDialog(final Order order) {
        final String[] statuses = {Order.STATUS_RECEIVED, Order.STATUS_PROCESSING, Order.STATUS_DELIVERED, Order.STATUS_CANCELLED};
        new AlertDialog.Builder(requireContext())
                .setTitle("Update Order Status")
                .setItems(statuses, (dialog, which) -> {
                    order.setStatus(statuses[which]);
                    DataStore.get().save();
                    refresh();
                })
                .show();
    }

    private void convertToLedger(final Order order) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Add to Business Ledger")
                .setMessage("Create a Debit (money owed) entry for " + order.getParty() + " for ৳ " + Util.fmt(order.getAmount()) + "?")
                .setPositiveButton("Add Entry", (dialog, which) -> {
                    DataStore ds = DataStore.get();
                    Ledger e = new Ledger();
                    e.setDate(order.getDate().isEmpty() ? Util.today() : order.getDate());
                    e.setParty(order.getParty());
                    e.setPhone(order.getPhone());
                    e.setCommodity(order.getCommodity());
                    e.setQuantity(order.getQuantity());
                    e.setUnit(order.getUnit());
                    e.setAmount(order.getAmount());
                    e.setRate(order.getQuantity() > 0 ? order.getAmount() / order.getQuantity() : order.getAmount());
                    e.setType("debit");
                    e.setNote("From Order: " + order.getNote());

                    ds.entries.add(e);
                    order.setStatus(Order.STATUS_DELIVERED);
                    ds.save();
                    refresh();
                    Util.toast(requireContext(), getString(R.string.addedToLedger));
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void deleteOrder(final Order order) {
        final DataStore ds = DataStore.get();
        final int idx = ds.orders.indexOf(order);
        if (idx < 0) return;
        ds.orders.remove(idx);
        ds.save();
        refreshAll();
        Snackbar.make(requireView(), R.string.deletedText, Snackbar.LENGTH_LONG)
                .setAction(R.string.undoBtn, v -> {
                    ds.orders.add(Math.min(idx, ds.orders.size()), order);
                    ds.save();
                    refreshAll();
                }).show();
    }
}
