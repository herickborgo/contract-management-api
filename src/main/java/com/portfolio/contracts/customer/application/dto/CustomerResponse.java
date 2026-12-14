package com.portfolio.contracts.customer.application.dto;

import com.portfolio.contracts.customer.domain.Customer;
import com.portfolio.contracts.customer.domain.CustomerStatus;
import java.time.OffsetDateTime;
import java.util.UUID;

public class CustomerResponse {
    private UUID id;
    private String name;
    private String document;
    private String email;
    private String phone;
    private CustomerStatus status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static CustomerResponse from(Customer c) {
        CustomerResponse r = new CustomerResponse();
        r.id = c.getId();
        r.name = c.getName();
        r.document = mask(c.getDocument());
        r.email = c.getEmail();
        r.phone = c.getPhone();
        r.status = c.getStatus();
        r.createdAt = c.getCreatedAt();
        r.updatedAt = c.getUpdatedAt();
        return r;
    }

    private static String mask(String document) {
        if (document == null || document.length() != 11) return document;
        return "***" + document.substring(3, 9) + "**";
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getDocument() { return document; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public CustomerStatus getStatus() { return status; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
