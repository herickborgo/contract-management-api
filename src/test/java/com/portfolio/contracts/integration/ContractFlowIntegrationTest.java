package com.portfolio.contracts.integration;

import tools.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ContractFlowIntegrationTest extends IntegrationTestBase {

    @Test
    void renegotiation_createsNewContractAndPreservesOriginalHistory() throws Exception {
        String token = login("admin", "admin123");
        UUID customerId = createCustomer(token, "22345678901");
        UUID contractId = createContract(token, customerId, new BigDecimal("100.00"), 2, LocalDate.now().minusMonths(2));

        UUID firstInstallment = installmentIdByNumber(token, contractId, 1);
        UUID secondInstallment = installmentIdByNumber(token, contractId, 2);

        // pay first installment fully
        mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "reneg-pay-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentBody(firstInstallment, "50.00", "EXT-REN-1")))
                .andExpect(status().isCreated());

        // renegotiate remaining balance
        String renegBody = "{"
                + "\"installmentCount\":2,"
                + "\"firstDueDate\":\"" + LocalDate.now().plusMonths(1) + "\","
                + "\"interestRate\":0.0"
                + "}";
        MvcResult renegResult = mockMvc.perform(post("/api/v1/contracts/" + contractId + "/renegotiations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(renegBody))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode reneg = objectMapper.readTree(renegResult.getResponse().getContentAsString());
        UUID newContractId = UUID.fromString(reneg.get("newContractId").asText());
        assertThat(reneg.get("originalBalance").asDouble()).isEqualTo(50.0);

        JsonNode original = getContract(token, contractId);
        assertThat(original.get("status").asText()).isEqualTo("RENEGOTIATED");

        JsonNode oldPaid = getInstallment(token, firstInstallment);
        JsonNode oldOpen = getInstallment(token, secondInstallment);
        assertThat(oldPaid.get("status").asText()).isEqualTo("PAID");
        assertThat(oldOpen.get("status").asText()).isEqualTo("RENEGOTIATED");

        JsonNode newContract = getContract(token, newContractId);
        assertThat(newContract.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(newContract.get("principalAmount").asDouble()).isEqualTo(50.0);

        MvcResult historyResult = mockMvc.perform(get("/api/v1/contracts/" + contractId + "/history")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode history = objectMapper.readTree(historyResult.getResponse().getContentAsString());
        assertThat(history.get("renegotiationAsOriginal").get("newContractId").asText()).isEqualTo(newContractId.toString());
    }

    @Test
    void reversal_reopensInstallmentAndContract() throws Exception {
        String token = login("admin", "admin123");
        UUID customerId = createCustomer(token, "22345678902");
        UUID contractId = createContract(token, customerId, new BigDecimal("100.00"), 1, LocalDate.now().plusMonths(1));
        UUID installmentId = firstInstallmentId(token, contractId);

        MvcResult paymentResult = mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "rev-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentBody(installmentId, "100.00", "EXT-REV-1")))
                .andExpect(status().isCreated())
                .andReturn();
        UUID paymentId = UUID.fromString(objectMapper.readTree(paymentResult.getResponse().getContentAsString()).get("id").asText());

        mockMvc.perform(post("/api/v1/payments/" + paymentId + "/reverse")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"duplicate\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVERSED"));

        JsonNode installment = getInstallment(token, installmentId);
        assertThat(installment.get("status").asText()).isIn("PENDING", "OVERDUE");
        assertThat(installment.get("outstandingAmount").asDouble()).isEqualTo(100.0);

        JsonNode contract = getContract(token, contractId);
        assertThat(contract.get("status").asText()).isIn("ACTIVE", "OVERDUE");
    }

    @Test
    void cannotPayRenegotiatedInstallment() throws Exception {
        String token = login("admin", "admin123");
        UUID customerId = createCustomer(token, "22345678903");
        UUID contractId = createContract(token, customerId, new BigDecimal("100.00"), 1, LocalDate.now().plusMonths(1));
        UUID installmentId = firstInstallmentId(token, contractId);

        String renegBody = "{"
                + "\"installmentCount\":1,"
                + "\"firstDueDate\":\"" + LocalDate.now().plusMonths(2) + "\","
                + "\"interestRate\":0.0"
                + "}";
        mockMvc.perform(post("/api/v1/contracts/" + contractId + "/renegotiations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(renegBody))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "reneg-pay-blocked")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentBody(installmentId, "100.00", "EXT-BLOCKED")))
                .andExpect(status().isConflict());
    }

    @Test
    void reversalOfPaymentOnRenegotiatedInstallment_isRejectedAndDoesNotReopenDebt() throws Exception {
        String token = login("admin", "admin123");
        UUID customerId = createCustomer(token, "22345678904");
        UUID contractId = createContract(token, customerId, new BigDecimal("1000.00"), 2, LocalDate.now().minusMonths(1));
        UUID installmentId = firstInstallmentId(token, contractId);

        MvcResult paymentResult = mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "reneg-reversal-pay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentBody(installmentId, "400.00", "EXT-REN-REV")))
                .andExpect(status().isCreated())
                .andReturn();
        UUID paymentId = UUID.fromString(objectMapper.readTree(paymentResult.getResponse().getContentAsString()).get("id").asText());

        String renegBody = "{"
                + "\"installmentCount\":2,"
                + "\"firstDueDate\":\"" + LocalDate.now().plusMonths(1) + "\","
                + "\"interestRate\":0.0"
                + "}";
        MvcResult renegResult = mockMvc.perform(post("/api/v1/contracts/" + contractId + "/renegotiations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(renegBody))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode reneg = objectMapper.readTree(renegResult.getResponse().getContentAsString());
        UUID newContractId = UUID.fromString(reneg.get("newContractId").asText());
        assertThat(reneg.get("originalBalance").asDouble()).isEqualTo(600.0);

        mockMvc.perform(post("/api/v1/payments/" + paymentId + "/reverse")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"duplicate\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PAYMENT_NOT_REVERSIBLE"));

        JsonNode oldInstallment = getInstallment(token, installmentId);
        assertThat(oldInstallment.get("status").asText()).isEqualTo("RENEGOTIATED");
        assertThat(getContract(token, contractId).get("status").asText()).isEqualTo("RENEGOTIATED");

        mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "reneg-reversal-retry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentBody(installmentId, "600.00", "EXT-RETRY")))
                .andExpect(status().isConflict());

        assertThat(getContract(token, newContractId).get("principalAmount").asDouble()).isEqualTo(600.0);
    }

    private UUID installmentIdByNumber(String token, UUID contractId, int number) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/contracts/" + contractId + "/installments")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode arr = objectMapper.readTree(result.getResponse().getContentAsString());
        for (JsonNode n : arr) {
            if (n.get("installmentNumber").asInt() == number) return UUID.fromString(n.get("id").asText());
        }
        throw new IllegalArgumentException("installment not found: " + number);
    }

    private UUID firstInstallmentId(String token, UUID contractId) throws Exception {
        return installmentIdByNumber(token, contractId, 1);
    }

    private JsonNode getInstallment(String token, UUID installmentId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/installments/" + installmentId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode getContract(String token, UUID contractId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/contracts/" + contractId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String paymentBody(UUID installmentId, String amount, String externalReference) {
        return "{"
                + "\"installmentId\":\"" + installmentId + "\","
                + "\"amount\":" + amount + ","
                + "\"paymentDate\":\"" + OffsetDateTime.now() + "\","
                + "\"externalReference\":\"" + externalReference + "\""
                + "}";
    }
}
