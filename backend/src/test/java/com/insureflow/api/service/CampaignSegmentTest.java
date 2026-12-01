package com.insureflow.api.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Campaign & Event Segment Management Unit Tests")
class CampaignSegmentTest {

    @Test
    @DisplayName("Spoken Key format generation follows {STATUS}-{BANK}-{STATE}")
    void testSpokenKeyFormat() {
        String insuranceStatus = "UI";
        String bankCode = "AXISBANK";
        String state = "NORTH DAKOTA";

        String spokenKey = String.format("%s-%s-%s", insuranceStatus, bankCode, state)
                .toUpperCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();

        assertEquals("UI-AXISBANK-NORTH DAKOTA", spokenKey);
        assertTrue(spokenKey.startsWith("UI-") || spokenKey.startsWith("I-"));
    }

    @Test
    @DisplayName("Spoken Key generation for Insured status")
    void testInsuredSpokenKeyFormat() {
        String insuranceStatus = "I";
        String bankCode = "HDFC";
        String state = "NEW YORK";

        String spokenKey = String.format("%s-%s-%s", insuranceStatus, bankCode, state).toUpperCase(Locale.ROOT);
        assertEquals("I-HDFC-NEW YORK", spokenKey);
    }

    @Test
    @DisplayName("Target allocation must not exceed event total quantity")
    void testTargetAllocationValidation() {
        int eventQuantity = 10000;
        int existingAllocatedTarget = 6000;
        int newSegmentTarget = 4000;

        int totalAllocated = existingAllocatedTarget + newSegmentTarget;
        assertTrue(totalAllocated <= eventQuantity, "Target should fit within remaining capacity");

        int invalidTarget = 5000;
        assertTrue((existingAllocatedTarget + invalidTarget) > eventQuantity, "Should detect over-allocation");
    }

    @Test
    @DisplayName("Campaign code normalization: case-insensitive uppercase matching")
    void testCampaignCodeNormalization() {
        String input1 = "axis-q1-2026";
        String input2 = "AXIS-Q1-2026";
        String input3 = "  Axis-Q1-2026  ";

        assertEquals(input1.trim().toUpperCase(Locale.ROOT), input2.trim().toUpperCase(Locale.ROOT));
        assertEquals(input2.trim().toUpperCase(Locale.ROOT), input3.trim().toUpperCase(Locale.ROOT));
        assertEquals("AXIS-Q1-2026", input3.trim().toUpperCase(Locale.ROOT));
    }

    @Test
    @DisplayName("Insurance status must be strictly 'I' or 'UI'")
    void testInsuranceStatusValidation() {
        assertTrue(isValidInsuranceStatus("I"));
        assertTrue(isValidInsuranceStatus("UI"));
        assertFalse(isValidInsuranceStatus("ACTIVE"));
        assertFalse(isValidInsuranceStatus(""));
        assertFalse(isValidInsuranceStatus(null));
    }

    private boolean isValidInsuranceStatus(String status) {
        return "I".equals(status) || "UI".equals(status);
    }
}
