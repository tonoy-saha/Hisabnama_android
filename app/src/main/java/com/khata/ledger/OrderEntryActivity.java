package com.khata.ledger;

import android.os.Bundle;
import android.view.View;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;

public class OrderEntryActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "order_id";

    private EditText etDate, etPhone, etQty, etAmount, etNote;
    private AutoCompleteTextView actParty, actCommodity;
    private Spinner spUnit, spStatus;
    private Button btnSave, btnCancel;
    private TextView btnBack, tvPageTitle;

    private final List<String> statusList = Arrays.asList(
            Order.STATUS_RECEIVED, Order.STATUS_PROCESSING,
            Order.STATUS_DELIVERED, Order.STATUS_CANCELLED);

    private Order editing;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_order_entry);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        final DataStore ds = DataStore.get();
        if (!ds.isLoaded()) {
            finish();
            return;
        }

        btnBack = findViewById(R.id.btnBack);
        tvPageTitle = findViewById(R.id.tvPageTitle);
        etDate = findViewById(R.id.etDate);
        actParty = findViewById(R.id.actParty);
        etPhone = findViewById(R.id.etPhone);
        actCommodity = findViewById(R.id.actCommodity);
        etQty = findViewById(R.id.etQty);
        spUnit = findViewById(R.id.spUnit);
        etAmount = findViewById(R.id.etAmount);
        spStatus = findViewById(R.id.spStatus);
        etNote = findViewById(R.id.etNote);
        btnSave = findViewById(R.id.btnSave);
        btnCancel = findViewById(R.id.btnCancel);

        if (getIntent().hasExtra(EXTRA_ID)) {
            double id = getIntent().getDoubleExtra(EXTRA_ID, -1);
            for (Order o : ds.orders) {
                if (o.getId() == id) editing = o;
            }
        }

        Util.dateField(this, etDate, editing != null ? editing.getDate() : Util.today());

        TreeSet<String> parties = new TreeSet<>();
        TreeSet<String> commodities = new TreeSet<>();
        for (Ledger e : ds.entries) {
            if (!e.getParty().isEmpty()) parties.add(e.getParty());
            if (!e.getCommodity().isEmpty()) commodities.add(e.getCommodity());
        }
        for (Stock s : ds.stock) {
            if (!s.getCommodity().isEmpty()) commodities.add(s.getCommodity());
        }
        for (Order o : ds.orders) {
            if (!o.getParty().isEmpty()) parties.add(o.getParty());
            if (!o.getCommodity().isEmpty()) commodities.add(o.getCommodity());
        }
        Util.autoComplete(this, actParty, new ArrayList<>(parties));
        Util.autoComplete(this, actCommodity, new ArrayList<>(commodities));
        actParty.setOnItemClickListener((parent, view, pos, id) -> {
            String contact = ds.partyContacts.get(actParty.getText().toString());
            if (contact != null && etPhone.getText().length() == 0) etPhone.setText(contact);
        });

        Util.setItems(this, spUnit, Arrays.asList(
                getString(R.string.unitKg), getString(R.string.unitPiece),
                getString(R.string.unitGram), getString(R.string.unitOthers)));

        Util.setItems(this, spStatus, statusList);

        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submit();
            }
        });
        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        if (editing != null) {
            tvPageTitle.setText("Edit Order");
            btnSave.setText(R.string.saveChangesBtn);
            btnCancel.setVisibility(View.VISIBLE);

            actParty.setText(editing.getParty());
            actParty.dismissDropDown();
            String phone = !editing.getPhone().isEmpty() ? editing.getPhone() : ds.partyContacts.get(editing.getParty());
            etPhone.setText(phone == null ? "" : phone);
            actCommodity.setText(editing.getCommodity());
            actCommodity.dismissDropDown();
            etQty.setText(Util.plain(editing.getQuantity()));
            etAmount.setText(Util.plain(editing.getAmount()));
            etNote.setText(editing.getNote());

            int ui = Arrays.asList(Util.UNITS).indexOf(editing.getUnit());
            spUnit.setSelection(ui < 0 ? 1 : ui);

            int si = statusList.indexOf(editing.getStatus());
            spStatus.setSelection(si < 0 ? 0 : si);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (DataStore.get().isLoaded()) DataStore.get().flush();
    }

    private void submit() {
        DataStore ds = DataStore.get();
        String party = actParty.getText().toString().trim();
        String commodity = actCommodity.getText().toString().trim();
        double qty = Util.parse(etQty);
        double amount = Util.parse(etAmount);

        if (party.isEmpty() || commodity.isEmpty()) {
            Util.toast(this, getString(R.string.fillRequired));
            return;
        }

        String phone = etPhone.getText().toString().trim();
        if (!phone.isEmpty()) ds.partyContacts.put(party, phone);

        Order o = editing != null ? editing : new Order();
        String date = etDate.getText().toString().trim();
        o.setDate(date.isEmpty() ? Util.today() : date);
        o.setParty(party);
        o.setPhone(phone);
        o.setCommodity(commodity);
        o.setQuantity(qty <= 0 ? 1 : qty);
        o.setUnit(Util.UNITS[Math.max(0, spUnit.getSelectedItemPosition())]);
        o.setAmount(amount);
        o.setStatus(statusList.get(Math.max(0, spStatus.getSelectedItemPosition())));
        o.setNote(etNote.getText().toString().trim());

        if (editing == null) ds.orders.add(o);
        ds.save();

        Util.toast(this, getString(R.string.savedText));
        finish();
    }
}
