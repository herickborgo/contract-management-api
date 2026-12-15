package com.portfolio.contracts.installment.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OverdueStatusScheduler {

    private final OverdueStatusService overdueStatusService;

    public OverdueStatusScheduler(OverdueStatusService overdueStatusService) {
        this.overdueStatusService = overdueStatusService;
    }

    @Scheduled(cron = "${app.overdue.cron:0 5 0 * * *}")
    public void run() {
        overdueStatusService.markOverdueInstallments();
    }
}
