package com.portfolio.contracts.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PaymentIntegrationTest extends IntegrationTestBase {

    @Test
    void createPayment_isIdempotentForSamePayload() throws Exception {
        String token = login("admin", "admin123");
        UUID customerId = createCustomer(token, "12345678901");
        UUID contractId = createContract(token, customerId, new BigDecimal("100.00"), 2, LocalDate.now().plusMonths(1));
        UUID installmentId = firstInstallmentId(token, contractId);

        String body = paymentBody(installmentId, "50.00", "EXT-1");

        MvcResult first = mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "idem-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        MvcResult second = mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "idem-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode p1 = objectMapper.readTree(first.getResponse().getContentAsString());
        JsonNode p2 = objectMapper.readTree(second.getResponse().getContentAsString());
        assertThat(p2.get("id").asText()).isEqualTo(p1.get("id").asText());

        JsonNode installment = getInstallment(token, installmentId);
        assertThat(installment.get("paidAmount").asDouble()).isEqualTo(50.00);
    }

    @Test
    void createPayment_rejectsSameKeyWithDifferentPayload() throws Exception {
        String token = login("admin", "admin123");
        UUID customerId = createCustomer(token, "12345678902");
        UUID contractId = createContract(token, customerId, new BigDecimal("100.00"), 1, LocalDate.now().plusMonths(1));
        UUID installmentId = firstInstallmentId(token, contractId);

        mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "idem-2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentBody(installmentId, "40.00", "EXT-2")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "idem-2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentBody(installmentId, "30.00", "EXT-2b")))
                .andExpect(status().isConflict());
    }

    @Test
    void concurrentPayments_doNotExceedInstallmentBalance() throws Exception {
        String token = login("admin", "admin123");
        UUID customerId = createCustomer(token, "12345678903");
        UUID contractId = createContract(token, customerId, new BigDecimal("100.00"), 1, LocalDate.now().plusMonths(1));
        UUID installmentId = firstInstallmentId(token, contractId);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        Callable<Integer> task = () -> {
            ready.countDown();
            start.await(5, TimeUnit.SECONDS);
            MvcResult r = mockMvc.perform(post("/api/v1/payments")
                            .header("Authorization", "Bearer " + token)
                            .header("Idempotency-Key", "conc-" + UUID.randomUUID())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(paymentBody(installmentId, "100.00", "EXT-C-" + UUID.randomUUID())))
                    .andReturn();
            return r.getResponse().getStatus();
        };

        Future<Integer> f1 = pool.submit(task);
        Future<Integer> f2 = pool.submit(task);
        assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
        start.countDown();

        int s1 = f1.get(20, TimeUnit.SECONDS);
        int s2 = f2.get(20, TimeUnit.SECONDS);
        pool.shutdown();

        assertThat(java.util.Arrays.asList(s1, s2)).containsExactlyInAnyOrder(201, 409);

        JsonNode installment = getInstallment(token, installmentId);
        assertThat(installment.get("paidAmount").asDouble()).isEqualTo(100.00);
        assertThat(installment.get("outstandingAmount").asDouble()).isEqualTo(0.0);
        assertThat(installment.get("status").asText()).isEqualTo("PAID");
    }

    private UUID firstInstallmentId(String token, UUID contractId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/contracts/" + contractId + "/installments")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode arr = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(arr.get(0).get("id").asText());
    }

    private JsonNode getInstallment(String token, UUID installmentId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/installments/" + installmentId)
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
