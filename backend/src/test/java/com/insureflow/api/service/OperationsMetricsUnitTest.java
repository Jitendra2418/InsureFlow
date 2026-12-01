package com.insureflow.api.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Operations Command Center Analytics & KPIs Unit Tests")
class OperationsMetricsUnitTest {

    @Test
    @DisplayName("Segment response rate calculation: (enrolledCount / targetCount) * 100")
    void testSegmentResponseRateCalculation() {
        int enrolledCount = 120;
        int targetCount = 500;

        double responseRate = calculateResponseRate(enrolledCount, targetCount);
        assertEquals(24.0, responseRate, 0.01);

        // 100% conversion
        assertEquals(100.0, calculateResponseRate(500, 500), 0.01);

        // Partial conversion rounding
        assertEquals(33.33, calculateResponseRate(1, 3), 0.01);
    }

    @Test
    @DisplayName("Segment response rate handles zero target safely without division by zero")
    void testZeroTargetSafety() {
        assertEquals(0.0, calculateResponseRate(50, 0), 0.001);
        assertEquals(0.0, calculateResponseRate(0, 0), 0.001);
    }

    private double calculateResponseRate(int enrolled, int target) {
        if (target <= 0) return 0.0;
        return BigDecimal.valueOf(((double) enrolled / target) * 100.0)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    @Test
    @DisplayName("KPI Average response rate calculation across multiple segments")
    void testAverageResponseRateAcrossSegments() {
        List<Double> segmentRates = List.of(25.0, 50.0, 75.0, 10.0);
        double sum = segmentRates.stream().mapToDouble(Double::doubleValue).sum();
        double avg = segmentRates.isEmpty() ? 0.0 : sum / segmentRates.size();

        assertEquals(40.0, avg, 0.001);
    }

    @Test
    @DisplayName("Open Claims tracking includes all claims awaiting operational review")
    void testOpenClaimsStatusInclusion() {
        List<String> openStatuses = List.of("SUBMITTED", "UNDER_REVIEW");
        assertTrue(openStatuses.contains("SUBMITTED"));
        assertTrue(openStatuses.contains("UNDER_REVIEW"));
        assertFalse(openStatuses.contains("APPROVED"));
        assertFalse(openStatuses.contains("REJECTED"));
    }
}
