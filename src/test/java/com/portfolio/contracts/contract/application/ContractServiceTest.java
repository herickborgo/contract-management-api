package com.portfolio.contracts.contract.application;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ContractServiceTest {

    @Test
    void splitAmount_distributesCentsDeterministically() {
        List<BigDecimal> parts = ContractService.splitAmount(new BigDecimal("100.00"), 3);

        assertEquals(3, parts.size());
        assertEquals(new BigDecimal("33.34"), parts.get(0));
        assertEquals(new BigDecimal("33.33"), parts.get(1));
        assertEquals(new BigDecimal("33.33"), parts.get(2));
        assertEquals(new BigDecimal("100.00"), parts.stream().reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    @Test
    void splitAmount_exactDivision() {
        List<BigDecimal> parts = ContractService.splitAmount(new BigDecimal("1200.00"), 12);

        assertEquals(12, parts.size());
        assertTrue(parts.stream().allMatch(p -> p.compareTo(new BigDecimal("100.00")) == 0));
        assertEquals(new BigDecimal("1200.00"), parts.stream().reduce(BigDecimal.ZERO, BigDecimal::add));
    }
}
