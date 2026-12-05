package com.khata.ledger;

import org.junit.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.*;

public class LedgerBalanceTest {

    @Test
    public void testBalanceDueCalculation() {
        List<Ledger> entries = new ArrayList<>();

        // Case 1: Debit = 1000, Credit = 400 -> Due = 600
        Ledger e1 = new Ledger();
        e1.setParty("Karim");
        e1.setType("debit");
        e1.setAmount(1000.0);
        entries.add(e1);

        Ledger e2 = new Ledger();
        e2.setParty("Karim");
        e2.setType("credit");
        e2.setAmount(400.0);
        entries.add(e2);

        double due = Util.getPartyBalanceDue(entries, "Karim");
        assertEquals(600.0, due, 0.001);

        // Case 2: Overpayment (Credit = 1000, Debit = 400) -> Due = -600 (Advance 600)
        List<Ledger> entries2 = new ArrayList<>();
        Ledger e3 = new Ledger();
        e3.setParty("Rahim");
        e3.setType("debit");
        e3.setAmount(400.0);
        entries2.add(e3);

        Ledger e4 = new Ledger();
        e4.setParty("Rahim");
        e4.setType("credit");
        e4.setAmount(1000.0);
        entries2.add(e4);

        double due2 = Util.getPartyBalanceDue(entries2, "Rahim");
        assertEquals(-600.0, due2, 0.001);

        // Case 3: No entries
        assertEquals(0.0, Util.getPartyBalanceDue(new ArrayList<>(), "Unknown"), 0.001);
    }

    @Test
    public void testOverdueFIFOPartialPayment() {
        List<Ledger> entries = new ArrayList<>();

        // Jan 1: Debit 1000
        Ledger e1 = new Ledger();
        e1.setId(1);
        e1.setParty("CustomerA");
        e1.setDate("2024-01-01");
        e1.setType("debit");
        e1.setAmount(1000.0);
        entries.add(e1);

        // Jan 15: Credit 400 (partial payment)
        Ledger e2 = new Ledger();
        e2.setId(2);
        e2.setParty("CustomerA");
        e2.setDate("2024-01-15");
        e2.setType("credit");
        e2.setAmount(400.0);
        entries.add(e2);

        long days = Util.getPartyOverdueDays(entries, "CustomerA");
        long expectedDays = Util.daysSince("2024-01-01");
        assertEquals(expectedDays, days);
    }

    @Test
    public void testOverdueFIFOFullPaymentPastDebit() {
        List<Ledger> entries = new ArrayList<>();

        // Jan 1: Debit 1000
        Ledger e1 = new Ledger();
        e1.setId(1);
        e1.setParty("CustomerB");
        e1.setDate("2024-01-01");
        e1.setType("debit");
        e1.setAmount(1000.0);
        entries.add(e1);

        // Jan 10: Credit 1000 (fully pays Jan 1 debit)
        Ledger e2 = new Ledger();
        e2.setId(2);
        e2.setParty("CustomerB");
        e2.setDate("2024-01-10");
        e2.setType("credit");
        e2.setAmount(1000.0);
        entries.add(e2);

        // May 1: Debit 500 (unpaid)
        Ledger e3 = new Ledger();
        e3.setId(3);
        e3.setParty("CustomerB");
        e3.setDate("2024-05-01");
        e3.setType("debit");
        e3.setAmount(500.0);
        entries.add(e3);

        long days = Util.getPartyOverdueDays(entries, "CustomerB");
        long expectedDays = Util.daysSince("2024-05-01");
        assertEquals(expectedDays, days);
    }

    @Test
    public void testOverdueOverpaymentAndNoEntries() {
        List<Ledger> entries = new ArrayList<>();

        // Debit 500, Credit 1000 -> Overpaid
        Ledger e1 = new Ledger();
        e1.setId(1);
        e1.setParty("CustomerC");
        e1.setDate("2024-01-01");
        e1.setType("debit");
        e1.setAmount(500.0);
        entries.add(e1);

        Ledger e2 = new Ledger();
        e2.setId(2);
        e2.setParty("CustomerC");
        e2.setDate("2024-01-05");
        e2.setType("credit");
        e2.setAmount(1000.0);
        entries.add(e2);

        long days = Util.getPartyOverdueDays(entries, "CustomerC");
        assertEquals(0, days);

        // No entries
        assertEquals(0, Util.getPartyOverdueDays(new ArrayList<>(), "None"));
    }
}
