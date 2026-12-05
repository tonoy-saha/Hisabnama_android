package com.khata.ledger;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class PersonalFragment extends Fragment {
    private static final String ALL_MONTHS = "__all_months__";

    private String search = "";
    private String monthFilter = Util.today().substring(0, 7);
    private boolean building = false;

    private final List<Expense> shown = new ArrayList<>();
    private final List<String> monthKeys = new ArrayList<>();
    private final List<String> monthLabels = new ArrayList<>();

    private TextView tvMonth, tvEmptyExpense;
    private View monthSummary;
    private Button btnAddExpense, btnReport, btnClearExpense;
    private EditText etSearch;
    private Spinner spMonthFilter;
    private RecyclerView rvExpense;
    private ExpenseAdapter expenseAdapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_personal, container, false);
        tvMonth = view.findViewById(R.id.tvMonth);
        monthSummary = view.findViewById(R.id.monthSummary);
        btnAddExpense = view.findViewById(R.id.btnAddExpense);
        btnReport = view.findViewById(R.id.btnReport);
        btnClearExpense = view.findViewById(R.id.btnClearExpense);
        etSearch = view.findViewById(R.id.etSearch);
        spMonthFilter = view.findViewById(R.id.spMonthFilter);
        rvExpense = view.findViewById(R.id.rvExpense);
        tvEmptyExpense = view.findViewById(R.id.tvEmptyExpense);

        expenseAdapter = new ExpenseAdapter(shown, getContext(), new ExpenseAdapter.Listener() {
            @Override
            public void onEdit(Expense expense) {
                Intent intent = new Intent(getContext(), ExpenseEntryActivity.class);
                intent.putExtra(ExpenseEntryActivity.EXTRA_ID, expense.getId());
                startActivity(intent);
            }

            @Override
            public void onDelete(Expense expense) {
                deleteExpense(expense);
            }
        });
        rvExpense.setAdapter(expenseAdapter);
        rvExpense.setLayoutManager(new LinearLayoutManager(getContext()));

        btnAddExpense.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(getContext(), ExpenseEntryActivity.class));
            }
        });
        btnReport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(getContext(), ReportActivity.class));
            }
        });

        btnClearExpense.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(requireContext())
                        .setMessage(R.string.confirmClearExpense)
                        .setPositiveButton(R.string.yes, (d, w) -> {
                            DataStore.get().expenses.clear();
                            DataStore.get().save();
                            refreshAll();
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            }
        });

        Util.watch(etSearch, () -> {
            String s = etSearch.getText().toString();
            if (!building && !s.equals(search)) {
                search = s;
                refresh();
            }
        });

        Util.onSelect(spMonthFilter, pos -> {
            if (building || pos >= monthKeys.size()) return;
            String mk = monthKeys.get(pos);
            if (!mk.equals(monthFilter)) {
                monthFilter = mk;
                refresh();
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
        DataStore ds = DataStore.get();
        java.util.TreeSet<String> set = new java.util.TreeSet<>(Collections.reverseOrder());
        String thisMonth = Util.today().substring(0, 7);
        set.add(thisMonth);
        for (Expense e : ds.expenses) {
            if (e.getDate().length() >= 7) set.add(e.getDate().substring(0, 7));
        }

        building = true;
        monthKeys.clear();
        monthLabels.clear();

        monthKeys.add(thisMonth);
        monthLabels.add("This Month (" + Util.monthName(requireContext(), Integer.parseInt(thisMonth.substring(5))) + " " + thisMonth.substring(0, 4) + ")");

        monthKeys.add(ALL_MONTHS);
        monthLabels.add("All Months");

        for (String m : set) {
            if (!m.equals(thisMonth)) {
                monthKeys.add(m);
                try {
                    int monInt = Integer.parseInt(m.substring(5));
                    monthLabels.add(Util.monthName(requireContext(), monInt) + " " + m.substring(0, 4));
                } catch (Exception e) {
                    monthLabels.add(m);
                }
            }
        }

        Util.setItems(requireContext(), spMonthFilter, monthLabels);
        int mi = monthKeys.indexOf(monthFilter);
        if (mi < 0) monthFilter = thisMonth;
        spMonthFilter.setSelection(Math.max(mi, 0), false);
        etSearch.setText(search);
        building = false;

        refresh();
    }

    private void refresh() {
        DataStore ds = DataStore.get();
        String term = search.toLowerCase(Locale.ROOT);

        shown.clear();
        java.util.Map<String, double[]> byCat = new java.util.LinkedHashMap<>();
        java.util.Map<String, String> catType = new java.util.LinkedHashMap<>();

        double c = 0, d = 0;

        for (Expense e : ds.expenses) {
            if (term.isEmpty()) {
                if (!ALL_MONTHS.equals(monthFilter) && !e.getDate().startsWith(monthFilter)) {
                    continue;
                }
            } else {
                // Search across ALL dates by Category, Label, Note, or Date (e.g. yyyy-mm-dd or yyyy-mm)
                boolean matchesCategory = e.getCategory().toLowerCase(Locale.ROOT).contains(term);
                boolean matchesLabel = Util.catLabel(requireContext(), e.getCategory()).toLowerCase(Locale.ROOT).contains(term);
                boolean matchesNote = e.getNote().toLowerCase(Locale.ROOT).contains(term);
                boolean matchesDate = e.getDate().toLowerCase(Locale.ROOT).contains(term);

                if (!matchesCategory && !matchesLabel && !matchesNote && !matchesDate) {
                    continue;
                }
            }

            shown.add(e);

            if ("credit".equals(e.getType())) c += e.getAmount();
            else d += e.getAmount();

            double[] t = byCat.get(e.getCategory());
            if (t == null) {
                t = new double[]{0};
                byCat.put(e.getCategory(), t);
                catType.put(e.getCategory(), e.getType());
            }
            t[0] += e.getAmount();
        }

        Collections.sort(shown, (x, y) -> y.getDate().compareTo(x.getDate()));
        expenseAdapter.notifyDataSetChanged();
        tvEmptyExpense.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);

        View chartCard = getView() != null ? getView().findViewById(R.id.chartCard) : null;
        ExpenseChartView chart = getView() != null ? getView().findViewById(R.id.expenseChart) : null;
        if (chartCard != null && chart != null) {
            if (byCat.isEmpty()) {
                chartCard.setVisibility(View.GONE);
            } else {
                chart.setData(byCat, catType, requireContext());
                chartCard.setVisibility(View.VISIBLE);
            }
        }

        Button btnExportCsv = getView() != null ? getView().findViewById(R.id.btnExportCsv) : null;
        if (btnExportCsv != null) {
            btnExportCsv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    CsvExportUtil.exportPersonalCsv(requireActivity());
                }
            });
        }

        String labelText;
        if (!term.isEmpty()) {
            labelText = "Search Results (" + shown.size() + " entries)";
        } else if (ALL_MONTHS.equals(monthFilter)) {
            labelText = "All Months Total";
        } else {
            try {
                int monInt = Integer.parseInt(monthFilter.substring(5));
                labelText = Util.monthName(requireContext(), monInt) + " " + monthFilter.substring(0, 4);
            } catch (Exception ex) {
                labelText = monthFilter;
            }
        }

        tvMonth.setText(labelText);
        Util.bindSummary(monthSummary, getString(R.string.expTotalCredit), getString(R.string.expTotalDebit),
                getString(R.string.expTotalNet), c, d, c - d);
    }

    private void deleteExpense(final Expense expense) {
        final DataStore ds = DataStore.get();
        final int idx = ds.expenses.indexOf(expense);
        if (idx < 0) return;
        ds.expenses.remove(idx);
        ds.save();
        refresh();
        Snackbar.make(requireView(), R.string.deletedText, Snackbar.LENGTH_LONG)
                .setAction(R.string.undoBtn, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        ds.expenses.add(Math.min(idx, ds.expenses.size()), expense);
                        ds.save();
                        refresh();
                    }
                }).show();
    }
}
