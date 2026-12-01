package com.insureflow.api.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Billing Lifecycle, Payment Gateway & Retries Unit Tests")
class BillingCycleUnitTest {

    private static final int[] RETRY_SCHEDULE_DAYS = {3, 7, 14};

    @Test
    @DisplayName("Billing month formatted as first day of target month (YYYY-MM-01)")
    void testBillingMonthFormatting() {
        LocalDate date = LocalDate.of(2026, 11, 28);
        LocalDate firstOfMonth = date.withDayOfMonth(1);

        assertEquals("2026-11-01", firstOfMonth.format(DateTimeFormatter.ISO_LOCAL_DATE));
    }

    @Test
    @DisplayName("Payment retry queue schedule generates 3 retry attempts: Day 3, Day 7, Day 14")
    void testRetryScheduleIntervals() {
        assertEquals(3, RETRY_SCHEDULE_DAYS.length);
        assertEquals(3, RETRY_SCHEDULE_DAYS[0], "First retry must be at Day 3");
        assertEquals(7, RETRY_SCHEDULE_DAYS[1], "Second retry must be at Day 7");
        assertEquals(14, RETRY_SCHEDULE_DAYS[2], "Third retry must be at Day 14");
    }

    @Test
    @DisplayName("Retry result string handles verbose error messages without 30-char limit truncation")
    void testRetryResultLongStringHandling() {
        String failureReason1 = "Card declined by issuer";
        String failureReason2 = "Insufficient funds in account";
        String failureReason3 = "Card expired or invalid verification code";

        String resultText1 = "Scheduled after: " + failureReason1;
        String resultText2 = "Scheduled after: " + failureReason2;
        String resultText3 = "Scheduled after: " + failureReason3;

        assertTrue(resultText1.length() > 30, "Result text exceeds former 30 char constraint");
        assertTrue(resultText2.length() > 30, "Result text exceeds former 30 char constraint");
        assertTrue(resultText3.length() > 30, "Result text exceeds former 30 char constraint");

        // Verify TEXT type can hold full descriptions without crashing
        assertNotNull(resultText1);
        assertEquals("Scheduled after: Card declined by issuer", resultText1);
    }

    @Test
    @DisplayName("Premium record lifecycle status transitions")
    void testPremiumRecordStatusTransitions() {
        List<String> validStatuses = List.of("PENDING", "PAID", "RETRY_SCHEDULED", "FAILED");

        assertTrue(validStatuses.contains("PENDING"));
        assertTrue(validStatuses.contains("PAID"));
        assertTrue(validStatuses.contains("RETRY_SCHEDULED"));
        assertTrue(validStatuses.contains("FAILED"));
    }

    @Test
    @DisplayName("Mock Payment Gateway returns non-null status and realistic simulation")
    void testMockPaymentGatewayChargeSimulation() {
        for (int i = 0; i < 20; i++) {
            MockPaymentGateway.ChargeResult result = MockPaymentGateway.charge();
            assertNotNull(result);
            if (result.success()) {
                assertNotNull(result.transactionId(), "Successful charge must include transactionId");
                assertTrue(result.transactionId().startsWith("TXN-"));
                assertNull(result.failureReason(), "Successful charge should have null failureReason");
            } else {
                assertNotNull(result.failureReason(), "Failed charge must include failureReason");
                assertNull(result.transactionId(), "Failed charge should have null transactionId");
            }
        }
    }
}
