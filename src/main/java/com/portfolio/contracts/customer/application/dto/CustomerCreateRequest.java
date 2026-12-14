package com.portfolio.contracts.customer.application.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CustomerCreateRequest {
    @NotBlank
    @Size(max = 150)
    private String name;
    @NotBlank
    @Pattern(regexp = "\\d{11}", message = "must have 11 digits")
    private String document;
    @NotBlank
    @Email
    @Size(max = 150)
    private String email;
    @Size(max = 20)
    private String phone;
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDocument() { return document; }
    public void setDocument(String document) { this.document = document; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
