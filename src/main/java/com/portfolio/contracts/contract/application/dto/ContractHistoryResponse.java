package com.portfolio.contracts.contract.application.dto;

import com.portfolio.contracts.installment.application.dto.InstallmentResponse;
import com.portfolio.contracts.renegotiation.application.dto.RenegotiationResponse;
import java.util.List;

public class ContractHistoryResponse {
    private ContractResponse contract;
    private ContractBalanceResponse balance;
    private List<InstallmentResponse> installments;
    private RenegotiationResponse renegotiationAsOriginal;
    private RenegotiationResponse renegotiationAsNew;

    public ContractHistoryResponse(ContractResponse contract, ContractBalanceResponse balance,
                                   List<InstallmentResponse> installments,
                                   RenegotiationResponse renegotiationAsOriginal,
                                   RenegotiationResponse renegotiationAsNew) {
        this.contract = contract;
        this.balance = balance;
        this.installments = installments;
        this.renegotiationAsOriginal = renegotiationAsOriginal;
        this.renegotiationAsNew = renegotiationAsNew;
    }
    public ContractResponse getContract() { return contract; }
    public ContractBalanceResponse getBalance() { return balance; }
    public List<InstallmentResponse> getInstallments() { return installments; }
    public RenegotiationResponse getRenegotiationAsOriginal() { return renegotiationAsOriginal; }
    public RenegotiationResponse getRenegotiationAsNew() { return renegotiationAsNew; }
}
