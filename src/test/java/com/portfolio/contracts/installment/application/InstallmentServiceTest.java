package com.portfolio.contracts.installment.application;

import com.portfolio.contracts.contract.infrastructure.ContractRepository;
import com.portfolio.contracts.installment.domain.Installment;
import com.portfolio.contracts.installment.domain.InstallmentStatus;
import com.portfolio.contracts.installment.infrastructure.InstallmentRepository;
import com.portfolio.contracts.payment.infrastructure.PaymentRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class InstallmentServiceTest {

    @Test
    void refreshInstallmentStatus_preservesRenegotiatedInstallment() {
        assertTerminalStatusPreserved(InstallmentStatus.RENEGOTIATED);
    }

    @Test
    void refreshInstallmentStatus_preservesCancelledInstallment() {
        assertTerminalStatusPreserved(InstallmentStatus.CANCELLED);
    }

    @Test
    void refreshInstallmentStatus_recalculatesOpenInstallment() {
        InstallmentRepository installmentRepository = mock(InstallmentRepository.class);
        PaymentRepository paymentRepository = mock(PaymentRepository.class);
        ContractRepository contractRepository = mock(ContractRepository.class);
        InstallmentService service = new InstallmentService(installmentRepository, paymentRepository, contractRepository);

        Installment installment = overdueInstallment(InstallmentStatus.PARTIALLY_PAID);
        when(paymentRepository.sumConfirmedByInstallmentId(installment.getId())).thenReturn(new BigDecimal("40.00"));

        service.refreshInstallmentStatus(installment);

        assertThat(installment.getStatus()).isEqualTo(InstallmentStatus.OVERDUE);
        verify(installmentRepository).save(installment);
        verifyNoInteractions(contractRepository);
    }

    private void assertTerminalStatusPreserved(InstallmentStatus status) {
        InstallmentRepository installmentRepository = mock(InstallmentRepository.class);
        PaymentRepository paymentRepository = mock(PaymentRepository.class);
        ContractRepository contractRepository = mock(ContractRepository.class);
        InstallmentService service = new InstallmentService(installmentRepository, paymentRepository, contractRepository);

        Installment installment = overdueInstallment(status);
        when(paymentRepository.sumConfirmedByInstallmentId(installment.getId())).thenReturn(BigDecimal.ZERO);

        service.refreshInstallmentStatus(installment);

        assertThat(installment.getStatus()).isEqualTo(status);
        verify(paymentRepository, never()).sumConfirmedByInstallmentId(any(UUID.class));
        verify(installmentRepository, never()).save(any(Installment.class));
        verifyNoInteractions(contractRepository);
    }

    private static Installment overdueInstallment(InstallmentStatus status) {
        Installment installment = new Installment();
        installment.setId(UUID.randomUUID());
        installment.setAmount(new BigDecimal("100.00"));
        installment.setDueDate(LocalDate.now().minusDays(1));
        installment.setStatus(status);
        return installment;
    }
}
