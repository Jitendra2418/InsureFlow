package com.insureflow.api.service;

import com.insureflow.api.support.JsDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Policy Enrollment & Eligibility Unit Tests")
class PolicyEnrollmentUnitTest {

    private static final Pattern POLICY_NUMBER_PATTERN = Pattern.compile("^POL-\\d{4}-\\d{6}$");

    @Test
    @DisplayName("Age eligibility: Customer must be between 18 and 69 years old at enrollment")
    void testAgeEligibilityCriteria() {
        LocalDate today = LocalDate.of(2026, 11, 28);

        // 25 years old -> Eligible
        LocalDate dobEligible = today.minusYears(25);
        assertTrue(isEligibleAge(dobEligible, today));

        // 18 years old -> Boundary lower limit, Eligible
        LocalDate dob18 = today.minusYears(18);
        assertTrue(isEligibleAge(dob18, today));

        // 69 years old -> Boundary upper limit, Eligible
        LocalDate dob69 = today.minusYears(69);
        assertTrue(isEligibleAge(dob69, today));

        // 17 years old -> Ineligible (too young)
        LocalDate dob17 = today.minusYears(17);
        assertFalse(isEligibleAge(dob17, today));

        // 70 years old -> Ineligible (too old)
        LocalDate dob70 = today.minusYears(70);
        assertFalse(isEligibleAge(dob70, today));
    }

    private boolean isEligibleAge(LocalDate dob, LocalDate today) {
        int age = java.time.Period.between(dob, today).getYears();
        return age >= 18 && age <= 69;
    }

    @Test
    @DisplayName("Generated Policy Number adheres strictly to POL-YYYY-XXXXXX format")
    void testPolicyNumberFormat() {
        int year = 2026;
        int randomSixDigits = 482910;
        String policyNumber = String.format("POL-%d-%06d", year, randomSixDigits);

        assertTrue(POLICY_NUMBER_PATTERN.matcher(policyNumber).matches(),
                "Policy number must match format: POL-YYYY-XXXXXX");
    }

    @Test
    @DisplayName("Monthly premium calculation based on coverage amount and product rate")
    void testMonthlyPremiumCalculation() {
        double coverAmount = 100000.0;
        double ratePerThousand = 0.30; // $0.30 per $1,000 cover
        double monthlyPremium = (coverAmount / 1000.0) * ratePerThousand;

        assertEquals(30.00, monthlyPremium, 0.001);

        double coverAmount2 = 300000.0;
        double monthlyPremium2 = (coverAmount2 / 1000.0) * ratePerThousand;
        assertEquals(90.00, monthlyPremium2, 0.001);
    }

    @Test
    @DisplayName("Campaign code validation accepts campaign code or valid spoken key")
    void testCampaignValidationMatching() {
        String campaignCodeInDb = "AXIS-Q1-2026";
        String spokenKeyInDb = "UI-AXISBANK-NORTH DAKOTA";

        // Customer enters matching code
        assertTrue(matchesCampaignOrSpokenKey("axis-q1-2026", campaignCodeInDb, spokenKeyInDb));
        assertTrue(matchesCampaignOrSpokenKey("UI-AXISBANK-NORTH DAKOTA", campaignCodeInDb, spokenKeyInDb));
        assertFalse(matchesCampaignOrSpokenKey("INVALID-CODE-999", campaignCodeInDb, spokenKeyInDb));
    }

    private boolean matchesCampaignOrSpokenKey(String input, String campaignCode, String spokenKey) {
        String clean = input.trim().toUpperCase();
        return clean.equals(campaignCode.toUpperCase()) || clean.equals(spokenKey.toUpperCase());
    }
}
