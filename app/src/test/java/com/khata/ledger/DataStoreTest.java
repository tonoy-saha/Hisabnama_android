package com.khata.ledger;

import org.junit.Test;
import java.util.Map;
import static org.junit.Assert.*;

public class DataStoreTest {

    @Test
    public void testLedgerMappingAndId() {
        Ledger ledger = new Ledger();
        ledger.setId(1001.0);
        ledger.setParty("Karim");
        ledger.setAmount(1000.0);
        ledger.setType("debit");

        Map<String, Object> map = ledger.toMap();
        assertEquals(1001.0, map.get("id"));

        Ledger restored = Ledger.fromMap(map);
        assertEquals(1001.0, restored.getId(), 0.001);
        assertEquals("Karim", restored.getParty());
        assertEquals(1000.0, restored.getAmount(), 0.001);
        assertEquals("debit", restored.getType());
    }

    @Test
    public void testOrderMappingAndStatus() {
        Order order = new Order();
        order.setId(2002.0);
        order.setParty("Standard Corp");
        order.setAmount(5000.0);
        order.setStatus(Order.STATUS_DELIVERED);

        Map<String, Object> map = order.toMap();
        assertEquals(2002.0, map.get("id"));

        Order restored = Order.fromMap(map);
        assertEquals(2002.0, restored.getId(), 0.001);
        assertEquals("Standard Corp", restored.getParty());
        assertEquals(Order.STATUS_DELIVERED, restored.getStatus());
    }
}
