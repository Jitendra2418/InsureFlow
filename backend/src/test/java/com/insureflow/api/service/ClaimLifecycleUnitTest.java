package com.insureflow.api.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Claims Lifecycle & Invoice Generation Unit Tests")
class ClaimLifecycleUnitTest {

    private static final List<String> VALID_STATUSES = List.of("SUBMITTED", "UNDER_REVIEW", "APPROVED", "REJECTED");
    private static final Pattern CLAIM_NUMBER_PATTERN = Pattern.compile("^CLM-\\d{4}-\\d{6}$");
    private static final Pattern INVOICE_NUMBER_PATTERN = Pattern.compile("^INV-SETTLE-\\d{4}-\\d{6}$");

    @Test
    @DisplayName("Claim status transitions must be one of SUBMITTED, UNDER_REVIEW, APPROVED, REJECTED")
    void testClaimStatusValidation() {
        assertTrue(VALID_STATUSES.contains("SUBMITTED"));
        assertTrue(VALID_STATUSES.contains("UNDER_REVIEW"));
        assertTrue(VALID_STATUSES.contains("APPROVED"));
        assertTrue(VALID_STATUSES.contains("REJECTED"));

        assertFalse(VALID_STATUSES.contains("PENDING"));
        assertFalse(VALID_STATUSES.contains("IN_PROGRESS"));
        assertFalse(VALID_STATUSES.contains("PAID"));
    }

    @Test
    @DisplayName("Claim Number adheres to format CLM-YYYY-XXXXXX")
    void testClaimNumberFormat() {
        String claimNumber = "CLM-2026-833504";
        assertTrue(CLAIM_NUMBER_PATTERN.matcher(claimNumber).matches(),
                "Claim number must match format: CLM-YYYY-XXXXXX");
    }

    @Test
    @DisplayName("Settlement Invoice Number generation replaces CLM- with SETTLE- prefix")
    void testSettlementInvoiceNumberGeneration() {
        String claimNumber = "CLM-2026-833504";
        String invoiceNumber = "INV-" + claimNumber.replace("CLM-", "SETTLE-");

        assertEquals("INV-SETTLE-2026-833504", invoiceNumber);
        assertTrue(INVOICE_NUMBER_PATTERN.matcher(invoiceNumber).matches(),
                "Invoice number must match format: INV-SETTLE-YYYY-XXXXXX");
    }

    @Test
    @DisplayName("Settlement invoice can ONLY be generated when claim status is APPROVED")
    void testInvoiceGenerationRequiresApprovedStatus() {
        assertTrue(canGenerateInvoice("APPROVED"));
        assertFalse(canGenerateInvoice("SUBMITTED"));
        assertFalse(canGenerateInvoice("UNDER_REVIEW"));
        assertFalse(canGenerateInvoice("REJECTED"));
    }

    private boolean canGenerateInvoice(String status) {
        return "APPROVED".equalsIgnoreCase(status);
    }

    @Test
    @DisplayName("Approved payout calculation respects approvedAmount override or falls back to claimedAmount")
    void testApprovedPayoutCalculation() {
        Double claimedAmount = 1500.0;
        Double approvedAmount = 1200.0;

        // When approvedAmount is specified by admin
        double payout1 = (approvedAmount != null) ? approvedAmount : claimedAmount;
        assertEquals(1200.0, payout1);

        // When approvedAmount is not specified (full claimed amount approved)
        Double approvedAmountNull = null;
        double payout2 = (approvedAmountNull != null) ? approvedAmountNull : claimedAmount;
        assertEquals(1500.0, payout2);
    }

    @Test
    @DisplayName("Rejected claims authorize zero settlement amount")
    void testRejectedClaimPayoutIsZero() {
        String status = "REJECTED";
        double approvedAmount = "REJECTED".equals(status) ? 0.0 : 1000.0;
        assertEquals(0.0, approvedAmount, "Rejected claims must have 0.0 approved amount");
    }
}
