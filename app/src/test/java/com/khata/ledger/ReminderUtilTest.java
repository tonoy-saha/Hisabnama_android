package com.khata.ledger;

import org.junit.Test;
import static org.junit.Assert.*;

public class ReminderUtilTest {

    @Test
    public void testOrderMessageFormatting() {
        Order order = new Order();
        order.setParty("Rahim Store");
        order.setCommodity("Rice");
        order.setQuantity(50);
        order.setUnit("kg");
        order.setAmount(3500.0);
        order.setStatus(Order.STATUS_PROCESSING);

        String msg = ReminderUtil.getOrderMessage(null, order);
        System.out.println("ORDER MSG: " + msg);
        assertNotNull(msg);
        assertTrue(msg.contains("Rahim Store"));
        assertTrue(msg.contains("Rice"));
        assertTrue(msg.contains("Processing"));
    }

    @Test
    public void testCustomerReminderMessageFormatting() {
        String msg = ReminderUtil.getReminderMessage(null, "Karim", 600.0);
        assertNotNull(msg);
        assertTrue(msg.contains("Karim"));
        assertTrue(msg.contains("600.00"));
    }

    @Test
    public void testIdKeyGeneration() {
        assertEquals("12345", DataStore.idKey(12345.0));
        assertEquals("12345_5", DataStore.idKey(12345.5));
    }
}
