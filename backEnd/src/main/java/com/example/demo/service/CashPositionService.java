package com.example.demo.service;

import com.example.demo.model.Costs;
import com.example.demo.model.OrderPayments;
import com.example.demo.repository.CostRepo;
import com.example.demo.repository.PaymentRepo;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

@Service
public class CashPositionService {
    private final PaymentRepo paymentRepo;
    private final CostRepo costRepo;

    public CashPositionService(PaymentRepo paymentRepo, CostRepo costRepo) {
        this.paymentRepo = paymentRepo;
        this.costRepo = costRepo;
    }

    public BigDecimal openingBalanceAsOf(LocalDate cutoffExclusive, Long tenantId) {
        BigDecimal cashIn = paymentRepo.findByPaymentDateBeforeAndTenant_Id(cutoffExclusive, tenantId).stream()
                .map(OrderPayments::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cashOut = costRepo.findByDateBeforeAndTenant_Id(cutoffExclusive, tenantId).stream()
                .map(Costs::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return cashIn.subtract(cashOut);
    }
}
